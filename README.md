# 🏍️ Bike Run — বাইক রান

Offline GPS bike ride tracker for Android. Start a ride, put the phone in your pocket, and at the end of the day it tells you exactly how many kilometres you rode.

## ✨ Features

- ▶️ One-tap ride start/stop with live distance, speed and duration
- 📴 Works fully **offline** — no internet permission at all
- 🌙 Screen-off tracking via a foreground service with live notification
- 🏠 Return-to-start detection: notification with today's total kilometres when you arrive back
- 📅 Daily totals and ride history by date, with average/max speed
- 🎯 GPS drift filtering (accuracy, jump and minimum-movement checks) for honest distance
- 🏍️ Personalised for the Hero Ignitor 125

## 🛠️ Tech

Native Android (Java), `LocationManager` GPS — no Google Play Services dependency. Min Android 7.0 (API 24).

## 🔨 Build

Requires JDK 17 and Android SDK build-tools (aapt2, d8, zipalign, apksigner). No Gradle needed — the project builds with the included script:

```bash
export KEYSTORE_PASS=your-keystore-password
./build.sh
```

The signing keystore is **not** included in this repository. Create your own and never commit it.

## 🔒 Privacy

All data stays on the device. No analytics, no tracking, no data is sent anywhere.

---

**Author:** MD. Shamsul Islam — Diploma in Power Engineering · Spare Parts Division, Nitol Motors Limited
