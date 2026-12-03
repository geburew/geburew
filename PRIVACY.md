# Kebijakan Privasi — Secret AI Keyboard

_Terakhir diperbarui: Desember 2026_

Aplikasi **Secret AI Keyboard** ("aplikasi") dirancang agar **tidak mengumpulkan data pribadi**. Halaman ini menjelaskan data apa yang ada, di mana disimpan, dan apa yang dikirim ke jaringan.

---

## Ringkasan singkat

- ✅ **Tidak ada** akun, analitik, iklan, pelacak, atau SDK pihak ketiga selain Enrai.
- ✅ **Tidak ada** data ketikan yang dikumpulkan oleh kami. Ketikan hanya dikirim ke aplikasi target lewat framework input Android.
- ✅ API key Enrai disimpan **terenkripsi di perangkat** dan hanya dikirim ke Enrai.
- ✅ Kolom password / PIN: AI **nonaktif total** — tidak ada yang disimpan atau dikirim.
- ✅ Data bisa dihapus seluruhnya oleh kamu kapan saja.

---

## Data yang disimpan di perangkat

Semua data berikut disimpan **lokal di perangkat** dan tidak pernah dikirim ke server kami (kami tidak punya server).

| Data | Tujuan | Penyimpanan |
| --- | --- | --- |
| API key Enrai | Otentikasi ke Enrai | Android Keystore (AES/GCM), terenkripsi |
| Model AI terpilih | Menentukan model saat bertanya | DataStore |
| Preferensi keyboard (suara, getar, tinggi, gesture) | Menyesuaikan keyboard | DataStore |
| Preferensi floating (ukuran, opacity, posisi) | Menyesuaikan bubble | DataStore |
| Riwayat uji kompatibilitas | Transparansi / laporan | DataStore (JSON) |

### Riwayat chat

- Riwayat percakapan AI di panel **tidak disimpan permanen** — hanya ada di memori selama panel terbuka / selama service berjalan.
- Tombol **"Hapus"** di panel mengosongkan riwayat tersebut.
- Tidak ada riwayat chat yang ditulis ke disk oleh aplikasi ini.

---

## Data yang dikirim ke jaringan

Satu-satunya layanan eksternal adalah **Enrai API** (`https://enrai.web.id/v1`).

Saat kamu mengirim pertanyaan, aplikasi mengirim ke Enrai:

1. **API key** (di header `Authorization: Bearer ...`) — untuk otentikasi.
2. **Teks pertanyaan** kamu beserta balasan sebelumnya dalam percakapan itu (sebagai konteks).

Tidak ada yang lain yang dikirim. Kami tidak menerima salinan data tersebut.

---

## Yang TIDAK pernah dilakukan aplikasi

- ❌ Tidak mengirim ketikan keyboard ke mana pun selain aplikasi target (perilaku normal `InputMethodService`).
- ❌ Tidak membaca isi layar (tanpa aksesibilitas / screen reading).
- ❌ Tidak merekam suara, lokasi, kontak, SMS, atau media.
- ❌ Tidak mengaktifkan AI atau menyimpan apa pun saat fokus di **kolom password / PIN**.
- ❌ Tidak menyembunyikan diri dari deteksi aplikasi lain, termasuk aplikasi ujian (CEB / CBT Exam Browser).
- ❌ Tidak melewati proteksi aplikasi ujian.

---

## Keamanan API key

- API key dienkripsi menggunakan **Android Keystore** (kunci AES/GCM yang tidak bisa diekspor dari perangkat).
- API key **tidak** disimpan di: kode sumber, file build, README, repository GitHub, atau APK.
- Untuk menghapus: **Pengaturan → Pengaturan API Enrai → Hapus**.

---

## Izin yang diminta

| Izin | Alasan |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` (tampil di atas aplikasi lain) | Menampilkan bubble asisten melayang. Diminta hanya jika kamu mengaktifkan fitur ini, dan dijelaskan di layar izin. |
| `FOREGROUND_SERVICE` | Menjaga asisten melayang tetap jalan (ada notifikasi permanen yang bisa kamu tutup dengan menghentikan fitur). |

Tidak ada izin kamera, mikrofon, lokasi, kontak, atau penyimpanan.

---

## Hak kamu

Kamu dapat menghapus **semua** data aplikasi kapan saja:

- **Pengaturan Android → Aplikasi → Secret AI Keyboard → Hapus Data** — menghapus API key dan semua preferensi.

Setelah itu aplikasi kembali ke kondisi awal (baru diinstal).

---

## Perubahan kebijakan

Jika kebijakan ini berubah, versi terbaru akan tersedia di repo ini. Perubahan besar akan disertai pembaruan nomor versi dan tanggal di bagian atas dokumen.

---

## Kontak

Untuk pertanyaan tentang privasi, buka *issue* di repository GitHub proyek ini.
