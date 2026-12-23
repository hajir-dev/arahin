# Arahin untuk Android

Sebelum versi 0.14 aplikasi ini bernama M Navigation. Mulai 0.15 ID paketnya `id.arahin.app`, sehingga Android menganggapnya aplikasi baru. Aplikasi lama dengan ID `id.mnavigasi.relay` perlu dihapus agar petunjuk tidak terkirim dua kali.

## Rute motor dan bahasa · 0.13

- **Motor adalah kendaraan bawaan.** [Road](src/Road.java) meminta rute motor tanpa jalan tol dari server publik [Valhalla milik FOSSGIS](https://valhalla1.openstreetmap.de/). Pengecualian tol juga meniadakan jalur tol khusus motor, misalnya di Tol Bali Mandara. Mobil dapat dipilih di **Pengaturan → Kendaraan** dan memakai server OSRM. Posisi dan tujuan dikirim ke server itu begitu **Cari Rute** ditekan, tanpa dialog konfirmasi. Panduan di aplikasi menjelaskannya.
- Larangan motor mengikuti data OpenStreetMap. Waktu tempuh tidak memperhitungkan kemacetan. Ikuti rambu di jalan.
- **Bahasa** diatur di **Pengaturan → Bahasa**: Otomatis, Indonesia atau English. Otomatis memakai bahasa pertama di daftar bahasa perangkat yang didukung, lalu Inggris bila tidak ada. Pilihan ini juga berlaku di jam dan saat rute berjalan. Isi petunjuk dari Google Maps mengikuti bahasa Google Maps.
- Teks ada di kode berpasangan Inggris dan Indonesia melalui [Lang](src/Lang.java). Jenis belokan ada di [Move](src/Move.java), sehingga panah dan getaran tidak bergantung pada bahasa.

## Lima jenis jam · 0.12

Ketuk ikon jam → **Jenis jam** untuk memilih Huawei, Amazfit, Garmin, Wear OS atau Xiaomi/Redmi. Saat pertama kali dibuka, aplikasi meminta pengguna memilih salah satunya dan menandai aplikasi jam yang sudah terpasang. Bila pengguna menekan **Pilih nanti**, aplikasi mengikuti aplikasi jam yang terpasang di HP.

| Jam | Mode notifikasi | Sambungan langsung |
|---|---|---|
| Huawei | Huawei Health | [Wear Engine](links/HuaweiLink.java). Perlu persetujuan Wear Engine dari Huawei. |
| Amazfit | Zepp | [Port lokal](src/Feed.java) yang dibaca aplikasi jam lewat Zepp. Perlu kode pasangan. |
| Garmin | Garmin Connect | [Connect IQ](links/GarminLink.java) |
| Wear OS | Bawaan Android | [Data Layer](links/WearLink.java) |
| Xiaomi/Redmi | Mi Fitness | [SDK wearable Xiaomi](links/XiaomiLink.java) lewat Mi Fitness |

- Mode notifikasi tidak memerlukan aplikasi di jam. Sambungan langsung memerlukan [aplikasi jam](../watch/README.md).
- Setiap kali jenis jam dipilih, aplikasi mencoba sambungan langsung dan menampilkan hasilnya. Bila gagal, mode notifikasi dipakai dan tombol **Notifikasi uji** menunjukkan apakah jam menerimanya. Percobaan dapat diulang lewat ikon jam → **Sambungan langsung**.
- [Watch](links/Watch.java) hanya mengirim petunjuk terbaru dan mencoba ulang dua kali. Dalam mode hemat daya, notifikasi HP dihilangkan hanya setelah jam terbukti menerima pesan dalam 60 detik terakhir.
- Port Amazfit hanya terbuka di HP itu sendiri (127.0.0.1:47931) dan menolak permintaan tanpa kode, karena aplikasi lain di HP juga dapat mencobanya.
- Peta garis belum dikirim ke jam mana pun. Jam menerima arah, jarak, nama jalan, ETA, getaran, ikon dan garis GPX.

## APK uji

[APK uji lokal](out/Arahin-v0.19.0.apk) dibuat dari Java dan Android SDK. Paketnya `id.arahin.app`. Tidak perlu akun Arahin, backend, kunci Google Maps atau langganan. Mode notifikasi tidak memerlukan aplikasi di jam. Google Maps tetap menangani navigasi. Koneksi data dan ketersediaan rute mengikuti Google Maps.

## Cara menguji dengan Watch Fit 4 sambil berhenti

1. Hubungkan Watch Fit 4 ke Android melalui Huawei Health. Aktifkan akses notifikasi untuk Huawei Health.
2. Pasang APK uji di HP, lalu buka Arahin dan ketuk ikon jam → Notifikasi untuk mengizinkan pengiriman.
3. Di Huawei Health buka **Perangkat → Watch Fit 4 → Notifikasi**. Aktifkan sinkronisasi dan pilih Arahin. [Panduan Huawei untuk Watch Fit 4](https://consumer.huawei.com/id/support/content/in-id15945721/).
4. Pilih tujuan, tekan **Cari Rute** lalu **Mulai**. Periksa apakah petunjuk belokan muncul di jam. Jika hanya HP yang menerima, cek pengaturan Huawei Health, mode tidur dan Jangan Ganggu pada jam.
5. Untuk navigasi nyata, pilih ikon jam → **Akses baca**. Izin sistem ini luas. [Relay.java](src/Relay.java) memeriksa nama paket sebelum membaca teks dan hanya memproses Google Maps. Internet digunakan untuk memuat peta. Lokasi bersifat opsional dan hanya dipakai untuk titik posisi di peta. APK tidak meminta kontak atau mikrofon. Alamat dapat muncul di notifikasi dan riwayat sistem atau jam. Cabut akses untuk menghentikan penerusan.
6. Saat diam, mulai navigasi Google Maps. Bandingkan arah dan jarak di HP dan jam. Periksa perubahan petunjuk, pembatalan, serta layar terkunci. Pesan di jam dapat tertunda atau tertinggal. Gunakan Google Maps sebagai acuan.

## Mirror peta · prototipe 0.11

[Mirror](src/Mirror.java) mengirim jalan di sekitar posisi HP, rute dan posisi sebagai garis ke [simulator jam](../watch/sim/server.mjs) di komputer. Belum ada pengiriman ke jam fisik.

1. Hubungkan HP lewat USB dan jalankan `node watch/sim/server.mjs` dari akar proyek. Buka `http://localhost:8765`.
2. Klik **Nyalakan di HP** di halaman itu. Hentikan dari notifikasinya di HP. Aplikasi tidak punya tombol untuk alat uji ini.

Saat bergerak, peta berputar mengikuti arah jalan. Posisi ditampilkan sebagai panah. Rute GPX digambar bila tidak ada rute ke tujuan.

Setelah tujuan dipilih, **Cari Rute** menampilkan rute di HP. **Mulai** memperbesar peta ke panah posisi, mengikuti perjalanan dan mengirim petunjuk ke jam. Layanan [Ride](src/Ride.java) menjaga lokasi tetap terbaca saat layar mati, dengan notifikasi yang memuat tombol **Berhenti**. Bagian rute yang sudah dilewati tidak digambar lagi. **Berhenti** mengakhirinya. Semuanya diatur [Trail](src/Trail.java). [Road](src/Road.java) meminta rute motor dari Valhalla, atau rute mobil dari [OSRM](https://project-osrm.org/). Petunjuk belokannya muncul di kartu, notifikasi dan jam. Bila navigasi Google Maps sedang berjalan, petunjuk Google Maps yang dipakai. Posisi dan tujuan dikirim setelah **Cari Rute** ditekan. Rute diminta ulang setelah keluar jalur lebih dari 5 detik. Kedua server ini untuk uji coba, bukan untuk distribusi.

Mirror memakai layanan latar depan, sehingga tetap berjalan saat Google Maps dibuka atau layar mati. Mode hemat daya tidak menghentikannya. Layanan ini hanya dapat dinyalakan lewat adb, dan soketnya hanya menerima adb.

Jam selalu memakai **peta garis**, bukan gambar PNG. [Lines](src/Lines.java) mengambil jalan dari ubin vektor OpenFreeMap, lalu mengirim area 1,2 × 1,2 km sekali (sekitar 7 KB dalam pesan di bawah 1 KB). Setelah itu hanya posisi dan arah yang dikirim, paling besar 66 byte dalam uji. [map.js](../watch/entry/src/main/js/default/pages/index/map.js) yang menggambarnya pada ukuran layar Watch Fit 4 (408 × 480). Area baru dikirim setelah posisi lebih dari 300 m dari pusatnya.

Kecepatan kirim Wear Engine dan konsumsi baterai belum diukur.

## Lokasi perangkat · 0.6

Titik biru di peta menunjukkan posisi HP beserta lingkaran akurasinya. Izin lokasi diminta sekali saat peta pertama dibuka. Ikon panah di atas tombol perbesar memusatkan peta dan mengikuti posisi. Geser peta untuk berhenti mengikuti. Titik menjadi abu-abu bila posisi tidak diperbarui selama 30 detik. Posisi dibaca dari GPS dan jaringan Android hanya selama peta terbuka atau rute berjalan, termasuk dalam mode hemat daya, dan tidak disimpan. Alat uji Mirror juga membacanya selama dinyalakan. Tanpa izin, peta tetap berfungsi dengan tampilan awal Jakarta.

## Ikon Android · 0.5

Kontrol peta, panel izin, pengaturan dan mode hemat daya menggunakan [Phosphor Icons](https://github.com/phosphor-icons/core) versi 2.1.1. Ikon aplikasi adalah gambar sendiri: huruf A sebagai panah navigasi dengan jalan di tengahnya. Sumber SVG ada di [art](../art), dan `java android/tools/Logo.java` membuat ulang semua ukurannya untuk HP dan jam. Arah manuver di kartu memakai panah tebal. Teks notifikasi dan pesan jam tetap memakai karakter panah agar terbaca saat hanya teks yang diteruskan.

[Lisensi MIT](src/main/assets/licenses/Phosphor-Icons.txt) disertakan di APK. Ikon sudah berbentuk VectorDrawable lokal dan tidak membutuhkan jaringan. Untuk membuat ulang berkas, unduh paket npm `@phosphor-icons/core@2.1.1`, ekstrak, lalu jalankan `node android/tools/icons.mjs /lokasi/package` dari akar proyek.

## Mode hemat daya · 0.4

Ketuk ikon baterai di samping tombol Cari Rute atau buka Pengaturan → Hemat daya. Pilihan ini tersimpan sampai dinonaktifkan. Ketuk ikon jam untuk mengecek izin. Mulai rute lalu kunci layar HP. Ketuk **Kembali ke peta** untuk keluar.

- Dalam mode ini aplikasi membuka layar status gelap tanpa membuat MapView atau menjalankan pembaruan layar setiap 1,5 detik. Hanya perubahan status sesi dan pembukaan ulang layar yang memperbarui status navigasi. Petunjuk arah tidak ditampilkan di halaman ini.
- Penerusan ke Huawei Health tetap menggunakan notifikasi Android. Notifikasi dapat terlihat di HP. Jangan menonaktifkan kanal notifikasi Arahin untuk menyembunyikannya karena jam bisa kehilangan petunjuk. Getaran yang dipicu langsung oleh Arahin dimatikan selama mode hemat. Setelan sistem, Google Maps dan Huawei Health tetap berlaku.
- Arah, jarak dan nama jalan yang berubah langsung diproses. Pembaruan ringkasan saja dibatasi satu per 15 detik ketika ada notifikasi baru. Duplikat identik disaring selama 45 detik. Tidak ada pengiriman berkala tanpa notifikasi sumber.
- Pada build Wear Engine terkonfigurasi dengan mode langsung aktif, aplikasi melewati notifikasi Arahin dan tidak mengirim garis GPX selama mode hemat. Jalur ini belum tersedia dalam APK uji.
- Mode hemat tidak mengubah pengaturan baterai Android dan tidak menghentikan layanan GPS Google Maps. Penghematan konsumsi baterai pada HP fisik belum diukur.

## Peta interaktif

- Bantuan peta ada di **Pengaturan → Panduan**. Ikon pengaturan dan jam membuka panel dengan bantuan masing-masing. Tekan lama ikon untuk membaca labelnya.
- [Peta jalan](src/Atlas.java) memakai MapLibre Android dan [OpenFreeMap](https://openfreemap.org/quick_start/). Jakarta adalah tampilan awal sampai lokasi HP tersedia. Ketuk titik atau cari lokasi untuk memilih tujuan.
- [Pencarian lokasi](src/Place.java) memakai server publik [Photon](https://photon.komoot.io/) dengan data OpenStreetMap. Permintaan dikirim 0,7 detik setelah pengguna berhenti mengetik, minimal 3 huruf, berisi kata pencarian dan posisi yang dibulatkan sekitar 1 km. Hasil yang namanya cocok didahulukan, lalu yang terdekat. Paling banyak enam hasil dalam jarak 100 km ditampilkan. **Tampilkan semua** membuka sisanya. Server ini hanya untuk pencarian sesekali. Sebelum distribusi, gunakan server sendiri.
- Ikon lapisan mengganti tema. Ikon bingkai memusatkan titik, rute GPX atau lokasi HP. Saat pemuatan gaya peta gagal, gunakan ikon coba lagi. Area yang sedang dilihat dapat diketahui server peta melalui permintaan data jaringan. Atribusi peta tampil 6 detik atau sampai peta digeser, lalu menjadi ikon info di pojok sesuai [pedoman OpenStreetMap](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines). Rinciannya juga ada di **Pengaturan → Data peta**. Data jalan © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright) dan OpenMapTiles.
- Ikon jalur di bilah atas membuka pilihan impor, contoh Jakarta, tampilkan dan hapus rute. Berkas GPX diproses lokal. Geometri GPX dan notifikasi tidak dikirim sebagai berkas ke penyedia peta. Peta ini tidak menunjukkan geometri rute Google Maps secara langsung.

## Petunjuk perjalanan

- Di HP Xiaomi, izin baca saja tidak cukup. HyperOS menolak layanan pembaca bila **Mulai otomatis** mati, terutama setelah pembaruan atau setelah aplikasi digeser tutup. Arahin mencoba menyambung ulang saat dibuka. Aktifkan lewat ikon jam → **Mulai otomatis** agar tetap berjalan.

- [Guide](src/Guide.java) mengenali sejumlah instruksi Indonesia dan Inggris. Jarak manuver diambil dari instruksi. Sisa jarak, durasi dan ETA menggunakan subteks dan informasi tambahan jika tersedia. Format lain mungkin terlewat.
- Jika arah tidak diketahui, [Relay](src/Relay.java) mencoba memakai ikon besar asli di notifikasi dan [Glyph](src/Glyph.java) membuat versi monokrom untuk jalur langsung. Aplikasi tidak menebak arah dari nama jalan. Bentuk ikon dapat hilang bila kontrasnya rendah.
- [Trip](src/Trip.java) memberi ID dan nomor urut per perjalanan. Peringatan muncul ketika manuver masuk rentang 200 m dan 50 m. Lompatan langsung ke bawah 50 m memberi satu peringatan. Pengulangan petunjuk sama ditahan 45 detik. Notifikasi HP berakhir setelah 90 detik. Mirror dan jalur langsung diperpanjang tiap 40 detik selama notifikasi Google Maps masih ada. Pada penghapusan notifikasi sumber, aplikasi menunggu 900 ms untuk pembaruan pengganti.
- Mode Huawei Health memakai notifikasi lokal. Huawei Health menentukan pembaruan yang diteruskan dan getaran jam. Penghapusan di HP belum tentu menghapus pesan jam. Mode ini tidak mengendalikan layar jam. Getaran HP bersifat opsional.
- [Pembaca GPX](src/Gpx.java) memuat segmen pertama rute atau trek GPX di memori. Maksimal 3 MB dan 50.000 titik. [Contoh GPX](contoh.gpx) menggunakan rute Jakarta dari OSRM dengan data OpenStreetMap. Pratinjau di HP memakai titik asli. Untuk jam, garis disederhanakan hingga 42 titik. Notifikasi Maps tidak menyediakan geometri lengkap.
- [Pengirim Wear Engine](links/HuaweiLink.java) dan [penerima jam](../watch/README.md) disiapkan untuk tampilan khusus. Untuk Huawei, APK uji memakai penerusan notifikasi. ID aplikasi Huawei dan sidik sertifikat jam sudah terpasang, tetapi koneksi langsung baru berfungsi setelah Huawei menyetujui izin Wear Engine. SDK JS dan profil rilis jam sudah tersedia secara lokal. Lihat panduan build jam untuk persyaratan SDK 10.

## Build dan pengujian

Gunakan JDK 17 atau lebih baru, Node 22, SDK Android platform 37.0 dan build-tools 36.0.0. Dari akar proyek jalankan `bash android/build.sh`. Di Mac ini Node tersedia lewat nvm. Skrip mengunduh SDK Xiaomi sekali dari situs resminya dan memeriksa checksum. Gradle wrapper membangun APK HP dan Wear OS, lalu menguji paket data dari Java di penerima JavaScript. Kunci lokal khusus pengujian dikecualikan dari Git.

Untuk versi rilis jalankan `bash android/release.sh`. Skrip membuat `out/Arahin-v<versi>-release.apk` dan APK Wear OS dengan kunci rilis di `~/Library/Application Support/Arahin/AndroidRelease/arahin-android.p12`, lalu memastikan sertifikatnya sama dengan yang dikenali aplikasi jam Huawei. Kata sandinya ada di Keychain, layanan `Arahin-Android-Release`. Cadangkan berkas kunci dan kata sandinya, karena tanpa keduanya aplikasi yang sudah terpasang tidak bisa diperbarui. Android menolak memasang versi rilis di atas versi uji, jadi copot versi uji lebih dulu.

Versi 0.19.0 lulus 157 pemeriksaan Java, simulasi aplikasi Amazfit dan Xiaomi, 13 pemeriksaan logika penerima, 8 pemeriksaan halaman dengan SDK simulasi, 17 pemeriksaan peta garis dan 3 pemeriksaan jarak. Di emulator Android API 37, petunjuk rute motor terbaca lewat port Amazfit, dan pergantian bahasa saat rute berjalan sampai ke pesan jam. Pada versi 0.12.0, pilihan Garmin, Wear OS dan Xiaomi kembali ke mode notifikasi bila jam tidak ada. Satu perjalanan penuh dengan lokasi palsu diuji pada versi 0.11.2. Tanda tangan APK sama dengan versi 0.1. Belum diuji dengan perjalanan nyata, Huawei Health atau jam fisik. Gunakan petunjuk Google Maps sebagai acuan jika pesan terlambat atau tidak lengkap.
