"""Web kasir demo yang menghubungkan form dengan model OOP."""
from datetime import date

from flask import Flask, flash, redirect, render_template, request, url_for

from models import Kasir, Makanan, Minuman, Penyimpanan

app = Flask(__name__)
app.secret_key = "kasir-demo-pbo"

db = Penyimpanan()
db.isi_data_awal()
kasir = db.login("kasir", "kasir123")
pesanan_aktif = None


def pastikan_pesanan():
    global pesanan_aktif
    if pesanan_aktif is None or pesanan_aktif.status == "Lunas":
        pesanan_aktif = kasir.buat_pesanan(db, "Pelanggan Umum")
    return pesanan_aktif


@app.route("/")
def index():
    pesanan = pastikan_pesanan()
    return render_template(
        "kasir.html", kasir=kasir, menu_list=db.daftar_menu(), pesanan=pesanan,
        items=pesanan.get_items(), total=pesanan.hitung_total(),
    )


@app.post("/pesanan/pelanggan")
def ubah_pelanggan():
    pesanan = pastikan_pesanan()
    nama = request.form.get("nama_pelanggan", "").strip()
    if pesanan.kosong and nama:
        pesanan.nama_pelanggan = nama
    elif not nama:
        flash("Nama pelanggan wajib diisi.", "danger")
    else:
        flash("Nama pelanggan hanya dapat diubah sebelum menambahkan item.", "warning")
    return redirect(url_for("index"))


@app.post("/tambah-item")
def tambah_item():
    try:
        pesanan = pastikan_pesanan()
        menu = db.cari_menu(request.form.get("id_menu", ""))
        pesanan.tambah_item(menu, request.form.get("jumlah", "1"))
        flash(f"{menu.nama} ditambahkan ke pesanan.", "success")
    except (ValueError, TypeError) as error:
        flash(str(error), "danger")
    return redirect(url_for("index"))


@app.post("/menu/tambah")
def tambah_menu():
    try:
        kategori = request.form.get("kategori", "")
        data = (
            Makanan(
                request.form.get("id_menu", ""),
                request.form.get("nama", ""),
                request.form.get("harga", ""),
                request.form.get("tingkat_pedas", "Sedang"),
            ) if kategori == "Makanan" else Minuman(
                request.form.get("id_menu", ""),
                request.form.get("nama", ""),
                request.form.get("harga", ""),
                request.form.get("suhu", "Dingin"),
            ) if kategori == "Minuman" else None
        )
        if data is None:
            raise ValueError("Pilih kategori makanan atau minuman.")
        db.tambah_menu(data)
        flash(f"Menu {data.nama} berhasil ditambahkan.", "success")
    except (ValueError, TypeError) as error:
        flash(str(error), "danger")
    return redirect(url_for("index"))


@app.post("/hapus-item")
def hapus_item():
    try:
        pastikan_pesanan().hapus_item(request.form.get("id_menu", ""))
        flash("Item dihapus dari pesanan.", "success")
    except ValueError as error:
        flash(str(error), "danger")
    return redirect(url_for("index"))


@app.post("/bayar")
def bayar():
    try:
        pembayaran = kasir.proses_pembayaran(
            db, pastikan_pesanan(), request.form.get("metode", ""),
            request.form.get("jumlah_bayar") or None,
        )
        flash(
            f"Pembayaran {pembayaran.id_pembayaran} berhasil. "
            f"Total Rp{pembayaran.total_tagihan:,.0f}; "
            f"kembalian Rp{pembayaran.kembalian:,.0f}.", "success",
        )
    except (ValueError, TypeError) as error:
        flash(str(error), "danger")
    return redirect(url_for("index"))


@app.route("/laporan")
def laporan():
    raw_date = request.args.get("tanggal", "")
    try:
        tanggal = date.fromisoformat(raw_date) if raw_date else None
    except ValueError:
        tanggal = None
        flash("Format tanggal tidak valid.", "danger")
    rekap = db.laporan.rekap_penjualan(tanggal)
    transaksi = db.laporan.get_semua_transaksi()
    if tanggal:
        transaksi = [p for p in transaksi if p.waktu.date() == tanggal]
    return render_template("laporan.html", rekap=rekap, transaksi=transaksi,
                           tanggal=raw_date)


if __name__ == "__main__":
    app.run(debug=False)
