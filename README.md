# OrbitLab (Divisi Networking UKM ORBIT)

Android native - Kotlin, XML/ViewBinding, Material 3, Firebase Auth + Cloud Firestore. minSdk 29.

## Setup
1. Buat project Firebase, aktifkan **Authentication > Email/Password** dan **Cloud Firestore**.
2. Tambahkan app Android dengan package `com.orbit.orbitlab`, unduh `google-services.json`, taruh di `app/`.
3. Deploy aturan & indeks: `firebase deploy --only firestore:rules,firestore:indexes`
   (atau salin manual `firestore.rules` & `firestore.indexes.json` ke Console).
4. **Admin pertama** (dibuat manual): buat user di Authentication, lalu di Firestore buat dokumen
   `users/{uid}` dengan field: name, email, role="admin", status="approved", attendanceCount=0, createdAt.
5. Buka folder ini di Android Studio, Sync, Run. Login pertama oleh Pengurus/Admin otomatis men-seed 8 materi.

## Catatan
- Upload dokumentasi/lampiran memakai abstraksi `MediaUploader` (default: placeholder yang menyimpan URI).
  Ganti ke Firebase Storage/Cloudinary di `data/MediaUploader.kt`.
- Bottom Navigation maksimal 5 item: Anggota = Beranda, E-Learning, Absensi, Chat, Profil.
  Pengurus/Admin = Beranda, E-Learning, Absensi, Chat, Kelola; Profil lewat ikon di toolbar.
