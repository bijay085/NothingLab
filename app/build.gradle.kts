import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.phoenix.nothingwidget"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "dev.personal.glyphlab"
        minSdk = 34
        targetSdk = 37
        versionCode = 14
        versionName = "0.5"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }

    sourceSets {
        getByName("main") {
            val widgetResDirs = file("src/widgets")
                .listFiles()
                ?.filter { it.isDirectory }
                ?.map { it.resolve("res") }
                ?.filter { it.isDirectory }
                .orEmpty()
            widgetResDirs.forEach { res.directories.add(it.path) }
        }
    }

    buildTypes {
        release {
            // R8: removes unused code/resources and optimizes bytecode for a smaller, faster APK.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

dependencies {
    implementation(files("libs/glyph-matrix-sdk-2.0.aar"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    // Fragment 1.3+ is required by lint for registerForActivityResult.
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.core:core-ktx:1.19.1")
    // Installs the packaged baseline profile before first launch (faster cold start, fewer jank frames).
    implementation("androidx.profileinstaller:profileinstaller:1.4.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("com.google.android.gms:play-services-location:21.4.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

// The Glyph Matrix SDK license does not allow sharing the file, so it is not in this repository.
// Instead, the build downloads it from Nothing's official GlyphMatrix Developer Kit when it is missing.
val glyphSdkFile = layout.projectDirectory.file("libs/glyph-matrix-sdk-2.0.aar").asFile

val downloadGlyphSdk = tasks.register("downloadGlyphSdk") {
    description = "Downloads the Glyph Matrix SDK from Nothing's official GlyphMatrix Developer Kit if it is missing."
    val target = glyphSdkFile
    outputs.file(target)
    onlyIf { !target.exists() }
    doLast {
        val url = "https://raw.githubusercontent.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/main/glyph-matrix-sdk-2.0.aar"
        // SHA-256 of the official file, so a changed or tampered download is never used.
        val expectedSha256 = "be00ee9cd7115f6b11984c6e31fe98e298fb726940d1555063610685ef3bbf29"
        val bytes = try {
            URI(url).toURL().openConnection().apply {
                connectTimeout = 15_000
                readTimeout = 60_000
            }.getInputStream().use { it.readBytes() }
        } catch (e: Exception) {
            throw GradleException(
                "Could not download the Glyph Matrix SDK. Check your internet connection, " +
                    "or download glyph-matrix-sdk-2.0.aar from " +
                    "https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit " +
                    "and put it at ${target.path}",
                e,
            )
        }
        val actualSha256 = MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
        if (actualSha256 != expectedSha256) {
            throw GradleException(
                "The downloaded Glyph Matrix SDK does not match the expected file " +
                    "(SHA-256 $actualSha256). Nothing may have released a new version; " +
                    "check https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit",
            )
        }
        target.parentFile.mkdirs()
        target.writeBytes(bytes)
        logger.lifecycle("Downloaded the Glyph Matrix SDK to ${target.path}")
    }
}

tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(downloadGlyphSdk) }
