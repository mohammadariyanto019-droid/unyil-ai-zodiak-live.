# UNYIL AI ZODIAK LIVE

Android app and web interface for entertainment horoscope readings and spoken interaction.

## Android APK
GitHub Actions builds the Android debug APK automatically. Open the repository's **Actions** tab, choose the latest successful **Build UNYIL Android APK** run, and download the `UNYIL-AI-ZODIAK-LIVE-APK` artifact. Unzip it and install `app-debug.apk`.

## TikTok LIVE comment reader
The app now includes a client connection screen and a separate Node.js bridge in [server/](server/README.md). The bridge reads public LIVE comments by username using an unofficial community connector and forwards them to the app. The app can generate a simple rule-based spoken reply, including a horoscope when a viewer sends a valid date in DD-MM-YYYY format.

**Important:** The bridge must be deployed as a continuously running Node.js service with WebSocket support. A static Vercel site or ordinary serverless function is not enough. The bridge has been added to this repository, but it is not hosted or live yet. Until a server URL is deployed and entered in the app, the TikTok status correctly stays red.

The reader is unofficial and may stop working if TikTok changes its systems. It does not send written replies into TikTok chat. The phone speaker must be audible to the LIVE phone microphone for viewers to hear the spoken reply. Never provide TikTok passwords, OTPs, or session cookies.

## Privacy and entertainment
The app stores the entered TikTok username locally on the device. Horoscope content is for entertainment and is not a factual prediction.
