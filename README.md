# FatiTube — Stage 5.1

Project Android Kotlin + Jetpack Compose. Stage 5 menambahkan penyimpanan lokal SQLite untuk antrean unduhan dan riwayat browser.

## Perubahan
- `LocalDatabase.kt`: database `fatitube.db`, tabel `downloads` dan `browser_history`. Riwayat dibatasi 300 kunjungan terbaru.
- `Downloads.kt`: antrean unduhan sekarang dibaca/disimpan melalui SQLite, bukan SharedPreferences JSON.
- `AdBlocker.kt`: filter domain iklan/pelacak yang dikenal untuk permintaan WebView. Bisa diaktifkan/nonaktifkan dari Pengaturan.
- Pengaturan menampilkan riwayat browser dan tombol hapus riwayat.
- Versi aplikasi dinaikkan ke 0.5.1 (versionCode 6).
- Halaman Pengaturan diperluas: Tampilan, Privasi dan keamanan, Browser, Penyimpanan dan download, serta Tentang aplikasi.
- Riwayat browser menampilkan jumlah kunjungan dan menyediakan aksi hapus.
- AdBlock Browser memiliki sakelar aktif/nonaktif dan penjelasan batasan pemblokiran.

## Catatan penting AdBlock
Filter ini hanya memblokir permintaan ke domain iklan/pelacak yang tercantum dan dapat membantu membersihkan sebagian situs web. Ini **tidak menjamin penghapusan iklan video YouTube**; iklan yang disajikan langsung/terintegrasi oleh YouTube tidak selalu dapat dibedakan secara aman oleh WebView. Tidak ada bypass DRM atau mekanisme untuk mengakali pembatasan platform.

## Build
Workflow GitHub Actions `.github/workflows/build.yml` menjalankan `gradle testDebugUnitTest assembleDebug` dengan Java 17 dan mengunggah APK Debug sebagai artifact `FatiTube-debug`.
