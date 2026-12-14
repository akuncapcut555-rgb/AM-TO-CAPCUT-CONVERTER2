# AM TO CAPCUT CONVERTER — v0.7.0 (Android prototype)

Aplikasi Android prototipe untuk mengimpor proyek Alight Motion (`.zip` atau `.xml`), menganalisis struktur proyek, dan mengekspor paket data perantara.

## Fitur yang ada di source ini
- Import ZIP/XML melalui Android Storage Access Framework.
- Ekstraksi ZIP dengan pemeriksaan path traversal.
- Parsing XML dengan pembatasan external entity/DTD.
- Analisis kanvas, FPS, durasi, layer, keyframe, bookmark, efek, dan referensi media.
- Ekspor laporan analisis JSON.
- Ekspor timeline dan keyframe per layer ke JSON.
- Ekspor draft pemetaan konversi ke JSON.
- Ekspor paket ZIP berisi laporan, timeline, draft konversi, XML sumber, dan aset yang berhasil diekstrak.
- Workflow GitHub Actions untuk menjalankan Android lint dan membangun APK debug.

## Batasan yang wajib diketahui
**Versi ini belum menghasilkan proyek native CapCut.** File JSON/ZIP yang diekspor adalah format perantara internal, bukan proyek yang dapat langsung dibuka/diedit di CapCut. Pemetaan gerakan, kurva keyframe, dan efek belum dibuktikan setara dengan CapCut. Media yang hanya dirujuk melalui URI lokal Android lama mungkin perlu ditautkan ulang.

## Build APK dengan Android Studio
Persyaratan: Android Studio stabil, JDK 17, Android SDK Platform 35, dan internet untuk mengunduh Gradle/plugin.

1. Ekstrak ZIP source.
2. Android Studio → **Open** → pilih folder `AM_TO_CAPCUT_CONVERTER_v0.7.0` (folder yang berisi `settings.gradle.kts`).
3. Tunggu Gradle Sync. Jika diminta, pasang Android SDK Platform 35.
4. Pilih **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. APK debug berada di `app/build/outputs/apk/debug/app-debug.apk`.

## Build otomatis melalui GitHub Actions (bisa dilakukan dari browser HP)
1. Buat repository baru di GitHub.
2. Unggah seluruh isi folder proyek ini ke repository (bukan ZIP sebagai satu file).
3. Buka tab **Actions** dan aktifkan Actions bila diminta.
4. Pilih workflow **Build and Check Android APK**, lalu tekan **Run workflow**. Workflow juga berjalan saat push ke `main`/`master`.
5. Tunggu sampai job selesai. Status hijau berarti lint/build selesai tanpa error yang menghentikan workflow.
6. Buka hasil workflow dan unduh artifact `AM-TO-CAPCUT-CONVERTER-v0.7.0-debug-apk`.
7. Ekstrak artifact untuk memperoleh `app-debug.apk`, lalu pindahkan ke HP Android dan instal.

Jika build gagal, buka log langkah yang merah dan kirimkan teks errornya agar bisa diperbaiki. APK debug hanya untuk pengujian, bukan rilis Play Store dan belum ditandatangani sebagai release.

## Pengujian setelah APK terpasang
- Impor XML saja.
- Impor ZIP yang berisi XML serta semua aset.
- Ekspor laporan JSON, timeline JSON, draft konversi JSON, dan ZIP paket.
- Pastikan aset yang diekstrak terikut di ZIP hasil.
- Uji proyek yang berisi efek/keyframe tidak dikenal.
- Buka hasil di CapCut hanya sebagai pengujian kompatibilitas; jangan menganggap paket perantara ini sebagai proyek CapCut.

Status: source diperbarui ke 0.7.0. APK belum dibangun atau diuji pada perangkat nyata dari lingkungan ini.
