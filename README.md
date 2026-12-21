# Triple Hook AI — Android + Gemini

Aplikasi Android untuk semua kategori produk. Pilih gambar, masukkan deskripsi, lalu backend mengirim gambar dan teks ke Gemini untuk menghasilkan tiga prompt: Nyinyir, Masalah, Solusi.

## Isi proyek
- `app/`: aplikasi Android Kotlin.
- `backend/`: Node.js + Express + Google Gen AI SDK.
- Gemini API key disimpan di backend, bukan di APK.

## 1. Siapkan Gemini API key
Buat API key di https://aistudio.google.com/api-keys. Jangan kirim atau menaruh key di source Android.

## 2. Jalankan backend
Perlu Node.js 20+.
```bash
cd backend
npm install
```
Linux/macOS:
```bash
export GEMINI_API_KEY="API_KEY_ANDA"
npm start
```
Windows PowerShell:
```powershell
$env:GEMINI_API_KEY="API_KEY_ANDA"
npm start
```
Backend berjalan pada port 3000. Untuk HP mengakses backend, deploy ke hosting HTTPS atau gunakan jaringan lokal saat pengembangan. Jangan gunakan HTTP biasa untuk APK release.

Model default `gemini-2.5-flash` dapat diganti dengan environment variable `GEMINI_MODEL` sesuai model yang tersedia pada akun/API Google AI Studio Anda.

## 3. Hubungkan aplikasi Android
Buka `app/src/main/java/com/triplehook/ai/MainActivity.kt`. Ganti:
```kotlin
private val backendUrl = "https://YOUR_BACKEND_URL/generate"
```
dengan alamat HTTPS backend yang sudah aktif, misalnya:
```kotlin
private val backendUrl = "https://domain-anda.example/generate"
```
Jangan menaruh GEMINI_API_KEY di file Kotlin.

## 4. Build APK
1. Buka folder proyek `TripleHookAI` melalui Android Studio.
2. Tunggu Gradle Sync.
3. Pastikan URL backend sudah diubah.
4. Pilih **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. APK debug berada di `app/build/outputs/apk/debug/app-debug.apk`.
6. Untuk distribusi, gunakan **Build > Generate Signed Bundle / APK** dan buat keystore sendiri.

## Catatan keamanan dan biaya
- Gemini API ditagihkan/diatur sesuai kuota dan ketentuan akun Google AI Studio.
- Foto produk dikirim ke backend dan diteruskan ke Gemini untuk dianalisis.
- Tambahkan autentikasi, rate limiting, batas ukuran upload, kebijakan privasi, dan monitoring sebelum aplikasi dibagikan ke publik.
- APK ini menghasilkan TEKS prompt. Ia belum menghasilkan file gambar secara langsung.
