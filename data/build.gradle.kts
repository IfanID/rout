import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    // KSP yang membaca anotasi Room dan menulis kode basis datanya.
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.rout.app.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 31
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
    }
}

// Skema basis data ikut ditulis ke repo. Dengan begitu perubahan tabel bisa
// dibandingkan saat peninjauan, dan migrasinya bisa diuji, bukan baru ketahuan
// ketika aplikasi di HP dibuka.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Pembaca berkas terbitan abyss ada di modul JVM sendiri. Disebar (api)
    // karena tipe Episode dipakai layar di modul running-man.
    api(project(":abyss"))

    // Room sengaja tidak disebar ke modul lain: yang dipakai layar hanya model
    // dan antarmuka repositori, bukan anotasi maupun kelas basis datanya.
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Uji pembacaan jawaban Viu. Jalur uji JVM tidak menyediakan org.json milik
    // platform, jadi kelasnya ditambahkan sendiri.
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
