import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.rout.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.rout.app"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "0.0.1"
    }

    // Satu APK per ABI, dan hanya arm64 untuk HP ini. Selain mengecilkan
    // berkas, sufiks ABI di nama APK dipakai android-build untuk memilih
    // APK yang dipindah ke storage.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = false
        }
    }

    buildTypes {
        debug {
            // Paket debug dibedakan supaya build debug dan build rilis bisa
            // terpasang berdampingan di HP yang sama.
            applicationIdSuffix = ".dev"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }
}

// Toolchain dan bytecode Kotlin disamakan di Java 25, sejalan dengan
// compileOptions di atas.
kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
    }
}

dependencies {
    // Halaman Running Man berdiri sebagai modul sendiri supaya isinya bisa
    // diubah tanpa menyentuh layar lain.
    implementation(project(":running-man"))

    // Shell merakit repositori isi Running Man di sini, jadi modul data ikut
    // jadi dependensi app.
    implementation(project(":data"))

    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    // material3 1.5.0 tidak lagi menarik material-icons-core, jadi ditambahkan
    // sendiri; versinya tetap diatur compose-bom.
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
