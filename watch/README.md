# Aplikasi jam Arahin

| Jam | Sumber | Hasil build | Status |
|---|---|---|---|
| Wear OS 3+ | [android/wear](../android/wear) | `android/out/Arahin-WearOS-v0.17.0.apk` | Terbangun. Tampilan diperiksa di emulator HP berukuran jam. |
| Amazfit, Zepp OS 3+ | [zepp](zepp) | `watch/out/Arahin-Amazfit.zab` | Terbangun. Lulus simulasi. |
| Xiaomi/Redmi, Vela | [xiaomi](xiaomi) | `watch/out/Arahin-Xiaomi.rpk` | Terbangun. Lulus simulasi. |
| Garmin | [garmin](garmin) | `watch/out/Arahin-Garmin-*.prg` | Belum pernah dikompilasi. Perlu Connect IQ SDK. |
| Huawei GT dan Fit | [entry](entry) | Belum ada | Perlu DevEco Studio dan identitas Huawei. |

Belum ada yang diuji di jam fisik. Bangun Wear OS dengan `bash android/build.sh` dan jam lain dengan `bash watch/build.sh` (Node 22).

## Memasang

- **Wear OS:** aktifkan debug nirkabel di jam, lalu `adb -s ALAMAT_JAM install android/out/Arahin-WearOS-v0.17.0.apk`. APK HP dan jam harus memakai kunci yang sama.
- **Amazfit:** daftarkan aplikasi di konsol Zepp, ganti `appId` di [app.json](zepp/app.json), lalu jalankan `npx zeus login` dan `npx zeus preview` di folder zepp. Pindai kodenya dengan mode pengembang Zepp. Setelah itu isi kode pasangan dari HP di pengaturan aplikasi Arahin dalam Zepp.
- **Xiaomi/Redmi:** paket RPK memakai nama paket dan kunci yang sama dengan APK HP, sesuai [syarat Xiaomi](https://iot.mi.com/vela/quickapp/en/features/network/interconnect.html). Pemasangan bergantung pada model, wilayah dan firmware. Tidak semua model menerima aplikasi pihak ketiga.
- **Garmin:** pasang Connect IQ SDK dan profil perangkat lewat SDK Manager (perlu akun Garmin), masukkan `monkeyc` ke PATH, jalankan skrip build, lalu salin PRG yang sesuai ke `GARMIN/APPS` lewat USB. Model yang disiapkan: Forerunner 255, 255 Music, 265, 965, Venu 3 dan vívoactive 6.

[receiver.js](entry/src/main/js/default/pages/index/receiver.js) dan [turn.js](shared/turn.js) adalah sumber bersama. Salinannya di zepp dan xiaomi harus identik, dan `test.mjs` memeriksanya.

## Bahasa

Aplikasi jam tersedia dalam bahasa Inggris dan Indonesia. Bahasa aplikasi HP ikut di setiap pesan (`lang`), jadi pilihan di HP juga berlaku di jam. Sebelum pesan pertama, jam memakai bahasa sistemnya, atau Inggris bila bukan bahasa Indonesia.

# Penerima untuk Huawei Watch Fit 4

Folder entry berisi sumber halaman Lite Wearable dan konfigurasi modul. Belum ada HAP yang dapat dipasang. Pengujian yang lulus di Node menggunakan data nyata hasil encoder Arahin, dengan Wear Engine, layar dan vibrator simulasi.

## Menyiapkan build perangkat

1. Daftarkan aplikasi HP `id.arahin.app` dan jam `id.arahin.watch` dengan identitas pengembang sendiri. Ajukan akses informasi perangkat untuk [komunikasi Wear Engine](https://developer.huawei.com/consumer/en/doc/harmonyos-guides/p2p_communication). Periksa dukungan instalasi aplikasi di Watch Fit 4 untuk wilayah dan firmware target.
2. Buat proyek JS Lite Wearable di DevEco Studio sesuai [panduan integrasi SDK](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/integrating-fitnesstwatch-sdk-0000001052859174/). Gunakan Compile SDK 10 untuk versi SDK Lite yang dijelaskan di sana. Terapkan berkas entry/src/main dari folder ini ke proyek. Pertahankan pengaturan penandatanganan, ikon dan profil perangkat dari templat yang berlaku. Sesuaikan config.json dengan templat bila diperlukan.
3. Letakkan wearengine.js resmi di `entry/src/main/js/default/pages/wearengine.js`. SDK vendor tidak disertakan. Bangun dan tandatangani modul jam, lalu pasang lewat jalur pengembang Huawei yang tersedia untuk perangkat tersebut.
4. Bangun APK Android dengan parameter Gradle `-PhuaweiAppId=...` dan `-PwatchFingerprint=...` untuk ID aplikasi HP dan fingerprint sertifikat jam milik proyek. Daftarkan sertifikat APK yang benar pada proyek Huawei. Jangan masukkan kunci privat ke repositori. Build lokal memakai kunci debug. Untuk distribusi, gunakan konfigurasi rilis sendiri.
5. Di HP, aktifkan Wear Engine, beri akses perangkat dan buka penerima di jam. Kirim contoh saat diam. Bila Wear Engine sudah berfungsi, matikan penerusan notifikasi Arahin di Huawei Health jika pesan ganda muncul. Verifikasi hasil di jam, karena status pengiriman pada HP belum membuktikan pesan tampil.

## Kontrak versi 1

HP mengirim JSON UTF-8 berisi sesi, nomor urut, jam kirim, tanda simulasi dan akhir sesi. Bidang tampilan mencakup judul, arah, detail, ringkasan perjalanan, getar, ikon monokrom dan garis GPX opsional. Jika ikon hadir, ikon mendapat prioritas atas GPX. Rute GPX dinormalisasi ke kotak 0–100. Data ini tetap bisa menunjukkan bentuk perjalanan.

Jam menolak pesan yang terlalu lama, duplikat, sesi yang sudah ditutup dan simulasi ketika navigasi aktif. Jam HP dan jam tangan harus sinkron. Batas tampilan adalah 20 detik untuk tes dan 90 detik untuk navigasi. Aplikasi penerima harus tetap berjalan. Pengaktifan otomatis di latar belakang belum diverifikasi. Implementasi mengikuti antarmuka [contoh resmi Huawei](https://github.com/HMS-Core/hms-wear-engine-demo) dan [vibrator Lite Wearable](https://developer.huawei.com/consumer/en/doc/harmonyos-references/js-apis-system-vibrate/). Perlu uji perangkat untuk bentuk data yang dikembalikan SDK, dukungan karakter panah, tampilan, getaran, izin dan koneksi ulang.
