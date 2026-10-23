
# SIKOPDES Backend

Backend SIKOPDES merupakan layanan REST API yang dibangun menggunakan Spring Boot untuk mendukung pengelolaan operasional koperasi desa. Aplikasi ini menyediakan layanan pengelolaan gerai, produk, stok barang, transaksi penjualan, anggota, serta statistik operasional.

Backend berkomunikasi dengan database PostgreSQL untuk menyimpan dan mengelola data, serta menyediakan endpoint API yang dapat diakses oleh frontend.

## Daftar Isi

- [Teknologi yang Digunakan](#teknologi-yang-digunakan)
- [Fitur Utama](#fitur-utama)
- [Arsitektur Aplikasi](#arsitektur-aplikasi)
- [Struktur Proyek](#struktur-proyek)
- [Persyaratan Sistem](#persyaratan-sistem)
- [Instalasi dan Konfigurasi](#instalasi-dan-konfigurasi)
- [Menjalankan Aplikasi](#menjalankan-aplikasi)
- [Dokumentasi API](#dokumentasi-api)
- [Penanganan Error](#penanganan-error)
- [Pengujian](#pengujian)

## Teknologi yang Digunakan

| Teknologi | Kegunaan |
|---|---|
| Java 25 | Bahasa pemrograman |
| Spring Boot 4.1.1 | Framework backend |
| Spring Web MVC | Pengembangan REST API |
| Spring Data JPA | Pengelolaan data dan interaksi dengan database |
| PostgreSQL 16 | Database relasional |
| Gradle | Build dan dependency management |
| Jakarta Bean Validation | Validasi data request |
| Lombok | Mengurangi boilerplate code |
| Docker Compose | Menjalankan database PostgreSQL dalam container |

## Fitur Utama

### 1. Pengelolaan Anggota
Menyediakan endpoint untuk memperoleh informasi anggota yang terdaftar dalam sistem.

### 2. Pengelolaan Gerai
Menyediakan operasi untuk melihat daftar gerai, melihat detail gerai, membuat gerai baru, memperbarui informasi gerai, dan menghapus gerai.

### 3. Pengelolaan Produk
Menyediakan operasi untuk melihat daftar produk, melihat detail produk, membuat produk, memperbarui informasi produk, dan menghapus produk.

### 4. Pengelolaan Stok
Menyediakan informasi stok barang berdasarkan gerai serta pencatatan mutasi stok untuk mendukung pemantauan persediaan.

### 5. Transaksi Penjualan
Mendukung pengambilan data transaksi, pembuatan transaksi penjualan, pengambilan detail transaksi, pembatalan penjualan, dan pengambilan statistik penjualan.

### 6. Dashboard dan Statistik
Menyediakan ringkasan informasi operasional melalui dashboard, termasuk statistik penjualan dan informasi stok yang relevan.

## Arsitektur Aplikasi

Arsitektur backend menggunakan pendekatan berlapis (*layered architecture*) untuk memisahkan tanggung jawab setiap komponen aplikasi.

![Diagram Arsitektur Backend](<diagram arsitektur BE.png>)

Komponen utama dalam arsitektur aplikasi adalah:

1. **Controller**  
   Menerima HTTP request dari client, menentukan endpoint yang sesuai, dan mengembalikan HTTP response.

2. **DTO (Data Transfer Object)**  
   Mendefinisikan struktur data request dan response agar komunikasi API tidak bergantung langsung pada representasi entity database.

3. **Service**  
   Menangani business logic, validasi proses bisnis, dan koordinasi operasi yang diperlukan untuk memenuhi request.

4. **Repository**  
   Menangani akses dan operasi data pada database menggunakan Spring Data JPA.

5. **Model / Entity**  
   Merepresentasikan entitas dan relasi data yang disimpan dalam database.

6. **Database PostgreSQL**  
   Menyimpan data anggota, gerai, produk, persediaan, mutasi stok, dan transaksi penjualan.

7. **Exception Handler**  
   Menangani exception aplikasi secara terpusat dan menyusun respons error bagi client.

Secara umum, alur pemrosesan request adalah:

`Client → Controller → Service → Repository → PostgreSQL`

Hasil pemrosesan dikembalikan melalui jalur respons menuju client. DTO digunakan untuk mengatur format data request dan response, sedangkan exception handler menangani error yang terjadi selama pemrosesan.

## Struktur Proyek

Struktur direktori utama backend adalah sebagai berikut:

```text
src/
├── main/
│   ├── java/
│   │   └── apap/ti/_6/sikopdes2406425805be/
│   │       ├── controllers/
│   │       ├── dto/
│   │       ├── exceptions/
│   │       ├── models/
│   │       ├── repositories/
│   │       ├── services/
│   │       └── Sikopdes2406425805BeApplication.java
│   └── resources/
│       └── application.yaml
└── test/
    └── java/
build.gradle
settings.gradle
docker-compose.yml
gradlew
gradlew.bat
```

Penjelasan direktori:

- `controllers/`: endpoint dan penanganan HTTP request.
- `dto/`: struktur data untuk request dan response API.
- `exceptions/`: exception, format respons error, dan global exception handler.
- `models/`: entity yang merepresentasikan data aplikasi.
- `repositories/`: akses data dan operasi database.
- `services/`: business logic aplikasi.
- `application.yaml`: konfigurasi aplikasi Spring Boot dan koneksi database.
- `docker-compose.yml`: konfigurasi container PostgreSQL.
- `build.gradle`: konfigurasi dependency dan proses build Gradle.

## Persyaratan Sistem

Pastikan perangkat telah memiliki:

- Java Development Kit (JDK) 25.
- Docker Desktop dengan Docker Compose.
- Git.
- Terminal atau IDE yang mendukung proyek Java dan Gradle.

## Instalasi dan Konfigurasi

### 1. Clone Repository

```bash
git clone <URL_REPOSITORY>
cd sikopdes-2406425804-be
```

Ganti `<URL_REPOSITORY>` dengan URL repository backend yang digunakan.

### 2. Konfigurasi Environment

Buat file `.env` pada root proyek, sejajar dengan `build.gradle` dan `docker-compose.yml`.

Isi konfigurasi database sesuai lingkungan pengembangan:

```properties
DB_URL=jdbc:postgresql://localhost:5440/sikopdes
DB_USERNAME=sikopdes
DB_PASSWORD=<PASSWORD_DATABASE>
```

Sesuaikan kredensial dengan konfigurasi PostgreSQL yang digunakan. Jangan mengunggah file `.env` yang berisi kredensial asli ke repository publik.

### 3. Menjalankan Database

Jalankan perintah berikut dari root proyek:

```bash
docker compose up -d
```

Perintah tersebut menjalankan container PostgreSQL menggunakan konfigurasi `docker-compose.yml`.

Periksa status container:

```bash
docker compose ps
```

Pastikan database telah siap sebelum menjalankan aplikasi backend.

### 4. Menjalankan Aplikasi Backend

Pada Windows:

```powershell
.\gradlew.bat bootRun
```

Pada Linux atau macOS:

```bash
./gradlew bootRun
```

Secara default, aplikasi Spring Boot dapat diakses melalui:

`http://localhost:8080`

Endpoint API tersedia di bawah prefix `/api`.

## Dokumentasi API

Base URL:

```text
http://localhost:8080/api
```

API menggunakan HTTP method untuk merepresentasikan operasi terhadap resource. Request dan response menggunakan format JSON apabila sesuai dengan endpoint.

### 1. Anggota

| Method | Endpoint | Deskripsi |
|---|---|---|
| GET | `/anggota` | Mengambil daftar anggota |

### 2. Gerai

| Method | Endpoint | Deskripsi |
|---|---|---|
| GET | `/gerai` | Mengambil daftar gerai |
| GET | `/gerai/{id}` | Mengambil detail gerai berdasarkan ID |
| POST | `/gerai/create` | Membuat gerai baru |
| PUT | `/gerai/{id}/update` | Memperbarui data gerai |
| DELETE | `/gerai/{id}` | Menghapus gerai |

### 3. Produk

| Method | Endpoint | Deskripsi |
|---|---|---|
| GET | `/produk` | Mengambil daftar produk |
| GET | `/produk/{id}` | Mengambil detail produk berdasarkan ID |
| POST | `/produk/create` | Membuat produk baru |
| PUT | `/produk/{id}/update` | Memperbarui data produk |
| DELETE | `/produk/{id}` | Menghapus produk |

### 4. Stok dan Mutasi Stok

| Method | Endpoint | Deskripsi |
|---|---|---|
| GET | `/stok-gerai` | Mengambil informasi stok per gerai |
| GET | `/mutasi-stok` | Mengambil daftar mutasi stok |
| POST | `/mutasi-stok` | Membuat pencatatan mutasi stok |

### 5. Penjualan

| Method | Endpoint | Deskripsi |
|---|---|---|
| GET | `/penjualan` | Mengambil daftar transaksi penjualan |
| GET | `/penjualan/{id}` | Mengambil detail transaksi penjualan |
| POST | `/penjualan` | Membuat transaksi penjualan |
| PUT | `/penjualan/{id}/batal` | Membatalkan transaksi penjualan |
| GET | `/penjualan/statistik` | Mengambil statistik penjualan |

### 6. Dashboard

| Method | Endpoint | Deskripsi |
|---|---|---|
| GET | `/dashboard` | Mengambil data ringkasan dashboard |

**Catatan:** Tabel di atas merangkum route yang didefinisikan dalam controller. Detail parameter, request body, response JSON, dan aturan validasi mengikuti implementasi masing-masing endpoint.

## Penanganan Error

Aplikasi menyediakan mekanisme penanganan exception terpusat melalui `GlobalExceptionHandler`. Mekanisme ini membantu mengubah exception menjadi HTTP response yang dapat dipahami oleh client.

Beberapa jenis exception yang tersedia antara lain:

- `ResourceNotFoundException`: resource tidak ditemukan.
- `BadRequestException`: request tidak memenuhi ketentuan.
- `DuplicateResourceException`: resource duplikat.
- `InactiveResourceException`: resource tidak aktif.
- `InsufficientStockException`: stok tidak mencukupi.
- `InvalidTransactionStatusException`: status transaksi tidak sesuai untuk suatu operasi.

Respons error mengikuti implementasi `ErrorResponse` dan `GlobalExceptionHandler`.

## Pengujian

Jalankan pengujian menggunakan Gradle Wrapper.

Windows:

```powershell
.\gradlew.bat test
```

Linux atau macOS:

```bash
./gradlew test
```

Untuk memeriksa apakah aplikasi berhasil dikompilasi, jalankan:

```bash
.\gradlew.bat build
```

Pada Linux atau macOS, gunakan `./gradlew build`.

---

## Penghentian Aplikasi

Untuk menghentikan container database:

```bash
docker compose down
```

Data PostgreSQL disimpan dalam Docker volume bernama `sikopdes-postgres-data`, sehingga data tetap tersedia ketika container dihentikan dan dijalankan kembali.

**Catatan:** Hindari menggunakan `docker compose down -v` jika ingin mempertahankan data database.
