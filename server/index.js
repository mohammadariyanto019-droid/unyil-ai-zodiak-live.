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
