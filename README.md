# Secret AI Keyboard

Papan ketik (keyboard) Android **native** yang punya asisten AI rahasia. Semua fitur dibangun di atas **Enrai API** (`https://enrai.web.id/v1`) — tidak ada penyedia AI lain.

> **Penting:** Proyek ini dibuat untuk tujuan **belajar dan penggunaan pribadi**. Jangan gunakan untuk mencuri jawaban ujian, melewati proteksi aplikasi ujian (mis. CEB / CBT Exam Browser), atau hal-hal yang melanggar aturan. Modul "uji kompatibilitas" di aplikasi ini **transparan** — ia hanya melaporkan apa yang Android laporkan, tidak pernah mencoba membobol proteksi apa pun.

---

## Fitur

| Fitur | Keterangan |
| --- | --- |
| 🖮 Papan ketik nyata | Memakai `InputMethodService` asli Android, bukan demo. Punya layout huruf, simbol, angka, telepon, dan emoji. |
| 🤫 Ketuk spasi dua kali | **Ketuk spasi dua kali cepat** untuk membuka / menutup panel AI. Lebih andal daripada gestur dua jari; ketukan spasi biasa tetap mengetik spasi normal. |
| ✨ Panel AI di keyboard | Bertanya langsung ke Enrai tanpa membuka aplikasi lain. Punya status CLOSED / OPEN / LOADING / ERROR. |
| 🫧 Asisten melayang | Bubble bisa digeser, ada panel chat, bisa dicopy. Berjalan sebagai *foreground service* (ada notifikasi). |
| 🔐 Keamanan | API key disimpan **terenkripsi** (Android Keystore, AES/GCM). Tidak ada di kode, tidak di build, tidak di repo, tidak di APK. |
| 🚫 Field password | AI **otomatis mati** di kolom password / PIN. Tidak ada yang disimpan atau dikirim. |
| 🌐 Bahasa | Default Indonesia, ada versi Inggris (`values-en`). |

---

## Prasyarat

Untuk **memakai** aplikasi:

- HP Android **7.0 (API 24)** atau lebih baru.
- Koneksi internet untuk memakai AI.

Untuk **membangun** aplikasi:

- Tidak butuh Android Studio. Cukup **GitHub** (untuk Actions) dan **JDK 17** di komputer lokal (hanya kalau mau build sendiri).

---

## Cara install dari APK (paling mudah)

1. Ambil file `SecretAIKeyboard-debug.apk` dari **artifacts** di halaman Actions GitHub repo kamu (lihat bagian *Build otomatis di GitHub* di bawah).
2. Pindahkan APK ke HP (via WhatsApp, email, kabel USB, atau Google Drive).
3. Di HP, buka file APK-nya. Android akan minta izin **"Instal dari sumber tidak dikenal"** → aktifkan untuk aplikasi pengirim (mis. File Manager atau browser).
4. Ikuti proses instalasi sampai selesai.
5. Buka aplikasi **Secret AI Keyboard**.

---

## Cara mengaktifkan keyboard

1. Buka aplikasi **Secret AI Keyboard**.
2. Ketuk tombol **"Aktifkan Keyboard"** (atau buka *Pengaturan → Sistem → Bahasa & input → Keyboard di layar → Kelola keyboard di layar*).
3. Aktifkan **Secret AI Keyboard**.
4. Saat mengetik, ketuk ikon keyboard di bilah bawah / pilih keyboard, lalu pilih **Secret AI Keyboard**.
5. (Opsional) Di layar pilih keyboard, buka **"Konfigurasi"** pada Secret AI Keyboard untuk masuk ke pengaturan aplikasi.

---

## Cara mengatur API key Enrai

Panel AI **tidak akan berfungsi** sampai kamu mengisi API key. Ini disengaja — tanpa API key, aplikasi tetap jalan (keyboard tetap bisa dipakai mengetik), hanya AI-nya yang nonaktif.

### Cara A — lewat aplikasi (untuk pengguna akhir, disarankan)

1. Buka aplikasi → **Pengaturan** → **Pengaturan API Enrai**.
2. Tempel API key kamu di kolom **API Key**. (Klik ikon mata untuk menampilkan/menyembunyikan.)
3. Ketuk **Simpan**. Key disimpan terenkripsi di HP kamu (Android Keystore).
4. Ketuk **Tes Koneksi** untuk memastikan key valid. Kalau valid, daftar model Enrai akan muncul.
5. Pilih model yang ingin dipakai.

> **Catatan keamanan:** API key hanya tersimpan di HP kamu dan hanya dikirim ke `enrai.web.id` saat bertanya. Ia **tidak pernah** masuk ke kode sumber, file build, README, atau APK.

### Cara B — lewat file `.env` (untuk development lokal)

Untuk kemudahan saat mengembangkan di komputermu, kamu bisa menaruh key di file `.env` di root repo:

1. Salin template: `Copy-Item .env.example .env` (PowerShell) atau `cp .env.example .env`.
2. Buka `.env`, isi `ENRAI_API_KEY=` dengan key kamu.
3. Build. Gradle membaca `.env` dan menyuntikkannya sebagai konstanta `BuildConfig` — lalu dipakai sebagai key *default* bila pengguna belum memasukkan key di aplikasi.

> `.env` **sudah ada di `.gitignore`** dan **tidak akan di-upload** ke GitHub. Hanya `.env.example` (kosong) yang di-commit. Kalau `.env` tidak ada, build tetap sukses dan aplikasi berjalan normal dengan meminta key dari pengguna.
>
> Jangan pernah menaruh API key sungguhan di file apa pun yang di-commit ke repository.

---

## Cara memakai ketukan spasi ganda

1. Aktifkan keyboard Secret AI Keyboard.
2. Buka aplikasi apa pun yang punya kolom teks (mis. WhatsApp, Notes).
3. **Ketuk tombol spasi dua kali dengan cepat** (satu jari).
4. Panel AI muncul di atas keyboard.
5. Ketik pertanyaan, kirim. Jawaban Enrai muncul di panel.
6. **Ketuk spasi dua kali lagi** untuk menutup panel.

Aturan:

- Ketukan spasi **pertama** tetap mengetik spasi seperti biasa (tidak ada jeda).
- Hanya ketukan spasi **kedua dalam jendela waktu** yang membuka panel, dan spasi pertama otomatis dibatalkan agar tidak ada spasi nyasar di kolom teks.
- Ketik huruf lain di antara dua ketukan akan membatalkan, jadi menulis "a b" tidak salah membuka panel.
- Jendela antar-ketukan bisa diatur di **Pengaturan → Keyboard → Jarak antar-ketukan spasi** (120–500 ms, default 350 ms).
- Di **kolom password / PIN**, panel AI **tidak bisa dibuka**.

---

## Cara memakai asisten melayang (floating)

1. Buka **Pengaturan** → **Asisten Melayang**.
2. Beri izin **"Tampil di atas aplikasi lain"** (overlay) saat diminta. Aplikasi akan menjelaskan kenapa izin ini dibutuhkan.
3. Aktifkan **"Aktifkan Asisten Melayang"**. Muncul notifikasi *foreground* (ini normal untuk aplikasi overlay).
4. Bubble AI muncul di layar. **Geser** untuk memindah, **ketuk** untuk membuka panel chat.
5. Di pengaturan ini kamu bisa mengubah ukuran bubble, transparansi, posisi awal (kiri/kanan), **tempel ke tepi layar** (snap), dan getaran saat menggeser.

> **Catatan:** Bubble ini mengikuti aturan Android standar. Ia **tidak** menyembunyikan diri dari deteksi overlay aplikasi ujian dan tidak pernah mencoba menghindar.

### Fitur asisten melayang

- **Bubble pintar** — lingkaran gradien dengan cincin aksen dan badge status kecil: idle, sedang berpikir, atau error. Bubble bisa digeser ke mana saja, dan saat dilepas dekat tepi layar otomatis **menempel rapi** ke kiri/kanan (bisa dimatikan).
- **Panel chat** — antarmuka gelap dengan badge `live` / `delayed` / `error`, indikator "sedang mengetik", tombol lompat ke pesan terakhir, dan riwayat multi-giliran.
- **Aksi cepat** — tombol **Ringkas**, **Terjemahkan**, dan **Perbaiki tata bahasa**. Aksi ini bekerja pada teks yang kamu ketik di panel, atau (bila kolom kosong) pada teks yang kamu salin ke clipboard. Akses clipboard hanya terjadi saat kamu mengetuk tombolnya — tidak pernah di latar belakang.
- **Hentikan permintaan** — saat AI sedang berpikir, tombol kirim berubah jadi tombol **Stop** untuk membatalkan.
- **Ekspor & salin** — tombol ekspor mengirim seluruh percakapan ke clipboard dalam format teks rapi. Setiap gelembung pesan juga bisa di-*long-press* untuk menyalin teksnya.
- **Tetap tampil di semua aplikasi** — overlay muncul di atas aplikasi lain selama izinnya diberikan; tata letaknya sadar *notch* dan aman saat rotasi layar.
- **Pulihkan setelah reboot (opsional)** — aktifkan *Mulai otomatis saat boot* di pengaturan; bubble muncul kembali tanpa dibuka manual.
- **Hapus cepat** — mengusap notifikasi floating akan menghentikan asisten melayang (fitur dimatikan).

---

## Uji Kompatibilitas (transparan)

Menu **Pengaturan → Uji Kompatibilitas** melaporkan apa yang Android laporkan:

- Apakah keyboard terdaftar sebagai input method aktif.
- Apakah izin overlay aktif.
- Catatan manual untuk aplikasi target (CEB / CBT Exam Browser).

Modul ini **tidak** mencoba membobol proteksi aplikasi ujian. Ia hanya mencatat hasil dan bisa diekspor sebagai laporan teks.

---

## Build otomatis di GitHub (tanpa Android Studio)

Repo ini sudah punya workflow GitHub Actions (`.github/workflows/android-build.yml`).

### 1. Buat repo GitHub dan push

```bash
# Di folder proyek ini (folder "key board")
git init
git add .
git commit -m "Secret AI Keyboard"
git branch -M main
git remote add origin https://github.com/NAMA_KAMU/secret-ai-keyboard.git
git push -u origin main
```

> `local.properties` dan semua file rahasia sudah di-`gitignore`, jadi **aman** untuk di-push.

### 2. Biarkan Actions berjalan

Setelah push, buka repo di GitHub → tab **Actions**. Workflow **"Android Build"** akan otomatis berjalan. Ia menjalankan:

1. Validasi Gradle wrapper.
2. **Unit test** (`testDebugUnitTest`).
3. **Lint** (`lintDebug`).
4. **Build APK debug** (`assembleDebug`).

Kalau hijau, buka **artifacts** di bawah nama workflow → unduh **`SecretAIKeyboard-debug`** → dapatkan APK-nya.

### 3. (Opsional) Build APK release dengan tanda tangan

Kalau kamu punya keystore sendiri, tambahkan **secrets** di repo (Settings → Secrets and variables → Actions):

| Secret | Isi |
| --- | --- |
| `KEYSTORE_BASE64` | Isi file `.jks` / `.keystore` dalam bentuk base64. |
| `KEYSTORE_PASSWORD` | Password keystore. |
| `KEY_ALIAS` | Alias kunci. |
| `KEY_PASSWORD` | Password kunci. |

Kalau secrets ini ada, workflow juga membuat **`SecretAIKeyboard-release`**. Tanpa secrets, hanya APK debug yang dibuat.

---

## Build sendiri di komputer (opsional)

Butuh **JDK 17** dan **Android SDK**. Tanpa Android Studio:

```powershell
# Set environment (sesuaikan path)
$env:JAVA_HOME = "C:\path\to\jdk-17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME

# Buat local.properties menunjuk ke SDK (TIDAK di-commit)
"`nsdk.dir=$($env:ANDROID_HOME -replace '\\','/')" | Out-File local.properties -Encoding utf8

# Build
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

APK hasil build ada di `app/build/outputs/apk/debug/`.

---

## Struktur proyek

```
app/src/main/java/com/secretai/keyboard/
  ai/          → Panel AI, controller, repository (Enrai), aksi cepat
  compatibility/ → Uji kompatibilitas transparan (CEB)
  floating/    → Bubble melayang + panel + foreground service + boot receiver
  keyboard/    → InputMethodService, layout, double-space trigger
  network/     → Klien Enrai (OkHttp + kotlinx-serialization)
  security/    → Android Keystore (AES/GCM) untuk API key
  settings/    → Layar pengaturan
  store/       → DataStore untuk pengaturan non-rahasia
.github/workflows/ → Build otomatis di GitHub Actions
```

---

## Privasi

Ringkasan: aplikasi ini **tidak mengumpulkan data pribadi**, tidak ada analitik, tidak ada iklan, tidak ada pelacakan. Detail lengkap di **[PRIVACY.md](PRIVACY.md)**.

---

## Lisensi

[MIT](LICENSE) © 2026. Kamu bebas menggunakan, memodifikasi, dan mendistribusikan dengan atribusi.
