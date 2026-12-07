package com.rout.app.runningman.viu

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rout.app.data.runningman.viu.SimpananViu

/**
 * Layar masuk Viu yang berdiri sendiri.
 *
 * Dipisah dari shell Rout supaya formulir Viu mendapat tinggi penuh dan papan
 * ketiknya tidak berebut ruang dengan header dan navbar. Kredensial tidak pernah
 * dibaca aplikasi: yang disimpan cuma penanda sesi, sedangkan sesinya sendiri
 * tetap di cookie jar WebView.
 *
 * `configChanges` di manifes menjaga layar ini tidak dibangun ulang saat diputar,
 * jadi isian yang sedang diketik tidak hilang.
 */
class ViuLoginActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Layar masuk selalu gelap, jadi ikon bilah sistemnya dipaksa terang.
        // Kalau dibiarkan mengikuti mode HP, di mode terang ikonnya jadi gelap
        // dan hilang di atas latar hitam.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        setContent {
            TemaPemutarViu {
                ViuLoginScreen(
                    onSelesai = { masuk ->
                        if (masuk) {
                            SesiViu.simpan(this, true)
                            // Episode berbayar hanya bisa disiapkan setelah
                            // sesinya ada, jadi nomor terbaru yang sudah
                            // tercatat dicoba lagi sekarang. Modelnya juga
                            // disiapkan supaya terjemahan tidak menunggu unduhan.
                            siapkanModelTerjemahanViu(this)
                            val nomor = SimpananViu.baca(this)
                            if (nomor > 0) jadwalkanTerjemahanViu(this, nomor)
                        }
                        setResult(if (masuk) Activity.RESULT_OK else Activity.RESULT_CANCELED)
                        finish()
                    },
                )
            }
        }
    }
}
