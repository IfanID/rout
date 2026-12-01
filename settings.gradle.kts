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
// Pembaca daftar episode abyss. Berdiri sebagai modul JVM murni supaya bisa
// dipakai dua pihak: aplikasi Android dan penerbit episodes.json di CI.
include(":abyss")
// Penerbit episodes.json. Jalan di JVM, memakai kunci abyss dari environment,
// jadi kunci tidak pernah masuk APK. Hanya alat, bukan bagian aplikasi.
include(":penerbit")
