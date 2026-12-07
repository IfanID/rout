import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.rout.app.runningman"
    compileSdk = 37

    defaultConfig {
        minSdk = 31
    }

    // Tanpa konfigurasi build type dan splits: modul ini selalu ikut APK app,
    // dan pemecahan ABI terjadi di sana.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }

    // Kamus terjemahan dikirim sebagai berkas SQLite; ia dibaca lewat file
    // descriptor supaya ukurannya bisa dibandingkan tanpa membuka basisnya.
    androidResources {
        noCompress += "db"
    }
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
    }
}

dependencies {
    // Isi halaman dibaca lewat repositori di modul data, jadi tipe model dan
    // antarmuka repositorinya ikut tampil di API publik modul ini.
    api(project(":data"))

    // BackHandler dipakai untuk menutup halaman intern modul lewat tombol
    // kembali sistem, tanpa menyentuh navigasi milik app.
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Pemutar Arsip Episode berjalan di perangkat ini sendiri, bukan di WebView
    // abyss. ExoPlayer memutar berkasnya, dan media3-ui memasang permukaan
    // gambar beserta penampil subtitle-nya. hls ikut karena aliran Viu berbentuk
    // m3u8, sedangkan abyss berbentuk MP4.
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.ui)

    // Penyiap terjemahan subtitle Viu: hasilnya disiapkan sekali per episode di
    // latar, bukan dihitung ulang setiap pemutaran.
    implementation(libs.androidx.work.runtime.ktx)
    // Penerjemah Inggris ke Indonesia yang berjalan di perangkat sendiri.
    implementation(libs.google.mlkit.translate)

    testImplementation(libs.junit)
}
