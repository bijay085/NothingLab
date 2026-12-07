package dev.personal.glyphlab

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaPlayer
import android.os.BatteryManager
import android.os.PowerManager
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.SurfaceHolder

/**
 * Renders the chosen video behind the home (and, where the OS surfaces a separate keyguard
 * engine, lock) screen. The system creates one Engine per surface it needs to fill, so the
 * same code handles both without having to tell them apart.
 */
class VideoWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = VideoEngine()

    private inner class VideoEngine : Engine() {
        private var player: MediaPlayer? = null
        private var surfaceReady = false
        private var visible = false
        private var receiverRegistered = false

        private val powerManager by lazy { getSystemService(POWER_SERVICE) as PowerManager }
        private val batteryManager by lazy { getSystemService(BATTERY_SERVICE) as BatteryManager }

        private val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = refreshPlayPauseState()
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            registerReceiver(
                batteryReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_BATTERY_CHANGED)
                    addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                },
                RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceReady = true
            startOrAttachPlayer(holder)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            player?.setSurface(holder.surface)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            refreshPlayPauseState()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            releasePlayer()
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            if (receiverRegistered) {
                try {
                    unregisterReceiver(batteryReceiver)
                } catch (e: Exception) {
                    Log.w(TAG, "Battery receiver already unregistered", e)
                }
                receiverRegistered = false
            }
            releasePlayer()
            super.onDestroy()
        }

        private fun startOrAttachPlayer(holder: SurfaceHolder) {
            val file = WallpaperStore.videoFile(this@VideoWallpaperService)
            if (!file.exists()) return
            releasePlayer()
            try {
                player = MediaPlayer().apply {
                    setDataSource(file.absolutePath)
                    isLooping = true
                    setSurface(holder.surface)
                    setVolume(0f, 0f)
                    prepare()
                }
                refreshPlayPauseState()
            } catch (e: Exception) {
                Log.e(TAG, "Could not start video wallpaper", e)
                releasePlayer()
            }
        }

        private fun refreshPlayPauseState() {
            val current = player ?: return
            val shouldPlay = visible && surfaceReady && !isBatteryConstrained()
            try {
                if (shouldPlay && !current.isPlaying) current.start()
                else if (!shouldPlay && current.isPlaying) current.pause()
            } catch (e: Exception) {
                Log.w(TAG, "Could not toggle video wallpaper playback", e)
            }
        }

        // Falls back to a frozen frame under battery saver or low battery, rather than letting
        // the wallpaper itself be the thing that drains a phone that's already running low.
        private fun isBatteryConstrained(): Boolean {
            if (powerManager.isPowerSaveMode) return true
            val level = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            return level in 1..LOW_BATTERY_THRESHOLD
        }

        private fun releasePlayer() {
            player?.let {
                try {
                    it.stop()
                } catch (e: Exception) {
                    Log.w(TAG, "Player was already stopped", e)
                }
                it.release()
            }
            player = null
        }
    }

    private companion object {
        const val TAG = "VideoWallpaper"
        const val LOW_BATTERY_THRESHOLD = 15
    }
}
