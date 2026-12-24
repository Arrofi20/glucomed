# GlucoMed

GlucoMed adalah aplikasi Android pendukung keputusan klinis (Clinical Decision Support System) berbasis pedoman nasional (PNPK & PERKENI) untuk membantu pemantauan dan tata laksana pasien diabetes secara terstruktur.

Disclaimer Klinis GlucoMed berfungsi sebagai sistem pendukung keputusan klinis berbasis pedoman, bukan pengganti penilaian klinis dokter maupun alat diagnosis otomatis.

---

## Latar Belakang

- Masalah Dokter yang menangani pasien diabetes perlu mencatat gula darah, HbA1c, eGFR, dan obat tiap kunjungan, lalu membandingkannya dengan target pedoman. Jika dilakukan secara manual, pengecekan ini memakan waktu.
- Pengguna Dokter spesialis penyakit dalam (untuk pencatatan & pemantauan kunjungan) dan Pakar klinis (untuk mengatur basis aturan klinis).
- Kapan Digunakan Saat kunjungan pasien diabetes, guna mencatat hasil pemeriksaan dan langsung melihat status pasien terhadap target.
- Tujuan Untuk mengetahui status pasien terhadap target acuan, melihat tren hasil pemeriksaan, serta mendapatkan peringatan klinis beserta alasan dan sumber acuannya.

---

## Fitur Utama

### 1. Mode Dokter (Pencatatan & Evaluasi Klinis)
- Manajemen Pasien Lokal Tambah, cari, filter berdasarkan tipe diabetes (`DMT2 Dewasa`, `DMT2 AnakRemaja`, `DMT1 AnakRemaja`, `DMT1 Dewasa`, `Gestasional (DMG)`), serta pencatatan riwayat alergi obat.
- Input Kunjungan Lengkap Pencatatan glukosa darah kapiler berdasarkan jenis waktu (`Puasa`, `Sebelum makan`, `1 jam PP`, `2 jam PP`, `Sebelum tidur`, `Sewaktu`), HbA1c, eGFR, status kondisi katabolik, catatan klinis, dan pemilih obat terstruktur dari 9 golongan terapi (26 obat).
- Evaluasi & Peringatan Klinis Otomatis Mendeteksi peringatan berdasarkan tingkat prioritas (`KRITIS`, `PERHATIAN`, `INFORMASI`) beserta detail alasan dan rujukan pedoman, mencakup
    - Kontraindikasi alergi obat tercatat
    - Kontraindikasi & peninjauan dosis Metformin berdasarkan nilai eGFR
    - Perhatian Glinid pada eGFR rendah (opsional, dapat diaktifkan oleh Pakar)
    - Kesesuaian terapi (DM Tipe 1 tanpa insulin & DM Gestasional dengan obat oral)
    - Hipoglikemia kapiler & hipoglikemia berulang
    - Hiperglikemia tinggi  kondisi katabolik (DMT2)
    - HbA1c di atas target 2 kali berturut-turut
    - Evaluasi status Target Individual dokter serta penandaan Tidak Dinilai untuk parameter di luar cakupan pedoman tertentu
- Grafik Tren Interaktif Visualisasi tren Glukosa dan HbA1c terhadap garis batas target menggunakan Vico Charts.
- Ekspor Ringkasan PDF Cetak atau simpan ringkasan klinis pasien dalam format 1 halaman PDF.

### 2. Mode Pakar (Kurasi Basis Aturan)
- Isolasi Hak Akses Akun Pakar hanya memiliki wewenang untuk meninjau, mengubah parameter numerik pedoman (target glikemik & ambang kewaspadaan), dan mengaktifkanmenonaktifkan golongan obat opsional (Glinid) tanpa akses ke daftar maupun data rekam medis pasien.
- Distribusi Aturan ke Dokter Sinkronisasi pembaruan versi aturan klinis via Firebase Firestore (`ruleslatest`). Aplikasi Dokter akan mendeteksi versi baru secara otomatis dan meminta konfirmasi Dokter sebelum diterapkan.

### 3. Keamanan & Privasi Data
- Penyimpanan Lokal (Offline-First) Seluruh identitas dan rekam medis pasien tersimpan lokal di perangkat menggunakan Room Database dan tidak diunggah ke cloud.
- Autentikasi Berlapis Login berbasis Nomor STR (Dokter) atau Kode Aktivasi (Pakar), penguncian sesi dengan PIN 6 digit, lupa kata sandi verifikasi offline, serta hashing kode aktivasi dengan SHA-256 + salt.
- Cadangan & Pulihkan Data Mendukung ekspor dan impor cadangan lokal (`.json`) melalui Storage Access Framework (SAF) dengan validasi isolasi peran (Dokter - Pakar) dan konfirmasi pengalihan kepemilikan data jika terdapat perbedaan STR.

---

## Teknologi & Konfigurasi Proyek

- Bahasa & Runtime Kotlin, Java 17
- Antarmuka (UI) Jetpack Compose (Material 3, `compose-bom2024.06.00`), Navigation Compose `2.7.7`
- Basis Data Lokal Room Database `2.6.1` (5 tabel inti) & DataStore Preferences `1.1.1`
- Sinkronisasi Aturan Firebase Firestore (`firebase-bom33.1.2`, path `ruleslatest`)
- Visualisasi Grafik Vico Charts `1.15.0`
- Konfigurasi SDK & Rilis
    - `applicationId` `com.group2.glucomed`
    - `versionName` `1.0.0` (`versionCode` `1`)
    - `minSdk` 26 (Android 8.0 Oreo)
    - `targetSdk` 34 (Android 14)
    - `compileSdk` 34

---

## Cara Instalasi (Pengguna)

1. Buka halaman Releases pada repositori ini.
2. Unduh berkas `GlucoMed.apk` versi terbaru.
3. Instal di perangkat Android (Android 8.0 atau lebih baru). Tidak diperlukan konfigurasi tambahan.

---

## Panduan Build Lokal (Developer  Kontributor)

1. Clone repositori
   ```bash
   git clone [httpsgithub.comArrofi20glucomed.git](httpsgithub.comArrofi20glucomed.git)
   cd glucomed