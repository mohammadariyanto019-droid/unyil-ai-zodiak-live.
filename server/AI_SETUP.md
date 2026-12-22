# UNYIL ASISTEN — konfigurasi AI

Server ini membaca komentar LIVE dan meneruskan teks ke layanan AI. Kunci API harus disimpan sebagai environment variable di layanan hosting server, bukan di aplikasi Android atau file GitHub.

## Environment variables

- `OPENAI_API_KEY`: API key milik pengelola server. Wajib untuk jawaban AI umum.
- `OPENAI_MODEL`: opsional; default `gpt-4o-mini`.

Jangan commit, kirim di chat, atau masukkan API key ke APK. Jika key pernah terlanjur terbuka, cabut dan buat key baru.

## Menjalankan server

Dari folder `server`:

```bash
npm install
npm start
```

Gunakan hosting Node.js yang mendukung proses server terus berjalan dan WebSocket/Socket.IO. Atur Start Command ke `npm start`, lalu tambahkan `OPENAI_API_KEY` dan opsional `OPENAI_MODEL` pada bagian Environment Variables/Secrets di dashboard hosting.

Setelah server aktif, masukkan URL HTTPS server tersebut di kolom alamat server pada aplikasi. Jangan gunakan `127.0.0.1` untuk server yang berjalan di internet.

## Catatan

- Penggunaan OpenAI API ditagih terpisah dari langganan ChatGPT dan memerlukan akun API dengan billing/kuota aktif.
- Tanpa `OPENAI_API_KEY`, aplikasi hanya memakai balasan cadangan berbasis aturan, bukan AI umum.
- Pembaca komentar TikTok menggunakan konektor tidak resmi dan dapat berhenti bekerja bila TikTok mengubah sistemnya.
- Aplikasi membacakan jawaban melalui speaker. Apakah suara terdengar oleh penonton bergantung pada apakah mikrofon LIVE TikTok menangkap suara speaker.
- Server saat ini tidak mengirim balasan teks ke chat TikTok.
