package dev.personal.glyphlab

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.WorkerThread
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import io.github.muntashirakon.adb.AdbAuthenticationFailedException
import io.github.muntashirakon.adb.AdbPairingRequiredException
import io.github.muntashirakon.adb.AdbStream
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.io.File
import java.io.IOException
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.concurrent.TimeUnit

/** A phone-side ADB command could not run. */
internal class OnDeviceAdbException(
    message: String,
    val needsPairing: Boolean = false,
) : Exception(message)

/** Saved pairing state for running ADB commands on this phone. */
internal class OnDeviceAdbPrefs(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var paired: Boolean
        get() = prefs.getBoolean(KEY_PAIRED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_PAIRED, value).apply()
        }

    var lastPort: Int
        get() = prefs.getInt(KEY_LAST_PORT, 0)
        set(value) {
            prefs.edit().putInt(KEY_LAST_PORT, value).apply()
        }

    companion object {
        const val FILE_NAME = "on_device_adb"
        private const val KEY_PAIRED = "paired"
        private const val KEY_LAST_PORT = "last_port"
    }
}

/**
 * Talks to this phone's own Wireless debugging daemon through loopback.
 * Only fixed Nothing OS key-app commands are sent over it.
 */
internal object OnDeviceAdb {
    private const val TAG = "OnDeviceAdb"
    private const val LOOPBACK = "127.0.0.1"
    private const val CONNECT_TIMEOUT_MS = 8_000L
    private const val OPERATION_TIMEOUT_MS = 10_000L

    @Volatile
    private var manager: LocalAdbManager? = null

    @Volatile
    private var tlsKeyingAllowed = false

    private fun manager(context: Context): LocalAdbManager =
        manager ?: synchronized(this) {
            manager ?: LocalAdbManager(context.applicationContext).also { manager = it }
        }

    /** Pairs this app's stored ADB key with the pairing port shown by Wireless debugging. */
    @Synchronized
    @WorkerThread
    @Throws(OnDeviceAdbException::class)
    fun pair(context: Context, pairingPort: Int, pairingCode: String) {
        allowTlsKeyingMaterial()
        val local = manager(context)
        disconnect(local)
        try {
            if (!local.pair(LOOPBACK, pairingPort, pairingCode)) {
                throw OnDeviceAdbException(
                    "Pairing failed. Check the code and port, then try again.",
                )
            }
        } catch (error: OnDeviceAdbException) {
            throw error
        } catch (error: Throwable) {
            Log.w(TAG, "Pairing failed", error)
            throw OnDeviceAdbException(
                "Pairing failed. Open Pair device with pairing code again and check the code and port.",
            )
        }
    }

    /**
     * Connects to the port shown by Wireless debugging, runs the fixed key-app command,
     * then waits for Android to report every app in the new state.
     */
    @Synchronized
    @WorkerThread
    @Throws(OnDeviceAdbException::class)
    fun applyStockKeyAppOperation(
        context: Context,
        operation: StockKeyAppOperation,
        connectPort: Int,
    ) {
        val apps = stockKeyAppsFor(operation, defaultKeyAppStates(context))
        if (apps.isEmpty()) return
        allowTlsKeyingMaterial()
        val local = manager(context)
        disconnect(local)
        var stream: AdbStream? = null
        try {
            val connected = try {
                local.connect(LOOPBACK, connectPort)
            } catch (error: AdbPairingRequiredException) {
                Log.w(TAG, "ADB pairing required", error)
                throw OnDeviceAdbException(
                    "This phone does not trust Nothing Lab yet. Pair again.",
                    needsPairing = true,
                )
            } catch (error: AdbAuthenticationFailedException) {
                Log.w(TAG, "ADB authentication failed", error)
                throw OnDeviceAdbException(
                    "This phone does not trust Nothing Lab yet. Pair again.",
                    needsPairing = true,
                )
            } catch (error: IOException) {
                Log.w(TAG, "ADB connect failed", error)
                throw OnDeviceAdbException(
                    "Could not connect. Check Wireless debugging is on and the port matches.",
                )
            } catch (error: InterruptedException) {
                Thread.currentThread().interrupt()
                Log.w(TAG, "ADB connect interrupted", error)
                throw OnDeviceAdbException(
                    "Could not connect. Check Wireless debugging is on and the port matches.",
                )
            } catch (error: Throwable) {
                Log.w(TAG, "ADB connection unavailable", error)
                throw OnDeviceAdbException(
                    "Could not connect to Wireless debugging. Check that it is still on and try again.",
                )
            }
            if (!connected) {
                throw OnDeviceAdbException(
                    "Could not connect. Check Wireless debugging is on and the port matches.",
                )
            }

            stream = try {
                local.openStream("shell:${stockKeyOperationCommand(operation, apps)}")
            } catch (error: AdbPairingRequiredException) {
                Log.w(TAG, "ADB pairing required while opening shell", error)
                throw OnDeviceAdbException(
                    "This phone does not trust Nothing Lab yet. Pair again.",
                    needsPairing = true,
                )
            } catch (error: AdbAuthenticationFailedException) {
                Log.w(TAG, "ADB authentication failed while opening shell", error)
                throw OnDeviceAdbException(
                    "This phone does not trust Nothing Lab yet. Pair again.",
                    needsPairing = true,
                )
            } catch (error: Throwable) {
                Log.w(TAG, "ADB command failed", error)
                throw OnDeviceAdbException("Could not run the command over Wireless debugging.")
            }

            val deadline = SystemClock.uptimeMillis() + OPERATION_TIMEOUT_MS
            while (SystemClock.uptimeMillis() < deadline) {
                if (stockKeyAppsFor(operation, defaultKeyAppStates(context)).isEmpty()) return
                try {
                    Thread.sleep(150L)
                } catch (error: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw OnDeviceAdbException("The update was interrupted. Try again.")
                }
            }
            throw OnDeviceAdbException(
                "Nothing OS key apps did not finish updating. Check Wireless debugging and try again.",
            )
        } finally {
            if (stream != null) {
                try {
                    stream.close()
                } catch (_: Exception) {
                }
            }
            disconnect(local)
        }
    }

    private fun disconnect(local: LocalAdbManager) {
        try {
            local.disconnect()
        } catch (_: IOException) {
        }
    }

    /** ADB pairing reads TLS keying material from Android's Conscrypt, a hidden API on Android 9+. */
    private fun allowTlsKeyingMaterial() {
        if (tlsKeyingAllowed || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        synchronized(this) {
            if (tlsKeyingAllowed) return
            try {
                HiddenApiBypass.addHiddenApiExemptions("Lcom/android/org/conscrypt/Conscrypt;")
                tlsKeyingAllowed = true
            } catch (error: Throwable) {
                Log.w(TAG, "Could not allow TLS keying material access", error)
            }
        }
    }

    private class LocalAdbManager(context: Context) : AbsAdbConnectionManager() {
        private val privateKey: PrivateKey
        private val certificate: Certificate

        init {
            setApi(Build.VERSION.SDK_INT)
            setTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            setThrowOnUnauthorised(true)
            val credentials = loadOrCreateCredentials(context.noBackupFilesDir)
            privateKey = credentials.privateKey
            certificate = credentials.certificate
        }

        override fun getPrivateKey(): PrivateKey = privateKey

        override fun getCertificate(): Certificate = certificate

        override fun getDeviceName(): String = "Nothing Lab"
    }

    private class AdbCredentials(val privateKey: PrivateKey, val certificate: Certificate)

    private fun loadOrCreateCredentials(directory: File): AdbCredentials {
        val keyFile = File(directory, "adb_key.pk8")
        val certFile = File(directory, "adb_cert.der")
        if (keyFile.isFile && certFile.isFile) {
            runCatching {
                val key = KeyFactory.getInstance("RSA")
                    .generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
                val input = certFile.inputStream().buffered()
                val certificate = CertificateFactory.getInstance("X.509")
                    .generateCertificate(input) as X509Certificate
                AdbCredentials(key, certificate)
            }.getOrNull()?.let { return it }
            try {
                keyFile.delete()
                certFile.delete()
            } catch (_: SecurityException) {
            }
        }

        val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val now = System.currentTimeMillis()
        val subject = X500Name("CN=Nothing Lab")
        val serial = BigInteger(64, SecureRandom()).let {
            if (it == BigInteger.ZERO) BigInteger.ONE else it
        }
        val builder = JcaX509v3CertificateBuilder(
            subject,
            serial,
            Date(now - DAY_MS),
            Date(now + TEN_YEARS_MS),
            subject,
            keyPair.public,
        )
        val signer = JcaContentSignerBuilder("SHA256withRSA").build(keyPair.private)
        val certificate = JcaX509CertificateConverter().getCertificate(builder.build(signer))

        keyFile.writeBytes(keyPair.private.encoded)
        certFile.writeBytes(certificate.encoded)
        return AdbCredentials(keyPair.private, certificate)
    }

    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val TEN_YEARS_MS = 10L * 365 * DAY_MS
}
