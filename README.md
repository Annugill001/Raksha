# Raksha

Personal safety web app and Android APK built for quick emergency help, live location sharing, and finding nearby police stations and hospitals.

Live site: https://raksha-d7tc.vercel.app
Android APK: https://raksha-d7tc.vercel.app/downloads/Raksha.apk

## Features

- One-tap SOS button with WhatsApp location sharing and optional email alerts
- Live GPS lookup using OpenStreetMap (Nominatim & Overpass) for nearest police stations, hospitals, and locality name
- Safety map with area risk markers and community hazard reports
- Safe Walk check-in timer that raises a missed check-in alert if the timer expires
- Emergency contacts list, past SOS history, and saved location pings
- Quick tools: siren alarm and fake incoming call screen
- Searchable Indian helplines (`112`, `1091`, `181`, `100`, `108`, `1930`, and more)
- Printable emergency medical ID card on the profile page
- Login / Signup accounts, plus an admin analytics view
- Installable as a PWA on Android, iPhone, Mac, and desktop, or via the Android APK

## Tech Stack

- **Frontend:** HTML, CSS, JavaScript, Leaflet.js, Chart.js
- **Vercel Deployment:** Node.js + Express (`server.js`)
- **Java Backend:** Java 21, Spring Boot 3, Spring Security (JWT + BCrypt), JPA / Hibernate (`backend/`)
- **Database:** H2 file database by default, with PostgreSQL and MySQL configs and SQL schemas in `backend/src/main/resources/db/`
- **Android App:** Lightweight native WebView wrapper in `android-app/`

## Running Locally

### With Node.js
```bash
npm install
node server.js
```
Open `http://localhost:3000`.

### With Java (Spring Boot + H2 DB)
```bash
./start-java.sh
```
Open `http://localhost:8080`.
H2 console is available at `http://localhost:8080/h2-console` (`jdbc:h2:file:./data/raksha_db`, user `sa`, blank password).

### Environment Variables
- `MY_EMAIL`, `MY_APP_PASSWORD` - optional Gmail SMTP credentials for SOS emails
- `JWT_SECRET` - secret key for signing tokens
- `ADMIN_EMAIL`, `ADMIN_PASSWORD` - custom admin login credentials

## Author

Made by [Annu Gill](https://github.com/Annugill001)
