# UNYIL TikTok LIVE Bridge

This small Node.js service reads public TikTok LIVE comments by creator username and forwards them to the UNYIL app over Socket.IO. It does **not** ask for TikTok passwords, OTPs, or session cookies. The Android app speaks its locally generated response through the phone speaker.

## Requirements
- Node.js 20+
- A continuously running Node.js host with WebSocket support
- A public TikTok account that is currently LIVE

## Run locally
```sh
cd server
npm install
npm start
``
The service listens on port 3000 by default. Open `http://localhost:3000/health` to check it.

## Deploy
Deploy this `server` directory as a persistent Node.js web service. Set the start command to `npm start`, Node version to 20 or newer, and use the host-provided `PORT`. The host must support long-lived WebSocket connections; static hosting and ordinary Vercel serverless functions are not suitable for this process.

After deployment, copy the service's HTTPS URL into the app's **Alamat server penghubung** field (use `https://...`, not a page URL). The app will connect over Socket.IO.

## Important limitations
- This is an unofficial reverse-engineered reader, not a TikTok-approved API. TikTok can change its protocol or block access at any time.
- It reads public LIVE comments only. It does not post replies into TikTok chat.
- The app reads generated replies aloud on the Android phone. TikTok viewers will hear the speaker only if the LIVE phone's microphone picks up that sound.
- Keep the bridge host private to your use where possible. Do not add TikTok passwords, OTPs, or session cookies.
- Do not use this for spam; keep spoken replies respectful and moderate the live chat.
