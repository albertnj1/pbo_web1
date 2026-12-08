# Kasir Kita - Proyek PBO

Aplikasi demo kasir berbasis Flask yang memanggil objek pada folder `models`.

## Menjalankan

Gunakan Python 3.10 atau lebih baru. Pasang Flask jika belum tersedia:

```bash
python -m pip install Flask
python app.py
```

Buka `http://127.0.0.1:5000`. Template memakai Bootstrap 5.3 dari CDN, jadi koneksi internet diperlukan untuk tampilan Bootstrap.

## Akun dan data demo

Halaman kasir memakai akun demo `kasir` (kata sandi `kasir123`) dan enam menu yang disiapkan `Penyimpanan.isi_data_awal()`. Ini bukan login web; halaman demo langsung dibuka sebagai kasir. Pesanan dan laporan disimpan di memori dan direset saat server dimulai ulang.

## Alur aplikasi

1. Halaman kasir menampilkan menu dari `Penyimpanan`.
2. Form tambah/hapus item memanggil method `Pesanan`.
3. Form pembayaran memanggil `Kasir.proses_pembayaran()`; pembayaran tunai memvalidasi uang dan pembayaran sukses masuk ke `Laporan`.
4. `/laporan` menampilkan ringkasan dan riwayat; tanggal dapat difilter.

## Menambah menu lewat halaman

Buka bagian **Tambahkan menu baru** di halaman kasir. Isi ID unik (contoh `M04` atau `D04`), nama, kategori, harga, lalu atribut makanan/minuman yang muncul. Data menu baru hanya ada selama server aktif; jika server dimulai ulang, menu kembali ke daftar awal.

## Berbagi demo sementara lewat internet

1. Jalankan aplikasi di satu Terminal: `python3 app.py`.
2. Pasang `cloudflared` dari halaman unduhan resmi Cloudflare (Homebrew bukan satu-satunya cara).
3. Di Terminal kedua jalankan `cloudflared tunnel --url http://127.0.0.1:5000 --allowed-mail EMAIL_TEMAN`.
4. Bagikan URL `trycloudflare.com` yang muncul. Teman memasukkan email yang diizinkan dan kode sekali pakai. Hentikan tunnel dengan `Control + C` saat selesai.

Tautan tunnel berganti setiap kali dibuat dan hanya berfungsi selama aplikasi serta proses tunnel berjalan. Ini untuk pratinjau, bukan layanan produksi. Aplikasi masih demo: belum ada login di situs dan data di memori akan hilang ketika server berhenti.

## Login dan penyimpanan

Class `Admin`, `Kasir`, dan verifikasi password sudah ada pada model, tetapi belum ada form login dan pengelolaan sesi web. Untuk demo satu kasir offline, login bisa ditunda. Sebelum membagikan alamat ke internet, batasi tunnel dengan email seperti langkah di atas atau tambahkan login web.

Penyimpanan saat ini memakai dictionary Python (`Penyimpanan`) dan daftar riwayat dalam memori. Untuk menyimpan menu dan transaksi setelah server ditutup, tahap berikutnya yang ringan adalah SQLite; SQLite ikut tersedia di Python dan menyimpan data dalam satu file database. Untuk penggunaan beberapa kasir bersamaan atau produksi, perlu juga login/sesi, pembatasan role, dan database yang dirancang untuk beberapa pengguna.

## Pengujian demo

Gunakan tabel skenario di [`TEST_CASES.md`](TEST_CASES.md) saat demonstrasi. Tabel ini adalah lembar uji manual; catat hasil aktual dan status selama aplikasi dicoba.
