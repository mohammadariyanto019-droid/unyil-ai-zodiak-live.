import express from 'express';
import http from 'node:http';
import { Server } from 'socket.io';
import { TikTokLiveConnection, WebcastEvent, ControlEvent } from 'tiktok-live-connector';

const app = express();
app.get('/', (_req, res) => res.json({ name: 'UNYIL TikTok LIVE Bridge', status: 'ready', note: 'Unofficial public LIVE comment reader. No TikTok password is requested.' }));
app.get('/health', (_req, res) => res.json({ ok: true }));
const server = http.createServer(app);
const io = new Server(server, {
  cors: { origin: process.env.ALLOWED_ORIGIN ? process.env.ALLOWED_ORIGIN.split(',') : '*', methods: ['GET', 'POST'] },
  transports: ['websocket', 'polling']
});
const liveConnections = new Map();

io.on('connection', (socket) => {
  socket.on('ask-ai', async (payload = {}) => {
    const requestId = String(payload.requestId || '').slice(0, 80);
    const message = String(payload.message || '').trim().slice(0, 1200);
    if (!message) return;
    if (!process.env.OPENAI_API_KEY) {
      socket.emit('ai-error', { requestId, message: 'AI belum diaktifkan. Admin server perlu memasang OPENAI_API_KEY.' });
      return;
    }
    try {
      const response = await fetch('https://api.openai.com/v1/chat/completions', {
        method: 'POST',
        headers: { 'Authorization': 'Bearer ' + process.env.OPENAI_API_KEY, 'Content-Type': 'application/json' },
        body: JSON.stringify({
          model: process.env.OPENAI_MODEL || 'gpt-4o-mini',
          messages: [
            { role: 'system', content: 'Kamu adalah UNYIL ASISTEN, teman ngobrol LIVE berbahasa Indonesia. Jawab semua jenis komentar dengan ramah, alami, singkat untuk dibacakan lewat speaker (maksimal sekitar 65 kata). Jangan mengaku sebagai manusia. Untuk tanggal lahir, hitung zodiak hanya jika tanggal valid dan sebut ramalan sebagai hiburan, bukan kepastian. Jangan memberi instruksi berbahaya. Jika komentar tidak jelas, tanyakan dengan sopan.' },
            { role: 'user', content: message }
          ],
          temperature: 0.7,
          max_tokens: 180
        })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data?.error?.message || 'Layanan AI gagal merespons.');
      const answer = String(data?.choices?.[0]?.message?.content || '').trim();
      if (!answer) throw new Error('AI tidak mengirim jawaban.');
      socket.emit('ai-reply', { requestId, answer });
    } catch (error) {
      socket.emit('ai-error', { requestId, message: String(error?.message || 'AI sedang tidak tersedia.').slice(0, 220) });
    }
  });

  socket.emit('live-status', { connected: false, message: 'Masukkan username LIVE lalu sambungkan.' });

  socket.on('connect-live', async (payload = {}) => {
    const username = String(payload.username || '').trim().replace(/^@/, '');
    if (!/^[A-Za-z0-9._]{2,24}$/.test(username)) {
      socket.emit('live-error', { message: 'Username TikTok tidak valid.' });
      return;
    }
    const previous = liveConnections.get(socket.id);
    if (previous) {
      try { await previous.disconnect(); } catch {}
      liveConnections.delete(socket.id);
    }

    socket.emit('live-status', { connected: false, message: 'Mencari LIVE @' + username + '...' });
    const connection = new TikTokLiveConnection(username);
    liveConnections.set(socket.id, connection);

    connection.on(ControlEvent.ERROR, ({ info, exception } = {}) => {
      socket.emit('live-error', { message: String(info || exception?.message || 'Penghubung TikTok mengalami kendala.') });
    });
    connection.on(WebcastEvent.CHAT, (event = {}) => {
      if (!socket.connected) return;
      const comment = String(event.content || event.comment || '').slice(0, 500);
      if (!comment) return;
      socket.emit('live-comment', {
        username: String(event.user?.displayId || event.user?.uniqueId || 'penonton').slice(0, 64),
        comment
      });
    });
    try {
      const state = await connection.connect();
      if (liveConnections.get(socket.id) !== connection) {
        try { await connection.disconnect(); } catch {}
        return;
      }
      socket.emit('live-status', {
        connected: true,
        message: 'Berhasil membaca LIVE @' + username + '. Komentar akan masuk otomatis.',
        roomId: String(state.roomId || '')
      });
    } catch (error) {
      liveConnections.delete(socket.id);
      try { await connection.disconnect(); } catch {}
      socket.emit('live-error', { message: 'Tidak bisa tersambung. Pastikan akun sedang LIVE dan username benar. ' + String(error?.message || '').slice(0, 180) });
    }
  });

  socket.on('disconnect-live', async () => {
    const connection = liveConnections.get(socket.id);
    if (connection) {
      liveConnections.delete(socket.id);
      try { await connection.disconnect(); } catch {}
    }
    socket.emit('live-status', { connected: false, message: 'Koneksi LIVE dihentikan.' });
  });

  socket.on('disconnect', async () => {
    const connection = liveConnections.get(socket.id);
    if (connection) {
      liveConnections.delete(socket.id);
      try { await connection.disconnect(); } catch {}
    }
  });
});

const port = Number(process.env.PORT || 3000);
const host = process.env.HOST || '0.0.0.0';
server.listen(port, host, () => console.log('UNYIL LIVE bridge listening on ' + host + ':' + port));
