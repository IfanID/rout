# Aturan R8 untuk build release. Compose dan AndroidX membawa aturannya
# sendiri lewat consumer rules, jadi tambahkan hanya aturan khusus rout.

# Pekerja WorkManager dibangun lewat nama kelas, bukan referensi langsung, jadi
# R8 tidak boleh membuang atau mengganti nama konstruktornya.
-keep class com.rout.app.runningman.viu.PenyiapTerjemahanViu
-keep class com.rout.app.runningman.viu.SiapkanModelTerjemahan
