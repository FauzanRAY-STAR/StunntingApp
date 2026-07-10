# Aplikasi Skrining Stunting – Berbasis Computer Vision

**Tugas Akhir – Fauzan Rofif Ardiyanto (2211104036)**  
Program Studi S1 Rekayasa Perangkat Lunak  
Universitas Telkom Direktorat Purwokerto – 2025

---

## Deskripsi Singkat

Aplikasi Android untuk estimasi tinggi badan anak usia 24–59 bulan  
secara **markerless** menggunakan kamera smartphone, lalu menghitung  
**z-score TB/U** berdasarkan standar WHO untuk skrining risiko stunting.

**Tech Stack:**
- Kotlin + Android Studio Hedgehog (2023.1.1+)
- MediaPipe Pose Landmarker (pose detection)
- OpenCV Android (kalibrasi & konversi piksel → cm)
- CameraX (live camera feed)
- Room Database (riwayat pengukuran)
- Hilt (dependency injection)
- Navigation Component + Safe Args

---

## Struktur Project

```
StuntingApp/
├── app/
│   ├── src/main/
│   │   ├── java/com/stunting/app/
│   │   │   ├── StuntingApp.kt                   ← Application class (Hilt)
│   │   │   ├── di/
│   │   │   │   └── AppModule.kt                 ← Hilt DI module
│   │   │   ├── domain/
│   │   │   │   ├── model/
│   │   │   │   │   ├── Child.kt                 ← Data class anak
│   │   │   │   │   ├── MeasurementResult.kt     ← Hasil pengukuran + status
│   │   │   │   │   └── WHOStandardCalculator.kt ← Tabel & kalkulator z-score WHO
│   │   │   │   └── usecase/
│   │   │   │       └── HeightEstimator.kt       ← Konversi landmark → cm
│   │   │   ├── data/
│   │   │   │   ├── local/
│   │   │   │   │   ├── StuntingDatabase.kt      ← Room database
│   │   │   │   │   ├── dao/
│   │   │   │   │   │   └── MeasurementDao.kt
│   │   │   │   │   └── entity/
│   │   │   │   │       └── MeasurementEntity.kt
│   │   │   │   └── repository/
│   │   │   │       └── MeasurementRepository.kt
│   │   │   ├── ui/
│   │   │   │   ├── MainActivity.kt              ← Single Activity host
│   │   │   │   ├── input/
│   │   │   │   │   ├── InputChildFragment.kt    ← Form data anak + kalibrasi
│   │   │   │   │   └── InputChildViewModel.kt   ← Shared ViewModel
│   │   │   │   ├── camera/
│   │   │   │   │   ├── CameraFragment.kt        ← Live camera + pose overlay
│   │   │   │   │   ├── CameraViewModel.kt       ← Logika estimasi real-time
│   │   │   │   │   └── CameraFragmentDirections.kt
│   │   │   │   └── result/
│   │   │   │       ├── ResultFragment.kt        ← Tampilan hasil + rekomendasi
│   │   │   │       └── ResultFragmentArgs.kt
│   │   │   └── util/
│   │   │       ├── PoseLandmarkIndex.kt         ← Konstanta indeks landmark
│   │   │       ├── PoseDetectorHelper.kt        ← Wrapper MediaPipe
│   │   │       └── PoseOverlayView.kt           ← Custom View skeleton draw
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   ├── activity_main.xml
│   │   │   │   ├── fragment_input_child.xml
│   │   │   │   ├── fragment_camera.xml
│   │   │   │   └── fragment_result.xml
│   │   │   ├── navigation/
│   │   │   │   └── nav_graph.xml
│   │   │   ├── menu/
│   │   │   │   └── bottom_nav_menu.xml
│   │   │   ├── anim/
│   │   │   │   ├── slide_in_right.xml
│   │   │   │   ├── slide_out_left.xml
│   │   │   │   ├── slide_in_left.xml
│   │   │   │   └── slide_out_right.xml
│   │   │   └── values/
│   │   │       ├── colors.xml
│   │   │       ├── strings.xml
│   │   │       └── themes.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/
│   └── libs.versions.toml
└── build.gradle.kts
```

---

## Langkah Setup di Android Studio

### 1. Clone / Buat Project Baru

Buka Android Studio → **New Project** → **Empty Views Activity**
- Name: `StuntingApp`
- Package: `com.stunting.app`
- Language: Kotlin
- Min SDK: API 24

### 2. Ganti Semua File

Salin semua file dari repository ini ke struktur yang sesuai di atas.  
Pastikan package name di setiap file sesuai: `com.stunting.app`

### 3. Download Model MediaPipe

1. Download file model dari Google:  
   https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/latest/pose_landmarker_lite.task

2. Letakkan file tersebut di:  
   `app/src/main/assets/pose_landmarker_lite.task`

3. Buat folder `assets` jika belum ada:  
   Klik kanan `src/main` → New → Directory → ketik `assets`

### 4. Sync Gradle

Klik **Sync Now** setelah menyalin `build.gradle.kts` dan `libs.versions.toml`.

Jika ada error dependency, coba:
```
File → Invalidate Caches → Invalidate and Restart
```

### 5. Jalankan Aplikasi

Sambungkan HP Android (USB Debugging ON) atau gunakan Emulator dengan API 24+.  
Tekan **Run ▶** atau `Shift+F10`.

---

## Alur Penggunaan Aplikasi

```
1. Layar Input
   ├── Isi nama anak
   ├── Isi umur (24–59 bulan)
   ├── Pilih jenis kelamin
   ├── Ukur & isi tinggi kamera dari lantai (cm)
   └── Tekan "Mulai Pengukuran"

2. Layar Kamera
   ├── Arahkan kamera ke seluruh tubuh anak
   ├── Tunggu skeleton pose terdeteksi (garis hijau muncul)
   ├── Lihat estimasi tinggi real-time di layar
   └── Tekan "Ambil Hasil" saat pose stabil

3. Layar Hasil
   ├── Nama anak + umur
   ├── Tinggi estimasi (cm)
   ├── Z-score TB/U (berdasarkan standar WHO)
   ├── Status: Normal / Stunting / Stunting Berat / Tinggi
   ├── Interpretasi & rekomendasi
   └── Tombol bagikan atau ukur anak berikutnya
```

---

## Cara Kerja Teknis (Ringkasan)

### Deteksi Pose
MediaPipe Pose Landmarker mendeteksi 33 titik landmark tubuh dari frame kamera secara real-time.  
Titik kunci yang digunakan:
- **Kepala**: Nose (0), Left/Right Ear (7/8)
- **Tumit**: Left/Right Heel (29/30)

### Konversi Piksel → Sentimeter (Ground Plane)
```
scaleFactor  = cameraHeightCm / pixelsFromCenter(heel)
estimatedCm  = heightInPixels × scaleFactor
```
Asumsi: tumit anak menyentuh lantai, kamera menghadap lurus ke depan.

### Smoothing
Rata-rata 5 frame terakhir (rolling average) untuk mengurangi noise estimasi.

### Z-score WHO
```
z = (X − μ) / σ
```
Di mana μ dan σ diambil dari tabel WHO Child Growth Standards 2006  
sesuai umur (bulan) dan jenis kelamin.

### Klasifikasi Status
| Z-score       | Status           |
|---------------|------------------|
| < −3 SD       | Stunting Berat   |
| −3 s/d −2 SD  | Stunting         |
| −2 s/d +2 SD  | Normal           |
| > +2 SD       | Tinggi           |

---

## Tips Pengambilan Data Lapangan

| Faktor            | Rekomendasi                                      |
|-------------------|--------------------------------------------------|
| Jarak kamera      | 1,2 – 2,0 meter dari anak                       |
| Tinggi kamera     | 70 – 150 cm dari lantai                         |
| Pencahayaan       | Indoor terang, hindari backlight                 |
| Latar belakang    | Warna kontras / polos (hindari ramai/motif)      |
| Posisi anak       | Berdiri tegak, tangan rileks di sisi tubuh       |
| Pakaian           | Hindari pakaian terlalu longgar/tebal            |

---

## Pengembangan Selanjutnya (Future Work)

- [ ] Validasi multi-konfigurasi jarak & tinggi kamera
- [ ] Export hasil ke PDF / CSV untuk laporan Puskesmas
- [ ] Riwayat pengukuran per anak (multi-session)
- [ ] Kalibrasi otomatis menggunakan referensi obyek diketahui
- [ ] Dukungan posisi tidur (untuk bayi < 24 bulan)
- [ ] Integrasi dengan sistem informasi Puskesmas (SIMPUS)

---

## Referensi Utama

- WHO Child Growth Standards (2006) – https://www.who.int/tools/child-growth-standards
- MediaPipe Pose Landmarker – https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker
- SSGI 2022 – Kementerian Kesehatan RI
