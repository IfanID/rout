import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
    }
}

dependencies {
    implementation(project(":abyss"))

    // Di sini org.json dipakai sebagai kelas sungguhan: penerbit jalan di JVM
    // biasa, tidak ada platform Android yang menyediakannya.
    implementation(libs.org.json)
}

application {
    mainClass.set("com.rout.app.penerbit.PenerbitKt")
}
