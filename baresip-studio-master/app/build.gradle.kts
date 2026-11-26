import com.android.build.api.dsl.ApplicationExtension
import java.io.File

plugins {
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    id("com.android.application")
}

val uploadStore = providers.environmentVariable("SWUSIP_UPLOAD_KEYSTORE")
val uploadStorePassword = providers.environmentVariable("SWUSIP_UPLOAD_STORE_PASSWORD")
val uploadAlias = providers.environmentVariable("SWUSIP_UPLOAD_KEY_ALIAS")
val uploadKeyPassword = providers.environmentVariable("SWUSIP_UPLOAD_KEY_PASSWORD")
val uploadSigningAvailable = listOf(uploadStore, uploadStorePassword, uploadAlias, uploadKeyPassword)
    .all { !it.orNull.isNullOrBlank() }

configure<ApplicationExtension> {
    compileSdk = 37
    ndkVersion = "30.0.16248370"
    defaultConfig {
        applicationId = "ug.go.mwe.swusip"
        minSdk = 28
        targetSdk = 36
        versionCode = 593
        versionName = "1.0.7-internal"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        @Suppress("UnstableApiUsage")
        externalNativeBuild {
            cmake {
                cFlags += "-DHAVE_INTTYPES_H"
                arguments.addAll(listOf("-DANDROID_STL=c++_shared", "-DCMAKE_SHARED_LINKER_FLAGS=-Wl,-z,max-page-size=16384"))
            }
        }
        ndk {
            // noinspection ChromeOsAbiSupport
            abiFilters.addAll(providers.gradleProperty("swusipAbis")
                .orElse("arm64-v8a").get().split(","))
        }
        vectorDrawables.useSupportLibrary = true
    }
    if (uploadSigningAvailable) {
        signingConfigs.create("playUpload") {
            val keystore = file(uploadStore.get()).canonicalFile.toPath()
            val checkout = rootProject.projectDir.parentFile.canonicalFile.toPath()
            require(File(uploadStore.get()).isAbsolute && !keystore.startsWith(checkout)) {
                "SWUSIP_UPLOAD_KEYSTORE must be an absolute path outside the source checkout."
            }
            storeFile = keystore.toFile()
            storePassword = uploadStorePassword.get()
            keyAlias = uploadAlias.get()
            keyPassword = uploadKeyPassword.get()
        }
    }
    buildTypes {
        debug {}
        release {
            if (uploadSigningAvailable) signingConfig = signingConfigs.getByName("playUpload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
        compose = true
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.31.6"
        }
    }
    namespace = "com.tutpro.baresip"

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

tasks.matching { it.name == "signReleaseBundle" || it.name == "bundleRelease" }.configureEach {
    doFirst {
        check(uploadSigningAvailable) {
            "Play release requires all four SWUSIP_UPLOAD_* environment variables."
        }
    }
}

kotlin {
    jvmToolchain(21)
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose_compiler")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("net.sf.kxml:kxml2:2.3.0")
    androidTestImplementation("androidx.test:runner:1.5.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    implementation(libs.androidx.foundation.android)
    implementation(libs.androidx.runtime.livedata)
    implementation(libs.androidx.compose.material3)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.ui)
    implementation(libs.kotlin.stdlib.jdk8)
    implementation(libs.material)
    implementation(libs.androidx.preference.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.coil.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.navigation.runtime.android)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui.text)
    implementation(libs.mmslib)
}
