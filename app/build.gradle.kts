import java.io.ByteArrayOutputStream
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import javax.inject.Inject

// AGP 9 compiles Kotlin itself, so only the Compose compiler plugin is applied here.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "app.keepwell"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "app.keepwell"
        // 29 keeps older phones in; shader effects switch on from 33 (RuntimeShader).
        minSdk = 33
        targetSdk = 36
        versionCode = 14
        versionName = "0.11.0"
    }

    // CI signs releases with the key in the WARDIAN_* secrets, so every release carries the same
    // signature and Obtainium can update in place. Without them a local release uses the debug key.
    val releaseStore = System.getenv("WARDIAN_STORE_FILE")?.let(::file)?.takeIf { it.exists() }
    signingConfigs {
        if (releaseStore != null) create("release") {
            storeFile = releaseStore
            storePassword = System.getenv("WARDIAN_STORE_PASSWORD")
            keyAlias = System.getenv("WARDIAN_KEY_ALIAS")
            keyPassword = System.getenv("WARDIAN_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            // Godot ships a native library per ABI; phones that run GLES 3 are arm64.
            ndk { abiFilters += "arm64-v8a" }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    // Godot's native library is 71 MB stored and 24 MB compressed, so it ships compressed and is
    // unpacked once at install.
    packaging { jniLibs { useLegacyPackaging = true } }

    // The models reach the app inside Godot's pack (godotPack below), so the GLBs are not shipped a
    // second time as plain assets.
    // The pack is stored uncompressed: Godot seeks around in it, and every seek into a compressed
    // asset inflates it again from the start, which made loading the models 1.4 s slower.
    androidResources {
        ignoreAssetsPatterns += "<dir>models"
        // The effects' CREDITS.md sits next to them in assets/sfx but is not shipped.
        ignoreAssetsPatterns += "*.md"
        noCompress += "pck"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    // BuildConfig.DEBUG decides whether a first run gets the demo world.
    buildFeatures { compose = true; buildConfig = true }
    // The UI kit's screenshot tests render through Robolectric, which needs the merged resources.
    testOptions { unitTests.isIncludeAndroidResources = true }

    kotlin {
        compilerOptions { jvmTarget = JvmTarget.JVM_21 }
    }
}

// godot/ is exported as one pack into the app's assets; the embedded engine loads it with --main-pack.
// The models stay where tools/art writes them (src/main/assets/models) and are staged into a copy of
// the project with it, so a new GLB needs no change on the Godot side. The export needs a Godot
// editor of the same version as the library: GODOT, or godot on the PATH.
abstract class GodotPack : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val sources: ConfigurableFileCollection
    @get:Internal abstract val projectDir: DirectoryProperty
    @get:OutputDirectory abstract val outDir: DirectoryProperty
    @get:Input abstract val engine: Property<String>
    @get:Inject abstract val exec: ExecOperations

    @TaskAction fun export() {
        val out = outDir.get().asFile.apply { deleteRecursively(); mkdirs() }
        val godot = System.getenv("GODOT") ?: "godot"
        val dir = projectDir.get().asFile.path
        // The library cannot open a pack from a newer editor, and the app would only say so on the phone.
        val version = ByteArrayOutputStream().also { o -> exec.exec { commandLine(godot, "--version"); standardOutput = o } }.toString().trim()
        check(version.startsWith(engine.get())) { "$godot is Godot $version, but the app embeds ${engine.get()}. Point GODOT at that editor." }
        exec.exec { commandLine(godot, "--headless", "--path", dir, "--import") }
        exec.exec { commandLine(godot, "--headless", "--path", dir, "--export-pack", "Android", File(out, "keepwell.pck").path) }
    }
}

val godotDir = rootProject.layout.projectDirectory.dir("godot")
val godotStage = tasks.register<Sync>("godotStage") {
    from(godotDir) { exclude(".godot/**", "*.pck", "models/**", "dev/**") }
    from(layout.projectDirectory.dir("src/main/assets/models")) { into("models") }
    into(layout.buildDirectory.dir("godot/project"))
    // Godot's import cache, so only new or changed models are imported again.
    preserve { include(".godot/**", "**/*.import") }
}
val godotPack = tasks.register<GodotPack>("godotPack") {
    projectDir = layout.buildDirectory.dir("godot/project")
    sources.from(godotStage)
    outDir = layout.buildDirectory.dir("generated/godot")
    engine = libs.versions.godot
}
// The music is licensed and may not sit in this public repo. It lives in the private
// keepwell-audio repo, and the build copies its music/*.ogg into the APK's assets. Point
// keepwell.audioDir (or KEEPWELL_AUDIO_DIR) at a checkout; ../keepwell-audio is the default. Without
// one the app builds and runs without music.
val audioDir: File? = (providers.gradleProperty("keepwell.audioDir").orNull ?: System.getenv("KEEPWELL_AUDIO_DIR"))
    ?.let { rootProject.file(it) }
    ?.takeIf { it.isDirectory }
    ?: rootProject.file("../keepwell-audio").takeIf { it.isDirectory }

abstract class MusicStage : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val tracks: ConfigurableFileCollection
    @get:OutputDirectory abstract val outDir: DirectoryProperty
    @get:Inject abstract val fs: FileSystemOperations

    // Cleared every run, so a build without the music never ships tracks left from an earlier one.
    @TaskAction fun copy() {
        fs.sync { from(tracks); into(outDir.dir("music")) }
    }
}

val musicStage = tasks.register<MusicStage>("musicStage") {
    if (audioDir != null) tracks.from(fileTree(File(audioDir, "music")) { include("*.ogg") })
    outDir = layout.buildDirectory.dir("generated/music")
}

androidComponents {
    onVariants {
        it.sources.assets?.addGeneratedSourceDirectory(godotPack, GodotPack::outDir)
        it.sources.assets?.addGeneratedSourceDirectory(musicStage, MusicStage::outDir)
    }
}

// The music test checks every track in the checkout against the gain table, when there is one.
tasks.withType<Test>().configureEach { systemProperty("keepwell.audioDir", audioDir?.path ?: "") }
// RewardFramesTest draws the reward animations' key frames only when -Pkeepwell.frames names a folder.
val framesDir: String? = providers.gradleProperty("keepwell.frames").orNull
tasks.withType<Test>().configureEach { framesDir?.let { systemProperty("keepwell.frames", it) } }
// ShowcaseScenesTest writes the showcase villages as Godot fixtures only when -Pkeepwell.showcase names a folder.
val showcaseDir: String? = providers.gradleProperty("keepwell.showcase").orNull
tasks.withType<Test>().configureEach { showcaseDir?.let { systemProperty("keepwell.showcase", it) } }

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.godot)
    implementation(libs.androidx.fragment)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

// Goldens live next to the tests so a pull request shows every changed pixel.
roborazzi { outputDir.set(file("src/test/screenshots")) }
