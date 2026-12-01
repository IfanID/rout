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
    // dan di penerbit ditambahkan sendiri, supaya kelasnya tidak dobel di APK.
    compileOnly(libs.org.json)
}
