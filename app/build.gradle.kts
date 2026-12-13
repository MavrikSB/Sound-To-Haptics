import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.sound.to.haptics"
    compileSdk = 37
    ndkVersion = "27.2.12479018"

    defaultConfig {
        applicationId = "com.sound.to.haptics"
        minSdk = 26
        targetSdk = 34
        versionCode = 8
        versionName = "4.4"

        ndk {
            abiFilters += listOf(
                "arm64-v8a",
            )
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    flavorDimensions += "musicIntegration"

    productFlavors {
        create("offlineOnly") {
            dimension = "musicIntegration"
        }

        create("withBitChord") {
            dimension = "musicIntegration"
        }
    }

    signingConfigs {
        create("release") {
            val localProps = Properties().apply {
                runCatching { FileInputStream(rootProject.file("local.properties")).use { load(it) } }
            }
            val relStoreFile = localProps.getProperty("release.storeFile")
            if (!relStoreFile.isNullOrBlank()) {
                storeFile = rootProject.file(relStoreFile)
                storePassword = localProps.getProperty("release.storePassword")
                keyAlias = localProps.getProperty("release.keyAlias")
                keyPassword = localProps.getProperty("release.keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            ndk { abiFilters += listOf("x86_64") }
        }
        release {
            isMinifyEnabled = false

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            if (signingConfigs.getByName("release").storeFile?.exists() == true) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
            pickFirsts += setOf("META-INF/LICENSE.md", "META-INF/LICENSE.txt", "META-INF/NOTICE.md")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

val newPipeExtractorRaw: Configuration by configurations.creating {
    isTransitive = false
    isCanBeConsumed = false
}
dependencies {
    newPipeExtractorRaw("com.github.TeamNewPipe:NewPipeExtractor:v0.26.3")
}
val newPipeExtractorStripped = tasks.register<org.gradle.api.tasks.bundling.Jar>(
    "stripNewPipeExtractorUtils"
) {
    archiveFileName.set("NewPipeExtractor-v0.26.3-noutils.jar")
    destinationDirectory.set(layout.buildDirectory.dir("stripped-libs"))
    from(provider { newPipeExtractorRaw.map { zipTree(it) } }) {
        exclude("org/schabi/newpipe/extractor/utils/Utils.class")
        exclude("org/schabi/newpipe/extractor/utils/Utils\$*.class")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.1")
    implementation("androidx.activity:activity-compose:1.9.0")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui:1.10.2")
    implementation("androidx.compose.ui:ui-graphics:1.10.2")
    implementation("androidx.compose.foundation:foundation:1.10.2")
    implementation("androidx.compose.animation:animation:1.10.2")
    implementation("androidx.compose.runtime:runtime:1.10.2")
    implementation("io.github.kyant0:shapes:1.2.0")

    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.1")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    implementation("com.google.android.material:material:1.12.0")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("com.github.cosmictaserdev-creator.Jetpack_SF_Symbols:sfsymbols-android:1.1.1") { isTransitive = false }
    implementation("com.moizhassan.ffmpeg:ffmpeg-kit-16kb:6.1.1")
    implementation("io.hapticlabs:hapticlabsplayer:0.6.3")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")

    "withBitChordImplementation"("androidx.media3:media3-exoplayer:1.11.0")
    "withBitChordImplementation"("androidx.media3:media3-exoplayer-hls:1.11.0")
    "withBitChordImplementation"("androidx.media3:media3-session:1.11.0")
    "withBitChordImplementation"("androidx.media3:media3-common:1.11.0")
    "withBitChordImplementation"("androidx.media3:media3-datasource-okhttp:1.11.0")

    "withBitChordImplementation"("io.ktor:ktor-client-core:3.6.0")
    "withBitChordImplementation"("io.ktor:ktor-client-okhttp:3.6.0")
    "withBitChordImplementation"("io.ktor:ktor-client-content-negotiation:3.6.0")
    "withBitChordImplementation"("io.ktor:ktor-serialization-kotlinx-json:3.6.0")
    "withBitChordImplementation"("org.jetbrains.kotlinx:kotlinx-serialization-json:1.12.0")
    "withBitChordImplementation"("com.squareup.okhttp3:okhttp:4.12.0")

    "withBitChordImplementation"("com.github.MetrolistGroup.innertubex:innertubex-android:v0.11.7")

    "withBitChordImplementation"(files(newPipeExtractorStripped))
    "withBitChordImplementation"("com.github.TeamNewPipe:nanojson:e9d656ddb49a412a5a0a5d5ef20ca7ef09549996")
    "withBitChordImplementation"("org.jsoup:jsoup:1.22.2")
    "withBitChordImplementation"("com.google.code.findbugs:jsr305:3.0.2")
    "withBitChordImplementation"("com.google.protobuf:protobuf-javalite:4.35.0")
    "withBitChordImplementation"("org.mozilla:rhino:1.8.1")
    "withBitChordImplementation"("org.mozilla:rhino-engine:1.8.1")

    "withBitChordImplementation"("androidx.security:security-crypto:1.1.0-alpha06")

    "withBitChordImplementation"("androidx.collection:collection-ktx:1.4.5")

    "withBitChordImplementation"("com.hierynomus:smbj:0.15.0")
    "withBitChordImplementation"("io.github.dokar3:quickjs-kt-android:1.0.14")

    testImplementation("junit:junit:4.13.2")
    "testWithBitChordImplementation"("com.squareup.okhttp3:mockwebserver:5.5.0")
    "testWithBitChordImplementation"("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")

    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

val isWindowsHost = System.getProperty("os.name").startsWith("Windows")
val isMacHost = System.getProperty("os.name").startsWith("Mac")
val rustWork = File(System.getProperty("user.home"), ".cargo-targets/sound-to-haptics")
val rustCrate = rootProject.file("rust/sth-native")
val rustJniLibs = layout.buildDirectory.dir("rustJniLibs")
val rustAbis = mapOf("arm64-v8a" to "aarch64-linux-android", "x86_64" to "x86_64-linux-android")
val rustLibName = "libsth_native.so"
val hostRustLib = rustWork.resolve(
    "target/release/" + when {
        isWindowsHost -> "sth_native.dll"
        isMacHost -> "libsth_native.dylib"
        else -> "libsth_native.so"
    },
)
val cargoExe = File(System.getProperty("user.home"), ".cargo/bin/cargo" + if (isWindowsHost) ".exe" else "")
val ndkHostTag = when {
    isWindowsHost -> "windows-x86_64"
    isMacHost -> "darwin-x86_64"
    else -> "linux-x86_64"
}

val stageRustCrate = tasks.register<Sync>("stageRustCrate") {
    onlyIf { cargoExe.exists() }
    from(rustCrate) { exclude("target") }
    into(rustWork.resolve("crate"))
}

val cargoBuilds = rustAbis.map { (abi, triple) ->
    tasks.register<Exec>("cargoBuild" + abi.filter { it.isLetterOrDigit() }.replaceFirstChar { it.uppercase() }) {
        dependsOn(stageRustCrate)
        onlyIf { cargoExe.exists() }
        inputs.dir(rustCrate.resolve("src"))
        inputs.file(rustCrate.resolve("Cargo.toml"))
        outputs.file(rustWork.resolve("target/$triple/release/$rustLibName"))
        workingDir(rustWork.resolve("crate"))
        val linker = android.ndkDirectory.resolve("toolchains/llvm/prebuilt/$ndkHostTag/bin/${triple}26-clang" + if (isWindowsHost) ".cmd" else "")
        environment("CARGO_TARGET_DIR", rustWork.resolve("target").absolutePath)
        environment("CARGO_TARGET_" + triple.uppercase().replace('-', '_') + "_LINKER", linker.absolutePath)
        commandLine(cargoExe.absolutePath, "build", "--release", "--lib", "--target", triple)
    }
}

val cargoBuildHost = tasks.register<Exec>("cargoBuildHost") {
    dependsOn(stageRustCrate)
    onlyIf { cargoExe.exists() }
    inputs.dir(rustCrate.resolve("src"))
    inputs.file(rustCrate.resolve("Cargo.toml"))
    outputs.file(hostRustLib)
    workingDir(rustWork.resolve("crate"))
    environment("CARGO_TARGET_DIR", rustWork.resolve("target").absolutePath)
    commandLine(cargoExe.absolutePath, "build", "--release", "--lib")
}

val copyRustJniLibs = tasks.register<Sync>("copyRustJniLibs") {
    dependsOn(cargoBuilds)
    rustAbis.forEach { (abi, triple) ->
        from(rustWork.resolve("target/$triple/release")) {
            include(rustLibName)
            into(abi)
        }
    }
    into(rustJniLibs)
}

android.sourceSets.getByName("main").jniLibs.srcDir(rustJniLibs)
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") }.configureEach {
    dependsOn(copyRustJniLibs)
}
tasks.withType<Test>().configureEach {
    dependsOn(cargoBuildHost)
    systemProperty("sth.native.host", hostRustLib.absolutePath)
}
