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

        // Kunci API abyss.to dibaca dari .env di akar proyek, bukan ditulis di
        // berkas ini, supaya tidak ikut ter-commit. Berkasnya masuk .gitignore.
        // Tanpa .env, nilainya kosong dan halaman episode menampilkan keadaan
        // gagal, bukan build yang gagal.
        buildConfigField("String", "ABYSS_API_KEY", "\"${kunciAbyss()}\"")
    }

    buildFeatures {
        // BuildConfig dipakai Shell untuk membaca kunci abyss di atas.
        buildConfig = true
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

/**
 * Membaca ABYSS_API_KEY dari berkas .env di akar proyek.
 *
 * Barisnya diambil apa adanya, lalu tanda kutip di tepinya dibuang supaya nilai
 * boleh ditulis dengan atau tanpa kutip. Berkas yang tidak ada menghasilkan
 * string kosong, bukan kegagalan build: kunci memang hanya ada di mesin yang
 * mengisinya.
 */
fun kunciAbyss(): String {
    val berkas = rootProject.file(".env")
    if (!berkas.exists()) return ""

    val baris = berkas.readLines()
        .firstOrNull { it.trimStart().startsWith("ABYSS_API_KEY=") }
        ?: return ""

    return baris.substringAfter('=').trim().trim('"', '\'')
}
