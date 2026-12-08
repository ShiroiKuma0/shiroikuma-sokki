import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Release signing is read from a gitignored keystore.properties when present.
// F-Droid builds without that file, producing an unsigned APK it verifies against
// the published (signed) binary for reproducible builds.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val hasReleaseSigning = keystorePropertiesFile.exists()
val keystoreProperties = Properties().apply {
    if (hasReleaseSigning) keystorePropertiesFile.inputStream().use { load(it) }
}

// Fork: our per-build counter, raised by `buildFork` after every successful build and started
// again at 0 on every new upstream tag — so "+N" reads as "our Nth build on this upstream base".
val forkBuildNumber = (project.findProperty("BUILD_NUMBER") as String?)?.trim()?.toIntOrNull() ?: 0
// Fork: the versionCode, a plain number raised by one per build — never reset, never computed.
val forkPlainVersionCode = (project.findProperty("FORK_VERSION_CODE") as String?)?.trim()?.toIntOrNull()
    ?: throw GradleException("FORK_VERSION_CODE missing from gradle.properties")

// Assigned inside defaultConfig below, consumed by `archivesName` / `buildFork` at the end.
var forkVersionName = ""
var forkVersionCode = 0

android {
    namespace = "com.xnotes"
    compileSdk = 36
    // Pinned toolchain for the vendored native builds (F-Droid reproducibility).
    ndkVersion = "27.0.12077973"

    defaultConfig {
        // Fork: installs side-by-side with upstream xnotes. The `com.xnotes` NAMESPACE above is
        // deliberately left alone — only the installed id differs, so rebases stay small.
        applicationId = "shiroikuma.sokki"
        minSdk = 26
        targetSdk = 36
        versionCode = 74
        versionName = "0.9.13"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        externalNativeBuild {
            cmake {
                arguments += "-DANDROID_STL=c++_static"
            }
        }

        // --- fork version tail (shiroikuma-sokki) -----------------------------------------
        // Upstream's two version literals above are never hand-edited: a rebase brings the new
        // base in by itself and these lines transform whatever they happen to say.
        //   versionName = "<upstream>+NNN"   e.g. 0.9.13+004
        //   versionCode = FORK_VERSION_CODE  (gradle.properties; one higher with every build)
        forkVersionCode = forkPlainVersionCode
        forkVersionName = "$versionName+${forkBuildNumber.toString().padStart(3, '0')}"
        versionCode = forkVersionCode
        versionName = forkVersionName

        // Fork: 白い熊's device is arm64. Upstream ships three ABIs of the vendored native
        // libs in one universal APK; we keep only the one that runs here, which cuts the native
        // payload to a third. Upstream's line above stays untouched so it never conflicts.
        ndk {
            abiFilters.clear()
            abiFilters += "arm64-v8a"
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    packaging {
        jniLibs {
            // The tree-sitter parser tables gzip ~6x: compressed packaging keeps the
            // APK at ~12MB instead of ~30MB, at the cost of extract-on-install.
            useLegacyPackaging = true
        }
    }

    // F-Droid rejects the AGP dependency-metadata block in the APK signing block.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            // R8 shrinks/optimises release builds (see proguard-rules.pro for the few keeps). R8
            // output is reproducible (pinned AGP fixes the R8 version + mapping); the one
            // non-reproducible artefact, the baseline profile, is dropped below (see ArtProfile).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Lists every values-* translation in the manifest so Android 13+ offers a per-app language.
    androidResources {
        generateLocaleConfig = true
        // Fork: Japanese is the one alternative to English. Upstream's Chinese stays in the tree
        // (deleting it would conflict on every sync) but is filtered out of the APK.
        localeFilters += listOf("en", "ja")
    }
}

// Fork: name the build outputs after the fork rather than upstream's "app".
base {
    archivesName = "shiroikuma-sokki_$forkVersionName"
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// F-Droid runs verified builds: its from-source APK must byte-match the released one. AGP's
// auto-merged baseline profile (assets/dexopt/baseline.prof, built from the Compose/AndroidX
// library profiles) is not reproducible across build hosts, so omit it from release builds.
// Tradeoff: slightly slower first-run startup (no ART pre-warm profile).
tasks.configureEach {
    if (name.contains("ArtProfile")) enabled = false
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.pdfbox.android)
    implementation(libs.androidsvg)
    implementation(libs.latex.base)
    implementation(libs.latex.parser)
    implementation(libs.latex.renderer)
    implementation(libs.bundles.commonmark)
    implementation(libs.androidx.documentfile)
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.json)
}

// Fork: the one build entry point. Assembles the signed release, copies the APK to ~/tmp under the
// family naming convention (never over an existing file), and raises BUILD_NUMBER and
// FORK_VERSION_CODE so the next build takes a fresh, unused +N and code.
tasks.register("buildFork") {
    group = "build"
    description = "Build the signed release APK, copy it to ~/tmp, and raise BUILD_NUMBER and FORK_VERSION_CODE."
    dependsOn("assembleRelease")

    // Configuration-cache-safe: capture every project-derived value HERE, at configuration time.
    // The doLast lambda must not touch `layout` / `rootProject` / any other project service.
    val apkName = "shiroikuma-sokki_${forkVersionName}_arm64-v8a.apk"
    val builtVersionCode = forkVersionCode
    val releaseApkDir = layout.buildDirectory.dir("outputs/apk/release")
    val userHome = providers.systemProperty("user.home")
    val propsFile = rootProject.file("gradle.properties")
    val currentBuildNumber = forkBuildNumber
    val currentVersionCode = forkPlainVersionCode

    doLast {
        val outputDir = releaseApkDir.get().asFile
        val targetDir = File(userHome.get(), "tmp")
        targetDir.mkdirs()

        val apk = outputDir.listFiles { _, name -> name.endsWith(".apk") }?.firstOrNull()
            ?: throw GradleException("No APK found in $outputDir")
        val targetFile = File(targetDir, apkName)
        // Never overwrite an earlier build: every build takes a fresh number.
        if (targetFile.exists()) throw GradleException("$targetFile exists already — refusing to overwrite it")
        apk.copyTo(targetFile, overwrite = false)
        println("[1;36m>>> ${targetFile.absolutePath}[0m")
        println("[1;36m>>> versionCode $builtVersionCode[0m")

        // Raise BUILD_NUMBER and FORK_VERSION_CODE so the next build cannot reuse this one's name
        // or code.
        val nextBuildNumber = currentBuildNumber + 1
        val nextVersionCode = currentVersionCode + 1
        propsFile.writeText(
            propsFile.readText()
                .replace("BUILD_NUMBER=$currentBuildNumber", "BUILD_NUMBER=$nextBuildNumber")
                .replace("FORK_VERSION_CODE=$currentVersionCode", "FORK_VERSION_CODE=$nextVersionCode"),
        )
        println(">>> FORK_VERSION_CODE raised to $nextVersionCode")
        println("[1;36m>>> BUILD_NUMBER bumped to $nextBuildNumber[0m")
    }
}
