import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
    }
}

dependencies {
    // Hanya untuk kompilasi. Di Android org.json sudah disediakan platform,
    // jadi kelasnya tidak perlu ikut dibungkus ke APK.
    compileOnly(libs.org.json)

    // Uji pembongkar halaman memakai org.json yang sama, kali ini di jalur uji
    // JVM tempat kelas platform tidak tersedia.
    testImplementation(kotlin("test"))
    testImplementation(libs.org.json)
}
