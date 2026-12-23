# Aplikasi jam Arahin

| Jam | Sumber | Hasil build | Status |
|---|---|---|---|
| Wear OS 3+ | [android/wear](../android/wear) | `android/out/Arahin-WearOS-v0.19.0.apk` | Terbangun. Tampilan diperiksa di emulator HP berukuran jam. |
| Amazfit, Zepp OS 3+ | [zepp](zepp) | `watch/out/Arahin-Amazfit.zab` | Terbangun. Lulus simulasi. |
| Xiaomi/Redmi, Vela | [xiaomi](xiaomi) | `watch/out/Arahin-Xiaomi.rpk` | Terbangun. Lulus simulasi. |
| Garmin | [garmin](garmin) | `watch/out/Arahin-Garmin-*.prg` | Belum pernah dikompilasi. Perlu Connect IQ SDK. |
| Huawei GT dan Fit | [entry](entry) | `watch/out/Arahin-Huawei-unsigned.hap` dan `.app` | Terpasang dan terbuka di WATCH FIT 4. Petunjuk diperiksa di pratinjau Huawei SDK. Tanda tangani dengan `bash watch/huawei/sign.sh`. |

Kiriman petunjuk dari HP belum diuji di jam fisik mana pun. Bangun Wear OS dengan `bash android/build.sh` dan jam lain dengan `bash watch/build.sh` (Node 22).

## Memasang

- **Wear OS:** aktifkan debug nirkabel di jam, lalu `adb -s ALAMAT_JAM install android/out/Arahin-WearOS-v0.19.0.apk`. APK HP dan jam harus memakai kunci yang sama.
- **Amazfit:** daftarkan aplikasi di konsol Zepp, ganti `appId` di [app.json](zepp/app.json), lalu jalankan `npx zeus login` dan `npx zeus preview` di folder zepp. Pindai kodenya dengan mode pengembang Zepp. Setelah itu isi kode pasangan dari HP di pengaturan aplikasi Arahin dalam Zepp.
- **Xiaomi/Redmi:** paket RPK memakai nama paket dan kunci yang sama dengan APK HP, sesuai [syarat Xiaomi](https://iot.mi.com/vela/quickapp/en/features/network/interconnect.html). Pemasangan bergantung pada model, wilayah dan firmware. Tidak semua model menerima aplikasi pihak ketiga.
- **Garmin:** pasang Connect IQ SDK dan profil perangkat lewat SDK Manager (perlu akun Garmin), masukkan `monkeyc` ke PATH, jalankan skrip build, lalu salin PRG yang sesuai ke `GARMIN/APPS` lewat USB. Model yang disiapkan: Forerunner 255, 255 Music, 265, 965, Venu 3 dan vívoactive 6.

[receiver.js](entry/src/main/js/default/pages/index/receiver.js) dan [turn.js](shared/turn.js) adalah sumber bersama. Salinannya di zepp dan xiaomi harus identik, dan `test.mjs` memeriksanya.

## Bahasa

Aplikasi jam tersedia dalam bahasa Inggris dan Indonesia. Bahasa aplikasi HP ikut di setiap pesan (`lang`), jadi pilihan di HP juga berlaku di jam. Sebelum pesan pertama, jam memakai bahasa sistemnya, atau Inggris bila bukan bahasa Indonesia.

# Penerima untuk Huawei Watch Fit 4

Folder entry berisi sumber halaman Lite Wearable dan konfigurasi modul. Bahan toko ada di [huawei/store](huawei/store/teks.md) dan kebijakan privasi di [docs/privacy.html](../docs/privacy.html).

Lite Wearable berbeda dari jam lain, dan pengujian di Node tidak menangkap semuanya:

- CSS hanya mengenal selektor kelas dan id. Selektor tag diabaikan tanpa peringatan.
- Elemen dicari dengan `$refs`, karena `$element` tidak ada. Kanvas tidak punya `clearRect`, dan setiap gambar tetap tersimpan di memori. Gambar ulang hanya saat isinya berubah.
- Huruf bawaan tidak memuat panah, jadi panah di `common/` dibuat dari [turn.js](shared/turn.js).
- Teks panjang dipotong di tengah kata, jadi `fold` di [index.js](entry/src/main/js/default/pages/index/index.js) memecahnya di spasi.

Periksa perubahan tampilan dengan `previewer/liteWearable/bin/Simulator` dari SDK. Gambarnya dikirim lewat WebSocket pada port `-lws`.

Pengujian yang lulus di Node menggunakan data nyata hasil encoder Arahin, dengan Wear Engine, layar dan vibrator simulasi.

## Menyiapkan build perangkat

1. Aplikasi jam `id.arahin.watch` menggunakan App ID `6917625221391518673`. Pilih Sports watch untuk target `liteWearable`. Untuk komunikasi langsung, daftarkan identitas aplikasi HP `id.arahin.app` secara terpisah dan ajukan akses informasi perangkat untuk [Wear Engine](https://developer.huawei.com/consumer/en/doc/harmonyos-guides/p2p_communication). Distribusi Android tetap melalui Google Play.
2. Buka direktori `watch` sebagai proyek HarmonyOS FA dengan Hvigor 4.0.4 dan Compile SDK 10. Pasang komponen HarmonyOS toolchains serta OpenHarmony JS, ETS dan toolchains API 10. Ikuti [panduan integrasi Huawei](https://developer.huawei.com/consumer/en/doc/connectivity-guides/integrating-fitnesstwatch-sdk-0000001052859174/). Salin `wearengine.js` dari [SDK Lite Wearable 5.0.2.306](https://developer.huawei.com/consumer/en/doc/connectivity-Library/litewearable-sdk-cn-0000001705004353) ke `entry/src/main/js/default/pages/wearengine.js` pada mesin baru. SHA-256 arsip resmi adalah `64130a347647f00d734662523b5a26daca015e87ece7d5d916f19753759a1b56`.
3. Jalankan `hvigor assembleApp -m project -p product=default -p buildMode=release --no-daemon` dari folder `watch` setelah menyiapkan SDK dan Hvigor. Konfigurasi dalam repositori tidak menyertakan kredensial penandatanganan. Gunakan sertifikat dan profil rilis ArahinWatchRelease serta keystore pribadi di luar repositori. Salin hasil build ke `out/Arahin-Huawei-unsigned.hap` dan `.app`, lalu jalankan `bash watch/huawei/sign.sh`. Skrip mengambil kata sandi keystore dari entri Keychain `Arahin-Huawei-Release` atau memintanya bila entri itu tidak ada, menandatangani kedua paket dan memverifikasinya sebelum paket APP diunggah ke Package management. Lokasi kunci dapat diganti dengan `ARAHIN_HUAWEI_KEYS`. Untuk pengujian pribadi lewat DevEco Assistant, gunakan HAP dengan profil debug yang memuat perangkat uji. Lihat [petunjuk pengujian Huawei](https://developer.huawei.com/consumer/en/doc/lite-wearable-guides/lite-wearable-bpta-guide/).
   Untuk uji di jam lewat DevEco Assistant, jalankan `hvigor assembleHap -m module -p module=entry@default -p product=default -p buildMode=debug --no-daemon`. Mode ini menghasilkan `.bin`, satu-satunya isi HAP yang diterima DevEco Assistant. Salin `entry/build/default/outputs/default/bin/entry-default-unsigned.bin` ke `out/debug/Arahin-Huawei-unsigned.bin`, jalankan `bash watch/huawei/sign.sh debug` dari akar proyek, lalu salin `out/debug/Arahin-Huawei-debug.hap` ke `/sdcard/haps/` di HP. Profil debug harus memuat UDID jam.
4. Isi [phone.js](entry/src/main/js/default/pages/index/phone.js) dengan SHA-256 sertifikat APK HP, huruf besar tanpa titik dua. Nilai sekarang berasal dari kunci rilis yang dipakai [release.sh](../android/release.sh), jadi APK dari `build.sh` ditolak oleh aplikasi jam. Bila memakai Google Play, unggah kunci ini sebagai kunci App signing supaya nilainya tetap berlaku.
5. ID aplikasi Huawei untuk `id.arahin.app` dan sidik sertifikat jam sudah ada di [gradle.properties](../android/gradle.properties). Sidik jam memakai [format Huawei](https://developer.huawei.com/consumer/en/doc/connectivity-Guides/signature-0000001053969657): `id.arahin.watch_` diikuti kunci publik dalam Base64, bukan SHA-256. Sertifikat debug dan rilis jam memakai kunci yang sama. Build lain dapat menggantinya dengan `-PhuaweiAppId=...` dan `-PwatchFingerprint=...`. Daftarkan SHA-256 setiap sertifikat APK di layanan HUAWEI ID; saat ini sertifikat debug lokal dan sertifikat rilis sudah terdaftar. Jangan masukkan kunci privat ke repositori.
6. Di HP, aktifkan Wear Engine, beri akses perangkat dan buka penerima di jam. Kirim contoh saat diam. Bila Wear Engine sudah berfungsi, matikan penerusan notifikasi Arahin di Huawei Health jika pesan ganda muncul. Verifikasi hasil di jam, karena status pengiriman pada HP belum membuktikan pesan tampil.

## Kontrak versi 1

HP mengirim JSON UTF-8 berisi sesi, nomor urut, jam kirim, tanda simulasi dan akhir sesi. Bidang tampilan mencakup judul, arah, detail, ringkasan perjalanan, getar, ikon monokrom dan garis GPX opsional. Jika ikon hadir, ikon mendapat prioritas atas GPX. Rute GPX dinormalisasi ke kotak 0–100. Data ini tetap bisa menunjukkan bentuk perjalanan.

Jam menolak pesan yang terlalu lama, duplikat, sesi yang sudah ditutup dan simulasi ketika navigasi aktif. Jam HP dan jam tangan harus sinkron. Batas tampilan adalah 20 detik untuk tes dan 90 detik untuk navigasi. Aplikasi penerima harus tetap berjalan. Pengaktifan otomatis di latar belakang belum diverifikasi. Implementasi mengikuti antarmuka [contoh resmi Huawei](https://github.com/HMS-Core/hms-wear-engine-demo) dan [vibrator Lite Wearable](https://developer.huawei.com/consumer/en/doc/harmonyos-references/js-apis-system-vibrate/). Perlu uji perangkat untuk bentuk data yang dikembalikan SDK, dukungan karakter panah, tampilan, getaran, izin dan koneksi ulang.
