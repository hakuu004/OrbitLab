# OrbitLab
 
**Aplikasi Media Pembelajaran Jaringan Komputer Berbasis Android**
Divisi Networking • UKM ORBIT
 
![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Backend](https://img.shields.io/badge/backend-Firebase-FFCA28?logo=firebase&logoColor=black)
![Min SDK](https://img.shields.io/badge/minSdk-29-0891B2)
![Status](https://img.shields.io/badge/status-dalam%20pengembangan-CA8A04)
 
OrbitLab adalah aplikasi Android native untuk mendukung kegiatan belajar dan praktikum Divisi Networking UKM ORBIT. Aplikasi ini memuat materi Networking, langkah praktikum bertahap dengan checklist, absensi mentoring, dan live chat diskusi, dengan akses yang dibedakan berdasarkan peran pengguna.
 
## Unduh Aplikasi
 
**[⬇️ Download APK OrbitLab (Google Drive)](https://drive.google.com/file/d/1JSKZBTYQCt_o9D5J4xd2euggCJ0oqFAY/view?usp=drive_link)**
 
Cara memasang:
1. Unduh file APK dari tautan di atas.
2. Buka file tersebut di perangkat Android (minimal Android 10 / API 29).
3. Jika diminta, izinkan **Pasang dari sumber tidak dikenal** untuk aplikasi yang Anda pakai membuka file.
4. Buka OrbitLab, lalu daftar akun baru. Akun akan aktif setelah divalidasi Admin.
 
## Fitur
 
### Autentikasi dan Peran
- Login dan registrasi dengan email dan kata sandi (Firebase Authentication).
- Akun baru berstatus `pending` sampai disetujui Admin. Akun `pending` atau `rejected` tidak bisa masuk ke dashboard.
- Tiga peran: **Anggota**, **Pengurus**, dan **Admin**.
 
| Peran | Hak akses |
|---|---|
| **Anggota** | Beranda, E-Learning (Materi dan Praktikum), melihat absensi dan peringkat anggota teraktif, Live Chat, Profil |
| **Pengurus** | Semua akses Anggota, ditambah menu **Kelola** (tambah/edit modul dan langkah praktikum) serta **input absensi** dan dokumentasi mentoring |
| **Admin** | Semua akses Anggota, menu **Kelola**, dan **Validasi Pendaftar Baru** (Setujui atau Tolak) di tab Profil |
 
### E-Learning
- Katalog 8 materi Networking tahun berjalan:
  1. Perakitan PC
  2. Instalasi OS
  3. Pengenalan Kabel Jaringan
  4. Pengenalan Perangkat Jaringan
  5. Perakitan Kabel LAN
  6. Sharing File
  7. Setting Alat Jaringan (Router)
  8. Simulasi Jaringan (Cisco Packet Tracer)
- Modul yang sudah lengkap: **Praktik Perakitan Kabel LAN Straight (T568B)**, berisi urutan pin 1–8, langkah kerja bertahap, catatan, dan **checklist praktikum yang tersimpan per pengguna**.
- Modul lain berstatus *Penyusunan* dan terus dilengkapi.
 
### Absensi dan Dokumentasi Mentoring
- Pengurus mengisi judul sesi, tanggal, kehadiran anggota, dan foto dokumentasi.
- Anggota dan Admin dapat melihat riwayat sesi.
- **Peringkat Anggota Teraktif** dihitung otomatis dari rekap kehadiran.
 
### Live Chat Lab
- Diskusi real-time memakai Firestore snapshot listener, dengan badge peran pengirim.
 
### Kelola (Pengurus dan Admin)
- Tambah dan edit modul materi.
- Susun langkah praktikum secara dinamis: tambah, hapus, ubah urutan, catatan, dan lampiran gambar.
 
## Teknologi
 
| Komponen | Teknologi |
|---|---|
| Bahasa | Kotlin |
| UI | XML, ViewBinding, Material 3 |
| Autentikasi | Firebase Authentication |
| Database | Cloud Firestore |
| Asinkron | Kotlin Coroutines |
| Gambar | Glide |
| Min SDK | 29 (Android 10) |
 
## Struktur Proyek
 
```
OrbitLab/
├── app/src/main/
│   ├── kotlin/com/orbit/orbitlab/
│   │   ├── data/        # Repository Firestore, seed data, MediaUploader
│   │   ├── model/       # Model data
│   │   ├── ui/          # auth, main, home, elearning, attendance, chat, profile, manage, adapter
│   │   └── util/        # Session dan helper
│   └── res/             # layout, menu, drawable, values
├── firestore.rules
├── firestore.indexes.json
└── firebase.json
```
 
## Skema Cloud Firestore
 
| Koleksi | Isi utama |
|---|---|
| `users/{uid}` | `name`, `email`, `role`, `status`, `attendanceCount`, `createdAt` |
| `modules/{moduleId}` | `title`, `category`, `order`, `summary`, `isInitialSeed`, `steps[]` |
| `user_progress/{uid}/checklists/{moduleId}` | `completedStepIds[]`, `updatedAt` |
| `attendance_sessions/{sessionId}` | `title`, `date`, `notes`, `documentationUrl`, `presentUids[]`, `createdBy`, `createdAt` |
| `chats/{messageId}` | `senderUid`, `senderName`, `senderRole`, `message`, `createdAt` |
 
## Menjalankan dari Source Code
 
### 1. Siapkan Firebase
1. Buat proyek di [Firebase Console](https://console.firebase.google.com).
2. Aktifkan **Authentication** dan pilih metode **Email/Password**.
3. Buat database **Cloud Firestore**.
4. Tambahkan aplikasi Android dengan package name `com.orbit.orbitlab`, lalu unduh `google-services.json` dan letakkan di folder `app/`.
 
> `google-services.json` sudah ada di `.gitignore` dan tidak boleh di-commit.
 
### 2. Pasang aturan dan indeks Firestore
```bash
firebase deploy --only firestore:rules,firestore:indexes
```
Atau salin isi `firestore.rules` ke tab **Rules** di Console, dan buat indeks komposit `attendance_sessions` (`date` ↓, `createdAt` ↓) di tab **Indexes**.
 
### 3. Buat Admin pertama
Admin tidak bisa mendaftar dari aplikasi, jadi dibuat manual:
1. Di **Authentication > Users**, klik **Add user**, lalu salin **User UID**.
2. Di **Firestore**, buat koleksi `users` dengan Document ID berisi UID tadi, dan field:
 
| Field | Tipe | Nilai |
|---|---|---|
| `name` | string | nama Anda |
| `email` | string | email akun |
| `role` | string | `admin` |
| `status` | string | `approved` |
| `attendanceCount` | int64 | `0` |
| `createdAt` | timestamp | waktu sekarang |
 
### 4. Build dan jalankan
1. Buka folder proyek di **Android Studio**.
2. Tunggu **Gradle Sync** selesai.
3. Jalankan di emulator atau perangkat Android (API 29+).
4. Login dengan akun Admin. Saat login pertama oleh Pengurus atau Admin, 8 materi dan modul T568B akan otomatis dimasukkan ke Firestore.
 
## Catatan Pengembangan
 
OrbitLab masih dalam tahap pengembangan aktif dan masih memiliki kekurangan, antara lain:
- Konten 7 materi lain belum selesai disusun.
- Lampiran gambar pada langkah praktikum belum lengkap.
- Penyimpanan berkas foto (dokumentasi dan lampiran) masih memakai placeholder `MediaUploader`. Untuk produksi perlu diganti dengan layanan penyimpanan seperti Firebase Storage.
- Pengujian di berbagai ukuran layar dan perangkat Android belum menyeluruh.
 
## Rencana Pengembangan
 
- [ ] Melengkapi 7 materi Networking lainnya
- [ ] Integrasi penyimpanan berkas (foto dokumentasi dan lampiran)
- [ ] Dukungan offline cache
- [ ] Pengujian lintas perangkat
 
## Kontribusi
 
Proyek ini dikembangkan untuk kebutuhan internal Divisi Networking UKM ORBIT. Saran dan laporan bug dipersilakan melalui **Issues**.
 
## Lisensi
 
Tentukan lisensi sebelum publikasi (misalnya MIT), lalu tambahkan file `LICENSE`.
 
---
 
Dikembangkan oleh Divisi Networking • UKM ORBIT
 
