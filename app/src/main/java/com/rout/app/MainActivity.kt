package com.rout.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.rout.app.runningman.viu.jadwalkanTerjemahanViuTerakhir
import com.rout.app.runningman.viu.siapkanModelTerjemahanViu
import com.rout.app.ui.Shell
import com.rout.app.ui.theme.Theme

class MainActivity : ComponentActivity() {

    // Permintaan membuka halaman Episode by.viu dari kartu notifikasi. Dibaca
    // saat activity dibuat dan saat activity yang sudah hidup menerima niat
    // baru, karena kartunya bisa ditekan kapan saja.
    private val mintaViu = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Model terjemahan Viu disiapkan lebih awal, dibatasi jaringan tak
        // terukur, supaya pengguna tidak menunggu unduhan saat episode baru
        // datang. Kalau belum sempat, pekerjaan terjemahannya sendiri yang
        // mengunduh modelnya.
        siapkanModelTerjemahanViu(this)
        // Episode terbaru yang sudah tercatat ikut disiapkan kalau hasilnya
        // belum ada, supaya episode yang muncul sebelum fitur ini pernah jalan
        // tidak menunggu episode berikutnya.
        jadwalkanTerjemahanViuTerakhir(this)
        // Saat activity dibangun ulang (misalnya layar diputar), niat yang
        // sama masih menempel. Permintaannya tidak diulang supaya pemakai tidak
        // terlempar ke halaman Viu lagi setelah berpindah halaman.
        if (savedInstanceState == null) mintaViu.value = bacaPermintaan(intent)
        setContent {
            Theme {
                Shell(
                    mintaViu = mintaViu.value,
                    onViuDibuka = { mintaViu.value = false },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (bacaPermintaan(intent)) mintaViu.value = true
    }

    private fun bacaPermintaan(niat: Intent?): Boolean = niat?.action == AKSI_BUKA_VIU

    companion object {
        /** Penanda niat yang dibawa kartu notifikasi episode baru Viu. */
        const val AKSI_BUKA_VIU = "com.rout.app.action.BUKA_VIU_EPISODE"
    }
}
