<div align="center">

  <h1>⚡ RAKSHA – Live Security & Emergency SOS Tracker</h1>
  <h3>Real-Time Location Tracking, Dynamic Police Station Radar & Instant Emergency SOS</h3>

  <p>
    An enterprise-grade, lightweight personal safety web application engineered for high-speed emergency response, live precision location mapping, and zero-latency speed dialing.
  </p>

<!-- Live Deployment & Repository Badges -->
<p align="center">
  <a href="https://raksha-d7tc.vercel.app"><img src="https://img.shields.io/badge/Live_Demo-raksha--d7tc.vercel.app-10b981?style=for-the-badge&logo=vercel&logoColor=white" alt="Live Demo"></a>
  <a href="https://github.com/Annugill001/Raksha/stargazers"><img src="https://img.shields.io/github/stars/Annugill001/Raksha?style=for-the-badge&color=7c3aed" alt="Stars"></a>
  <a href="https://github.com/Annugill001/Raksha/issues"><img src="https://img.shields.io/github/issues/Annugill001/Raksha?style=for-the-badge&color=10b981" alt="Issues"></a>
  <a href="https://github.com/Annugill001/Raksha/blob/main/LICENSE"><img src="https://img.shields.io/github/license/Annugill001/Raksha?style=for-the-badge&color=f59e0b" alt="License"></a>
</p>

  <br />
</div>

---

## 🌐 Live Application
The production app is live and fully accessible at:  
👉 **[https://raksha-d7tc.vercel.app](https://raksha-d7tc.vercel.app)**

---

## 📌 About The Project

**Raksha** is a lightweight, responsive web application engineered for real-time personal safety and emergency response. Built with privacy, client-side encryption, and operational speed in mind, Raksha automatically tracks live GPS coordinates, analyzes local safety metrics, fetches the closest police stations or local chowks with direct dialing capabilities, and triggers instant SOS alerts directly to trusted guardians and national emergency desks.

---

## ✨ Key Features

- **🔴 One-Tap Emergency Speed Dial:** Hardware-level direct call routing using native `tel:` protocols to national emergency lines (`112`, `1091`, `100`) and saved guardian contacts.
- **📍 Dynamic Area & Chowk Radar:** Real-time spatial scanning via OpenStreetMap & Overpass API to pinpoint nearest Police Stations, Chowks, and local emergency helplines.
- **🛰️ Live Precision GPS Tracking:** Continuous browser-level GPS tracking utilizing HTML5 Geolocation API with accuracy indicators.
- **💬 Direct WhatsApp SOS Dispatch:** Generates instant `wa.me` spatial links pre-filled with live Google Maps coordinates for direct emergency contact messaging without third-party API dependencies.
- **🚨 National Helpline Quick-Access:** Dedicated speed-dial shortcuts for Emergency (`112`), Women Helpline (`1091`), Police Desk (`100`), and Child/Abuse Help (`181`).
- **👥 Encrypted Local Vault:** Client-isolated, zero-server storage using `localStorage` to manage trusted guardian numbers securely.

---

## 🛠️ Tech Stack & Tools

| Layer | Technology / API | Purpose |
| :--- | :--- | :--- |
| **Frontend Framework** | HTML5, Modern CSS3 | Responsive Flexbox/Grid UI layout |
| **Client Scripting** | Vanilla JavaScript (ES6+, Async/Await) | Zero-framework runtime execution |
| **Location Data** | HTML5 Geolocation API | Precise GPS coordinate acquisition |
| **Maps & Spatial Data** | Overpass API & Nominatim Engine | OpenStreetMap reverse geocoding & spatial lookup |
| **Dispatch Protocol** | URI Protocols (`tel:`, `wa.me`) | Hardware dialer & WhatsApp messaging integration |
| **Hosting & Deployment** | Vercel Edge Platform | Global SSL-secured HTTPS web hosting |
| **Data Storage** | Native `localStorage` | Persistent client-side guardian contact vault |

---

## 🏗️ Architecture & Data Flow

```text
+-----------------------------------------------------------------------+
|                            Client (Browser)                           |
|                                                                       |
|  +--------------------+   HTML5 GPS   +----------------------------+  |
|  | User Interface     | ------------> | Geolocation API            |  |
|  | (Emergency UI/Map) | <------------ | (Lat / Lon Coordinates)    |  |
|  +--------------------+               +----------------------------+  |
|            |                                        |                 |
|            | Direct Dial / WhatsApp Intent          | Overpass Query  |
|            v                                        v                 |
|  +--------------------+               +----------------------------+  |
|  | Hardware Dialer /  |               | Nominatim / Overpass API   |  |
|  | Native WhatsApp    |               | (Nearest Police / Chowk)   |  |
|  +--------------------+               +----------------------------+  |
|            |                                                          |
+------------|----------------------------------------------------------+
             |
             v
   +--------------------+
   | Direct Call / SOS  |
   | (112 / 1091 / 100) |
   +--------------------+
