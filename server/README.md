# UNYIL TikTok LIVE Bridge

Layanan Node.js ini membaca komentar LIVE publik berdasarkan username TikTok dan meneruskannya ke APK UNYIL melalui Socket.IO. Tidak meminta password, OTP, atau cookie akun.

## Cara gratis di HP Android (Termux)
Gunakan HP kedua yang juga memasang APK UNYIL. TikTok LIVE tetap berjalan di HP pertama.

1. Pasang **Termux dari F-Droid** (bukan versi Play Store yang lama).
2. Buka Termux, jalankan satu per satu:
```sh
pkg update -y
pkg install nodejs-lts curl -y
mkdir -p ~/unyil-bridge
cd ~/unyil-bridge
curl -L "https://raw.githubusercontent.com/mohammadariyanto019-droid/unyil-ai-zodiak-live./main/server/package.json" -o package.json
curl -L "https://raw.githubusercontent.com/mohammadariyanto019-droid/unyil-ai-zodiak-live./main/server/index.js" -o index.js
npm install
```
3. Jalankan layanan:
```sh
termux-wake-lock
HOST=127.0.0.1 PORT=3000 npm start
```
Biarkan Termux berjalan. Jangan tutup paksa. Matikan optimasi baterai untuk Termux agar Android tidak menghentikannya.
4. Buka APK UNYIL di HP yang sama. Kolom alamat server sudah diisi `http://127.0.0.1:3000`.
5. Masukkan username akun TikTok yang sedang LIVE di HP pertama, tekan **SIMPAN USERNAME**, lalu **SAMBUNG KE LIVE**.
6. Saat status berubah hijau, komentar LIVE akan masuk dan UNYIL membacakan balasan lewat speaker HP kedua. Arahkan speaker HP kedua dekat mikrofon HP pertama dengan volume secukupnya.

## Cek layanan
Buka browser HP kedua ke `http://127.0.0.1:3000/health`. Hasil yang benar adalah JSON dengan `ok: true`.

## Hosting server eksternal
Bisa juga dipasang sebagai layanan Node.js yang selalu aktif dan mendukung WebSocket. Untuk hosting eksternal, masukkan URL HTTPS server ke kolom alamat di APK.

## Batasan penting
- Ini pembaca LIVE tidak resmi berbasis reverse engineering; TikTok bisa mengubah sistemnya sehingga koneksi sewaktu-waktu gagal.
- Hanya membaca komentar LIVE publik. Tidak mengirim balasan tertulis ke chat TikTok.
- Jawaban suara dibuat dengan pola percakapan sederhana, bukan model ChatGPT penuh.
- Penonton hanya mendengar suara UNYIL jika mikrofon HP yang menjalankan LIVE menangkap suara dari speaker HP kedua.
- Jangan pernah masukkan password, OTP, atau cookie TikTok.
