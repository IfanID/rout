pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "rout"
include(":app")
// Sumber data berdiri sendiri supaya halaman Running Man dan halaman Cari
// membaca katalog yang sama, dan supaya isinya bisa diganti dari contoh ke
// jaringan tanpa menyentuh layar.
include(":data")
include(":running-man")
// Pemutar Media3 berdiri sendiri supaya kendali putar, setelan subtitle, dan
// mesin pemutarnya tidak menempel pada halaman Running Man.
include(":player")
// Pembaca berkas terbitan abyss. Berdiri sebagai modul JVM murni supaya kode
// jaringannya tidak bergantung pada platform Android.
include(":abyss")
