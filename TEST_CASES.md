# Tabel Pengujian Demo Kasir Kita

Nama penguji: ____________________  Tanggal: ____________________  Build: ____________________

| ID | Skenario | Langkah / data uji | Hasil yang diharapkan | Hasil aktual | Status |
|---|---|---|---|---|---|
| TC-01 | Halaman kasir tampil | Buka `/` | Daftar menu, pesanan kosong, dan nama kasir tampil |  |  |
| TC-02 | Tambah item valid | Tambah Ayam Goreng Sambal, jumlah 2 | Item muncul; subtotal dan total Rp36.000 |  |  |
| TC-03 | Item yang sama digabung | Tambahkan item yang sama dua kali | Satu baris item dengan jumlah terakumulasi |  |  |
| TC-04 | Jumlah nol ditolak | Kirim jumlah 0 | Pesan validasi tampil; pesanan tidak berubah |  |  |
| TC-05 | Menu tidak dikenal | Kirim ID menu yang tidak ada | Pesan kesalahan tampil; server tetap berjalan |  |  |
| TC-06 | Hapus item | Hapus item dari pesanan | Baris hilang dan total dihitung ulang |  |  |
| TC-07 | Nama pelanggan | Ubah nama sebelum menambah item | Nama pesanan diperbarui |  |  |
| TC-08 | Bayar tunai pas | Pesan Ayam Goreng Rp18.000; bayar Rp18.000 | Status lunas; kembalian Rp0 |  |  |
| TC-09 | Bayar tunai dengan kembalian | Pesan Rp18.000; bayar Rp20.000 | Status lunas; kembalian Rp2.000 |  |  |
| TC-10 | Uang tunai kurang | Pesan Rp18.000; bayar Rp10.000 | Pesan uang kurang; tidak dicatat sebagai transaksi |  |  |
| TC-11 | Pembayaran QRIS | Pilih QRIS untuk pesanan berisi item | Pembayaran berhasil sebesar total tagihan |  |  |
| TC-12 | Pesanan kosong dibayar | Klik proses tanpa item | Tombol nonaktif atau pesan kesalahan; tidak ada transaksi |  |  |
| TC-13 | Pesanan baru setelah lunas | Selesaikan pembayaran, lalu lihat halaman kasir | Pesanan baru kosong dengan ID berbeda |  |  |
| TC-14 | Laporan semua transaksi | Buka `/laporan` setelah pembayaran sukses | Jumlah, pendapatan, metode, menu terlaris, dan riwayat cocok |  |  |
| TC-15 | Filter laporan tanggal | Pilih tanggal dengan transaksi | Hanya transaksi pada tanggal itu yang dihitung |  |  |
| TC-16 | Tanggal tanpa transaksi | Pilih tanggal lain | Nilai rekap nol dan pesan belum ada transaksi tampil |  |  |
| TC-17 | Tambah menu baru | Isi ID baru, nama, kategori, harga, dan atribut; simpan | Menu baru muncul di daftar dan bisa dipesan |  |  |
| TC-18 | ID menu duplikat | Tambahkan menu dengan ID yang sudah ada | Pesan ID sudah dipakai tampil; menu lama tidak berubah |  |  |

**Catatan demo:** data disimpan sementara di memori. Restart server akan menghapus pesanan dan riwayat transaksi demo. Isi kolom hasil aktual dan status saat demo; pilih Lulus/Gagal berdasarkan pengamatan.
