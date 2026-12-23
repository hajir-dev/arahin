# Arahin

Navigasi motor untuk Android yang menampilkan petunjuk belokan di jam tangan. Tersedia dalam bahasa Indonesia dan Inggris. Statusnya masih prototipe dan belum diuji dalam perjalanan nyata atau di jam fisik.

## Fitur

- **Rute motor tanpa jalan tol** sebagai pilihan bawaan. Rute mobil tersedia di Pengaturan.
- **Peta interaktif** dengan pencarian lokasi, posisi HP dan impor GPX.
- **Petunjuk dari Google Maps.** Saat navigasi Google Maps berjalan, Arahin dapat meneruskan petunjuknya ke jam lewat akses baca notifikasi.
- **Lima jenis jam:** Huawei, Amazfit, Garmin, Wear OS dan Xiaomi/Redmi. Mode notifikasi tidak memerlukan aplikasi di jam.
- **Mode hemat daya** yang tidak memuat peta di HP.

## Isi repositori

| Folder | Isi |
|---|---|
| [android](android/README.md) | Aplikasi HP, aplikasi Wear OS, cara build dan pengujian |
| [watch](watch/README.md) | Aplikasi Amazfit, Xiaomi, Garmin dan Huawei, serta simulator jam |
| [docs](docs/privacy.html) | [Kebijakan privasi](https://hajir-dev.github.io/arahin/privacy.html), diterbitkan lewat GitHub Pages |
| [demo](demo) | Contoh kecil pembaca petunjuk yang berjalan di terminal |

## Build

Perlu JDK 17 atau lebih baru, Node 22, SDK Android platform 37.0 dan build-tools 36.0.0.

```bash
bash android/build.sh
bash watch/build.sh
```

Skrip pertama membuat APK HP dan Wear OS lalu menjalankan pengujian. Skrip kedua membuat paket Amazfit dan Xiaomi, serta Garmin bila Connect IQ SDK terpasang. Hasilnya ada di `android/out` dan `watch/out`.

Kunci debug dibuat otomatis bila `android/debug.jks` belum ada. Aplikasi HP dan jam harus memakai kunci yang sama. Simpan kunci itu, karena pembaruan aplikasi memerlukannya. Versi rilis dibuat dengan `bash android/release.sh` dan [kunci rilis tersendiri](android/README.md).

## Demo di terminal

Jalankan `sh demo/uji.sh` dengan JDK. [Panduan.java](demo/Panduan.java) mengubah teks petunjuk menjadi arah dan jarak. [Uji.java](demo/Uji.java) menjalankan 12 pengujian dengan contoh buatan.

| Judul dan teks simulasi | Tampilan |
|---|---|
| Dalam 1,2 km · Belok kiri ke Jl. Merdeka | 1  KIRI · 1200 m |
| 1.2 km · Turn left | Tidak dikirim ulang |
| 150 m · Belok kiri | 2  KIRI · 150 m |
| In 80 m · Turn right | 3  KANAN · 80 m |

## Layanan dan privasi

- Peta dari [OpenFreeMap](https://openfreemap.org/), pencarian dari [Photon](https://photon.komoot.io/), rute motor dari [Valhalla milik FOSSGIS](https://valhalla1.openstreetmap.de/) dan rute mobil dari [OSRM](https://project-osrm.org/). Data peta © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright).
- Kata pencarian dan posisi yang dibulatkan sekitar 1 km dikirim ke server pencarian. Posisi dan tujuan dikirim ke server rute setelah **Cari Rute** ditekan.
- Server tersebut adalah layanan publik untuk uji coba. Gunakan server sendiri sebelum distribusi.
- Arahin hanya memproses notifikasi Google Maps, walaupun izin Android memberi akses ke semua notifikasi.

Ikuti rambu di jalan. Atur tujuan saat berhenti.
