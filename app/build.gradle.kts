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
        versionCode = 17
        versionName = "0.7"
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
    implementation("androidx.activity:activity-compose:1.13.1")
    // Fragment 1.3+ is required by lint for registerForActivityResult.
    implementation("androidx.fragment:fragment-ktx:1.9.2")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.core:core-ktx:1.20.0")
    // Installs the packaged baseline profile before first launch (faster cold start, fewer jank frames).
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    implementation("org.bouncycastle:bcpkix-jdk15to18:1.81")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.2")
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

// Bundle the release history from VERSION.md so the in-app screen never drifts from releases.
abstract class GenerateReleaseHistory : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val versionFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val content = versionFile.get().asFile.readText()
        val separator = Regex("(?m)^---\\s*$").findAll(content).lastOrNull()
        val history = if (separator != null) content.substring(separator.range.last + 1).trim() else ""
        val escaped = history
            .replace("\r\n", "\n")
            .replace("\\", "\\\\")
            .replace("\$", "\\\$")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
        val source = buildString {
            appendLine("package dev.personal.glyphlab")
            appendLine()
            appendLine("/** Generated from VERSION.md at build time. Do not edit. */")
            appendLine("internal object ReleaseHistory {")
            appendLine("    const val TEXT: String = \"$escaped\"")
            appendLine("}")
        }
        val target = outputDir.get().file("dev/personal/glyphlab/ReleaseHistory.kt").asFile
        target.parentFile.mkdirs()
        target.writeText(source)
    }
}

androidComponents.onVariants { variant ->
    val taskName = "generate${variant.name.replaceFirstChar { it.uppercaseChar() }}ReleaseHistory"
    val generateReleaseHistory = tasks.register<GenerateReleaseHistory>(taskName) {
        description = "Generates the in-app release history from VERSION.md."
        versionFile.set(rootProject.layout.projectDirectory.file("VERSION.md"))
    }
    checkNotNull(variant.sources.kotlin)
        .addGeneratedSourceDirectory(generateReleaseHistory, GenerateReleaseHistory::outputDir)
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(downloadGlyphSdk)
}
