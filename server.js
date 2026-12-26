const express = require('express');
const cors = require('cors');
const crypto = require('crypto');
const path = require('path');
const nodemailer = require('nodemailer');

const app = express();

app.use(cors({
    origin: '*',
    methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
    allowedHeaders: ['Content-Type', 'Accept', 'Authorization']
}));
app.use(express.json());

const JWT_SECRET = process.env.JWT_SECRET || 'RakshaVercelJwtSigningKeyForPersonalSafetyPlatform2026!';
const TOKEN_TTL_MS = 7 * 24 * 60 * 60 * 1000;

// Optional Gmail SMTP for SOS Email Alerts
const myEmail = process.env.MY_EMAIL || '';
const myAppPassword = process.env.MY_APP_PASSWORD || '';
const transporter = (myEmail && myAppPassword)
    ? nodemailer.createTransport({ service: 'gmail', auth: { user: myEmail, pass: myAppPassword } })
    : null;

// ================= Crypto & Auth Helpers =================
function hashPassword(password) {
    const salt = crypto.randomBytes(16).toString('hex');
    const hash = crypto.scryptSync(password, salt, 64).toString('hex');
    return `${salt}:${hash}`;
}

function verifyPassword(password, stored) {
    if (!stored || !stored.includes(':')) return false;
    const [salt, key] = stored.split(':');
    const hashBuf = crypto.scryptSync(password, salt, 64);
    const keyBuf = Buffer.from(key, 'hex');
    if (hashBuf.length !== keyBuf.length) return false;
    return crypto.timingSafeEqual(hashBuf, keyBuf);
}

function b64url(input) {
    return Buffer.from(input).toString('base64url');
}

function signToken(user) {
    const header = b64url(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
    const payload = b64url(JSON.stringify({
        sub: user.email,
        uid: user.id,
        role: user.role,
        iat: Math.floor(Date.now() / 1000),
        exp: Math.floor((Date.now() + TOKEN_TTL_MS) / 1000)
    }));
    const sig = crypto.createHmac('sha256', JWT_SECRET).update(`${header}.${payload}`).digest('base64url');
    return `${header}.${payload}.${sig}`;
}

function verifyToken(token) {
    try {
        const parts = token.split('.');
        if (parts.length !== 3) return null;
        const [header, payload, sig] = parts;
        const expected = crypto.createHmac('sha256', JWT_SECRET).update(`${header}.${payload}`).digest('base64url');
        if (sig !== expected) return null;
        const data = JSON.parse(Buffer.from(payload, 'base64url').toString('utf8'));
        if (data.exp && data.exp * 1000 < Date.now()) return null;
        return data;
    } catch {
        return null;
    }
}

function computeInitials(name) {
    if (!name || !name.trim()) return 'RK';
    const parts = name.trim().split(/\s+/);
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

function distanceKm(lat1, lon1, lat2, lon2) {
    const R = 6371;
    const toRad = d => (d * Math.PI) / 180;
    const dLat = toRad(lat2 - lat1);
    const dLon = toRad(lon2 - lon1);
    const a = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
    return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 100) / 100;
}

function hoursAgo(h) { return new Date(Date.now() - h * 3600 * 1000).toISOString(); }
function daysAgo(d) { return new Date(Date.now() - d * 86400 * 1000).toISOString(); }
function minsFromNow(m, base = Date.now()) { return new Date(base + m * 60 * 1000).toISOString(); }

function toPublicUser(u) {
    return {
        id: u.id,
        fullName: u.fullName,
        email: u.email,
        phone: u.phone || '',
        role: u.role,
        bloodGroup: u.bloodGroup || '',
        medicalNotes: u.medicalNotes || '',
        allergies: u.allergies || '',
        homeAddress: u.homeAddress || '',
        city: u.city || 'New Delhi',
        emergencyPin: u.emergencyPin || '',
        avatarInitials: u.avatarInitials || computeInitials(u.fullName),
        verified: u.verified !== false,
        createdAt: u.createdAt,
        lastLoginAt: u.lastLoginAt || null
    };
}

// ================= Seeded In-Memory Store =================
// Mirrors the 11-table Java Spring Boot database so Vercel works out of the box.
// Note: For permanent multi-user persistence, connect PostgreSQL/MySQL or host /backend.
let seq = { user: 4, contact: 7, alert: 6, crumb: 6, walk: 5, report: 17, zone: 19, place: 35, helpline: 17, log: 7 };

const db = {
    users: [
        {
            id: 1, fullName: 'Ananya Sharma', email: 'ananya@raksha.app', phone: '+91 98110 44512',
            passwordHash: hashPassword('Raksha@123'), role: 'USER', bloodGroup: 'O+',
            allergies: 'Penicillin', medicalNotes: 'Carries an asthma inhaler in handbag.',
            homeAddress: 'B-42, Safdarjung Enclave, New Delhi 110029', city: 'New Delhi', emergencyPin: '4829',
            avatarInitials: 'AS', verified: true, createdAt: daysAgo(12), lastLoginAt: hoursAgo(2)
        },
        {
            id: 2, fullName: 'Priya Nair', email: 'priya@raksha.app', phone: '+91 98201 77890',
            passwordHash: hashPassword('Raksha@123'), role: 'USER', bloodGroup: 'A+',
            allergies: '', medicalNotes: '', homeAddress: '14 Pali Hill, Bandra West, Mumbai 400050',
            city: 'Mumbai', emergencyPin: '9134', avatarInitials: 'PN', verified: true, createdAt: daysAgo(10), lastLoginAt: hoursAgo(6)
        },
        {
            id: 3, fullName: 'Raksha Command Admin',
            email: (process.env.ADMIN_EMAIL || 'admin@raksha.app').trim().toLowerCase(),
            phone: '+91 11 4000 1122',
            passwordHash: hashPassword(process.env.ADMIN_PASSWORD || 'Admin@123'),
            role: 'ADMIN', bloodGroup: 'B+',
            allergies: '', medicalNotes: '', homeAddress: 'Raksha Operations Hub, Connaught Place, New Delhi',
            city: 'New Delhi', emergencyPin: '', avatarInitials: 'RC', verified: true, createdAt: daysAgo(20), lastLoginAt: hoursAgo(1)
        }
    ],
    contacts: [
        { id: 1, userId: 1, name: 'Sunita Sharma', relationship: 'Mother', phone: '+919811044001', email: 'sunita.sharma@example.com', priorityOrder: 1, notifySms: true, notifyEmail: true, notifyWhatsapp: true, isPrimary: true, createdAt: daysAgo(10) },
        { id: 2, userId: 1, name: 'Rajesh Sharma', relationship: 'Father', phone: '+919811044002', email: 'rajesh.sharma@example.com', priorityOrder: 2, notifySms: true, notifyEmail: true, notifyWhatsapp: true, isPrimary: false, createdAt: daysAgo(10) },
        { id: 3, userId: 1, name: 'Kavya Verma', relationship: 'Best Friend', phone: '+919811044003', email: 'kavya.v@example.com', priorityOrder: 3, notifySms: true, notifyEmail: true, notifyWhatsapp: true, isPrimary: false, createdAt: daysAgo(9) },
        { id: 4, userId: 1, name: 'Vikram Mehta', relationship: 'Flatmate', phone: '+919811044004', email: '', priorityOrder: 4, notifySms: true, notifyEmail: false, notifyWhatsapp: true, isPrimary: false, createdAt: daysAgo(8) },
        { id: 5, userId: 2, name: 'Meera Nair', relationship: 'Sister', phone: '+919820177111', email: 'meera.nair@example.com', priorityOrder: 1, notifySms: true, notifyEmail: true, notifyWhatsapp: true, isPrimary: true, createdAt: daysAgo(8) },
        { id: 6, userId: 2, name: 'Arjun Menon', relationship: 'Partner', phone: '+919820177112', email: 'arjun.m@example.com', priorityOrder: 2, notifySms: true, notifyEmail: true, notifyWhatsapp: true, isPrimary: false, createdAt: daysAgo(7) }
    ],
    alerts: [
        { id: 1, userId: 1, alertCode: 'RAK-2026-1001', severity: 'HIGH', triggerType: 'MANUAL_SOS', status: 'RESOLVED', latitude: 28.5535, longitude: 77.1942, addressSnapshot: 'Hauz Khas Village, New Delhi', message: 'Unfamiliar cab took wrong turn near Deer Park.', batteryLevel: 68, contactsNotified: 3, emailDispatched: false, createdAt: daysAgo(5), resolvedAt: daysAgo(5), resolutionNote: 'Reached hostel safely; police PCR arrived within 6 mins.' },
        { id: 2, userId: 1, alertCode: 'RAK-2026-1002', severity: 'FOLLOWING', triggerType: 'MISSED_CHECKIN', status: 'RESOLVED', latitude: 28.5245, longitude: 77.2066, addressSnapshot: 'Saket Metro Gate 2, New Delhi', message: 'Safe Walk check-in missed by 4 minutes.', batteryLevel: 52, contactsNotified: 3, emailDispatched: false, createdAt: daysAgo(2), resolvedAt: daysAgo(2), resolutionNote: 'Phone battery was on saver mode. Checked in safe.' },
        { id: 3, userId: 2, alertCode: 'RAK-2026-1003', severity: 'CRITICAL', triggerType: 'MANUAL_SOS', status: 'RESPONDING', latitude: 19.0653, longitude: 72.8794, addressSnapshot: 'Kurla Station East, Mumbai', message: 'Requesting urgent escort near station east exit.', batteryLevel: 41, contactsNotified: 2, emailDispatched: false, createdAt: hoursAgo(6), resolvedAt: null, resolutionNote: null },
        { id: 4, userId: 2, alertCode: 'RAK-2026-1004', severity: 'MEDICAL', triggerType: 'SILENT', status: 'RESOLVED', latitude: 19.0510, longitude: 72.8286, addressSnapshot: 'Bandra Reclamation, Mumbai', message: 'Severe dizziness while commuting home.', batteryLevel: 77, contactsNotified: 2, emailDispatched: false, createdAt: daysAgo(4), resolvedAt: daysAgo(4), resolutionNote: 'Family picked up and visited Lilavati Emergency.' },
        { id: 5, userId: 1, alertCode: 'RAK-2026-1005', severity: 'HIGH', triggerType: 'MANUAL_SOS', status: 'FALSE_ALARM', latitude: 28.6315, longitude: 77.2167, addressSnapshot: 'Connaught Place, New Delhi', message: 'Accidental tap while testing Raksha SOS.', batteryLevel: 91, contactsNotified: 3, emailDispatched: false, createdAt: daysAgo(1), resolvedAt: daysAgo(1), resolutionNote: 'Marked as test drill.' }
    ],
    breadcrumbs: [
        { id: 1, userId: 1, alertId: 1, latitude: 28.5494, longitude: 77.2001, accuracyMeters: 14, speedKmh: 28.5, label: 'Trip Start', recordedAt: daysAgo(5) },
        { id: 2, userId: 1, alertId: 1, latitude: 28.5512, longitude: 77.1973, accuracyMeters: 11, speedKmh: 22.0, label: 'Midpoint', recordedAt: daysAgo(5) },
        { id: 3, userId: 1, alertId: 1, latitude: 28.5535, longitude: 77.1942, accuracyMeters: 8, speedKmh: 4.0, label: 'SOS Triggered', recordedAt: daysAgo(5) },
        { id: 4, userId: 2, alertId: 3, latitude: 19.0620, longitude: 72.8760, accuracyMeters: 18, speedKmh: 5.2, label: 'Walking', recordedAt: hoursAgo(6) },
        { id: 5, userId: 2, alertId: 3, latitude: 19.0653, longitude: 72.8794, accuracyMeters: 10, speedKmh: 1.1, label: 'SOS Triggered', recordedAt: hoursAgo(6) }
    ],
    walks: [
        { id: 1, userId: 1, title: 'Evening Metro Commute', startLocation: 'Connaught Place', destination: 'Safdarjung Enclave', startLat: 28.6315, startLng: 77.2167, expectedMinutes: 25, status: 'CHECKED_IN', guardianNotified: false, startedAt: daysAgo(3), checkInDeadline: daysAgo(3), completedAt: daysAgo(3) },
        { id: 2, userId: 1, title: 'Library Return Walk', startLocation: 'IIT Gate', destination: 'SDA Market', startLat: 28.5450, startLng: 77.1926, expectedMinutes: 15, status: 'CHECKED_IN', guardianNotified: false, startedAt: daysAgo(1), checkInDeadline: daysAgo(1), completedAt: daysAgo(1) },
        { id: 3, userId: 1, title: 'Dinner to Home Cab', startLocation: 'Saket Select Citywalk', destination: 'Safdarjung Enclave', startLat: 28.5285, startLng: 77.2190, expectedMinutes: 20, status: 'OVERDUE_ALERTED', guardianNotified: true, startedAt: daysAgo(2), checkInDeadline: daysAgo(2), completedAt: daysAgo(2) },
        { id: 4, userId: 2, title: 'Bandra Prom Walk', startLocation: 'Carter Road', destination: 'Pali Hill', startLat: 19.0625, startLng: 72.8220, expectedMinutes: 15, status: 'CHECKED_IN', guardianNotified: false, startedAt: hoursAgo(12), checkInDeadline: hoursAgo(12), completedAt: hoursAgo(12) }
    ],
    reports: [
        { id: 1, userId: 1, title: 'Streetlights out near Ridge Road bend', category: 'POOR_LIGHTING', severity: 'HIGH', description: 'Five consecutive LED poles are off past 7 PM making the curve pitch dark.', areaName: 'North Campus Ridge', city: 'New Delhi', latitude: 28.6894, longitude: 77.2090, upvotes: 24, verified: true, status: 'OPEN', createdAt: daysAgo(2) },
        { id: 2, userId: 1, title: 'Nehru Place pedestrian subway feels unsafe', category: 'UNSAFE_TRANSIT', severity: 'HIGH', description: 'Frequent loitering and flickering lights inside the underground crossing.', areaName: 'Nehru Place', city: 'New Delhi', latitude: 28.5494, longitude: 77.2519, upvotes: 19, verified: true, status: 'OPEN', createdAt: daysAgo(3) },
        { id: 3, userId: 1, title: 'Well-lit 24x7 kiosk & PCR van at CP Block B', category: 'SAFE_SPOT', severity: 'LOW', description: 'Reliable police van parked near inner circle with bright visibility.', areaName: 'Connaught Place', city: 'New Delhi', latitude: 28.6328, longitude: 77.2197, upvotes: 31, verified: true, status: 'RESOLVED', createdAt: daysAgo(1) },
        { id: 4, userId: 1, title: 'Pack of aggressive stray dogs behind park', category: 'STRAY_HAZARD', severity: 'MEDIUM', description: 'Late-evening walkers near Hauz Khas back lane should take the main road.', areaName: 'Hauz Khas', city: 'New Delhi', latitude: 28.5530, longitude: 77.1955, upvotes: 11, verified: false, status: 'OPEN', createdAt: daysAgo(4) },
        { id: 5, userId: 2, title: 'Dark feeder lane outside Kurla East exit', category: 'POOR_LIGHTING', severity: 'CRITICAL', description: 'Broken floodlight and no CCTV near auto stand after 9:30 PM.', areaName: 'Kurla East', city: 'Mumbai', latitude: 19.0653, longitude: 72.8794, upvotes: 38, verified: true, status: 'OPEN', createdAt: daysAgo(1) },
        { id: 6, userId: 2, title: 'Helpful women safety marshal near Dadar West', category: 'SAFE_SPOT', severity: 'LOW', description: 'Visible helpdesk officers assisting commuters during late rush hours.', areaName: 'Dadar West', city: 'Mumbai', latitude: 19.0268, longitude: 72.8397, upvotes: 27, verified: true, status: 'RESOLVED', createdAt: daysAgo(5) },
        { id: 7, userId: 2, title: 'Verbal harassment reported near bus stop', category: 'HARASSMENT', severity: 'HIGH', description: 'Group loitering near the unlit bus shelter at dusk. Informed local patrol.', areaName: 'Andheri Link Road', city: 'Mumbai', latitude: 19.1197, longitude: 72.8464, upvotes: 15, verified: true, status: 'REVIEWED', createdAt: daysAgo(3) },
        { id: 8, userId: 2, title: 'Phone snatching attempt on scooter', category: 'THEFT', severity: 'HIGH', description: 'Two riders approached pedestrians using phones along the empty lane.', areaName: 'Bandra Reclamation', city: 'Mumbai', latitude: 19.0510, longitude: 72.8286, upvotes: 22, verified: false, status: 'OPEN', createdAt: daysAgo(2) },
        { id: 9, userId: 3, title: 'Silk Board underpass lights non-functional', category: 'POOR_LIGHTING', severity: 'CRITICAL', description: 'Heavy traffic blind spot with unlit pedestrian path underneath the flyover.', areaName: 'Silk Board', city: 'Bengaluru', latitude: 12.9177, longitude: 77.6238, upvotes: 42, verified: true, status: 'OPEN', createdAt: daysAgo(1) },
        { id: 10, userId: 3, title: 'Indiranagar 100ft Rd safe late-night cabs', category: 'SAFE_SPOT', severity: 'LOW', description: 'Active street life, bright lighting, and steady police Hoysala patrol.', areaName: 'Indiranagar', city: 'Bengaluru', latitude: 12.9719, longitude: 77.6412, upvotes: 29, verified: true, status: 'RESOLVED', createdAt: daysAgo(6) },
        { id: 11, userId: 3, title: 'Suspicious unmarked van parked for hours', category: 'SUSPICIOUS_ACTIVITY', severity: 'MEDIUM', description: 'White van idling near empty hostel lane past 11 PM.', areaName: 'Koramangala 4th Block', city: 'Bengaluru', latitude: 12.9352, longitude: 77.6245, upvotes: 9, verified: false, status: 'REVIEWED', createdAt: daysAgo(2) },
        { id: 12, userId: 3, title: 'SHE Teams kiosk active at Banjara Hills', category: 'SAFE_SPOT', severity: 'LOW', description: 'Quick response desk and bright surroundings throughout the evening.', areaName: 'Banjara Hills', city: 'Hyderabad', latitude: 17.4126, longitude: 78.4347, upvotes: 18, verified: true, status: 'RESOLVED', createdAt: daysAgo(4) },
        { id: 13, userId: 3, title: 'Unlit stretch near Secunderabad Gate 2', category: 'UNSAFE_TRANSIT', severity: 'MEDIUM', description: 'Stick to the main prepaid auto booth during late-night train arrivals.', areaName: 'Secunderabad', city: 'Hyderabad', latitude: 17.4344, longitude: 78.5016, upvotes: 14, verified: false, status: 'OPEN', createdAt: daysAgo(3) },
        { id: 14, userId: 3, title: 'FC Road well-lit student corridor', category: 'SAFE_SPOT', severity: 'LOW', description: 'High visibility and regular patrolling near college gates.', areaName: 'Shivajinagar', city: 'Pune', latitude: 18.5240, longitude: 73.8415, upvotes: 21, verified: true, status: 'RESOLVED', createdAt: daysAgo(5) },
        { id: 15, userId: 3, title: 'Chain snatching alert near MI Road side lane', category: 'THEFT', severity: 'HIGH', description: 'Stay cautious in side alleys after shop closing hours.', areaName: 'MI Road', city: 'Jaipur', latitude: 26.9154, longitude: 75.8065, upvotes: 13, verified: true, status: 'OPEN', createdAt: daysAgo(4) },
        { id: 16, userId: 3, title: 'Sector 17 Plaza CCTV & emergency booth', category: 'SAFE_SPOT', severity: 'LOW', description: 'Emergency panic button pillar installed and clearly marked.', areaName: 'Sector 17', city: 'Chandigarh', latitude: 30.7415, longitude: 76.7825, upvotes: 34, verified: true, status: 'RESOLVED', createdAt: daysAgo(2) }
    ],
    reportVotes: [],
    zones: [
        { id: 1, name: 'Connaught Place Inner Circle', city: 'New Delhi', areaType: 'COMMERCIAL', centerLat: 28.6315, centerLng: 77.2167, radiusMeters: 850, safetyScore: 86, riskLevel: 'SAFE', lightingRating: 'Excellent', patrolFrequency: 'High', reportCount: 1, notes: 'Well-lit commercial hub with regular PCR patrol and CCTV coverage.' },
        { id: 2, name: 'Hauz Khas Village Stretch', city: 'New Delhi', areaType: 'MARKET', centerLat: 28.5535, centerLng: 77.1942, radiusMeters: 750, safetyScore: 62, riskLevel: 'CAUTION', lightingRating: 'Dim', patrolFrequency: 'Moderate', reportCount: 4, notes: 'Narrow lanes near parking get crowded after 10 PM. Use main gate.' },
        { id: 3, name: 'Saket Metro Corridor', city: 'New Delhi', areaType: 'TRANSIT', centerLat: 28.5208, centerLng: 77.2015, radiusMeters: 700, safetyScore: 74, riskLevel: 'MODERATE', lightingRating: 'Good', patrolFrequency: 'Moderate', reportCount: 2, notes: 'Busy transit corridor with active CISF & women desk presence nearby.' },
        { id: 4, name: 'North Campus Ridge Road', city: 'New Delhi', areaType: 'CAMPUS', centerLat: 28.6894, centerLng: 77.2090, radiusMeters: 900, safetyScore: 58, riskLevel: 'CAUTION', lightingRating: 'Poor', patrolFrequency: 'Low', reportCount: 5, notes: 'Isolated forested stretch after dusk; avoid walking alone.' },
        { id: 5, name: 'Nehru Place Subway Exit', city: 'New Delhi', areaType: 'COMMERCIAL', centerLat: 28.5494, centerLng: 77.2519, radiusMeters: 600, safetyScore: 66, riskLevel: 'CAUTION', lightingRating: 'Dim', patrolFrequency: 'Moderate', reportCount: 3, notes: 'Use elevated crosswalk after 8 PM rather than the pedestrian subway.' },
        { id: 6, name: 'Bandra West Linking Road', city: 'Mumbai', areaType: 'MARKET', centerLat: 19.0600, centerLng: 72.8350, radiusMeters: 800, safetyScore: 84, riskLevel: 'SAFE', lightingRating: 'Excellent', patrolFrequency: 'High', reportCount: 1, notes: 'High footfall until midnight with bright storefronts and patrolling.' },
        { id: 7, name: 'Colaba Causeway Promenade', city: 'Mumbai', areaType: 'COMMERCIAL', centerLat: 18.9219, centerLng: 72.8318, radiusMeters: 750, safetyScore: 88, riskLevel: 'SAFE', lightingRating: 'Excellent', patrolFrequency: 'High', reportCount: 0, notes: 'Tourist zone with strong police visibility and 24x7 cabs.' },
        { id: 8, name: 'Kurla Station East Approach', city: 'Mumbai', areaType: 'TRANSIT', centerLat: 19.0653, centerLng: 72.8794, radiusMeters: 800, safetyScore: 54, riskLevel: 'CAUTION', lightingRating: 'Poor', patrolFrequency: 'Moderate', reportCount: 5, notes: 'Heavy congestion and dimly lit feeder lanes late at night.' },
        { id: 9, name: 'Indiranagar 100ft Road', city: 'Bengaluru', areaType: 'COMMERCIAL', centerLat: 12.9719, centerLng: 77.6412, radiusMeters: 850, safetyScore: 83, riskLevel: 'SAFE', lightingRating: 'Good', patrolFrequency: 'High', reportCount: 1, notes: 'Active cafés, bright street lamps, and quick police response.' },
        { id: 10, name: 'Koramangala Sony Signal', city: 'Bengaluru', areaType: 'COMMERCIAL', centerLat: 12.9365, centerLng: 77.6285, radiusMeters: 700, safetyScore: 75, riskLevel: 'MODERATE', lightingRating: 'Good', patrolFrequency: 'Moderate', reportCount: 2, notes: 'Moderate crowd density; stay on main road after 11 PM.' },
        { id: 11, name: 'Silk Board Flyover Underpass', city: 'Bengaluru', areaType: 'HIGHWAY', centerLat: 12.9177, centerLng: 77.6238, radiusMeters: 950, safetyScore: 49, riskLevel: 'HIGH_RISK', lightingRating: 'Poor', patrolFrequency: 'Low', reportCount: 6, notes: 'Sparse pedestrian presence and frequent poor lighting complaints.' },
        { id: 12, name: 'Banjara Hills Road 12', city: 'Hyderabad', areaType: 'RESIDENTIAL', centerLat: 17.4126, centerLng: 78.4347, radiusMeters: 900, safetyScore: 89, riskLevel: 'SAFE', lightingRating: 'Excellent', patrolFrequency: 'High', reportCount: 0, notes: 'Safe residential enclave with active SHE Teams coverage.' },
        { id: 13, name: 'Secunderabad Station Gate 2', city: 'Hyderabad', areaType: 'TRANSIT', centerLat: 17.4344, centerLng: 78.5016, radiusMeters: 750, safetyScore: 67, riskLevel: 'CAUTION', lightingRating: 'Dim', patrolFrequency: 'Moderate', reportCount: 3, notes: 'Stay near main prepaid auto counter during late-night arrivals.' },
        { id: 14, name: 'Shivajinagar FC Road', city: 'Pune', areaType: 'CAMPUS', centerLat: 18.5240, centerLng: 73.8415, radiusMeters: 750, safetyScore: 85, riskLevel: 'SAFE', lightingRating: 'Excellent', patrolFrequency: 'High', reportCount: 1, notes: 'Bright student area with reliable public transit and patrols.' },
        { id: 15, name: 'Sector 17 Plaza', city: 'Chandigarh', areaType: 'COMMERCIAL', centerLat: 30.7415, centerLng: 76.7825, radiusMeters: 800, safetyScore: 92, riskLevel: 'SAFE', lightingRating: 'Excellent', patrolFrequency: 'High', reportCount: 0, notes: 'Very well lit, wide walkways, and fast 112 response times.' },
        { id: 16, name: 'MI Road Market Stretch', city: 'Jaipur', areaType: 'MARKET', centerLat: 26.9154, centerLng: 75.8065, radiusMeters: 800, safetyScore: 79, riskLevel: 'MODERATE', lightingRating: 'Good', patrolFrequency: 'Moderate', reportCount: 2, notes: 'Safe during evening market hours; fewer autos after 10:30 PM.' },
        { id: 17, name: 'Park Street Crossing', city: 'Kolkata', areaType: 'COMMERCIAL', centerLat: 22.5515, centerLng: 88.3531, radiusMeters: 800, safetyScore: 84, riskLevel: 'SAFE', lightingRating: 'Excellent', patrolFrequency: 'High', reportCount: 1, notes: 'Well-patrolled central dining district with metro connectivity.' },
        { id: 18, name: 'T. Nagar Pondy Bazaar', city: 'Chennai', areaType: 'MARKET', centerLat: 13.0418, centerLng: 80.2341, radiusMeters: 750, safetyScore: 86, riskLevel: 'SAFE', lightingRating: 'Excellent', patrolFrequency: 'High', reportCount: 1, notes: 'CCTV-monitored pedestrian plaza with women safety kiosks.' }
    ],
    places: [
        { id: 1, name: 'Connaught Place Police Station', type: 'POLICE_STATION', city: 'New Delhi', state: 'Delhi', address: 'Block G, Connaught Place, New Delhi 110001', phone: '011-23415730', alternatePhone: '100', latitude: 28.6328, longitude: 77.2197, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 },
        { id: 2, name: 'Parliament Street Police Station', type: 'POLICE_STATION', city: 'New Delhi', state: 'Delhi', address: 'Sansad Marg, New Delhi 110001', phone: '011-23361001', alternatePhone: '112', latitude: 28.6256, longitude: 77.2144, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.4 },
        { id: 3, name: 'Hauz Khas Police Station', type: 'POLICE_STATION', city: 'New Delhi', state: 'Delhi', address: 'Safdarjung Development Area, New Delhi 110016', phone: '011-26563222', alternatePhone: '100', latitude: 28.5494, longitude: 77.2001, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.2 },
        { id: 4, name: 'Saket All-Women Police Desk', type: 'WOMEN_DESK', city: 'New Delhi', state: 'Delhi', address: 'District Centre, Saket, New Delhi 110017', phone: '011-29561091', alternatePhone: '1091', latitude: 28.5245, longitude: 77.2066, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.6 },
        { id: 5, name: 'AIIMS Emergency Trauma Centre', type: 'HOSPITAL', city: 'New Delhi', state: 'Delhi', address: 'Sri Aurobindo Marg, Ansari Nagar, New Delhi 110029', phone: '011-26588500', alternatePhone: '108', latitude: 28.5672, longitude: 77.2100, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.8 },
        { id: 6, name: 'Safdarjung Hospital Casualty', type: 'HOSPITAL', city: 'New Delhi', state: 'Delhi', address: 'Ring Road, Safdarjung Enclave, New Delhi 110029', phone: '011-26165060', alternatePhone: '108', latitude: 28.5683, longitude: 77.2072, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.4 },
        { id: 7, name: 'Connaught Place Fire Station', type: 'FIRE_STATION', city: 'New Delhi', state: 'Delhi', address: 'Barakhamba Lane, New Delhi 110001', phone: '011-23412222', alternatePhone: '101', latitude: 28.6311, longitude: 77.2248, open24x7: true, hasWomenHelpdesk: false, verified: true, rating: 4.5 },
        { id: 8, name: 'Apollo 24x7 Pharmacy – CP', type: 'PHARMACY_24X7', city: 'New Delhi', state: 'Delhi', address: 'Inner Circle, Block B, Connaught Place', phone: '011-41502424', alternatePhone: '112', latitude: 28.6335, longitude: 77.2212, open24x7: true, hasWomenHelpdesk: false, verified: true, rating: 4.6 },
        { id: 9, name: 'Sakhi One Stop Shelter – Central', type: 'SHELTER', city: 'New Delhi', state: 'Delhi', address: 'LNJP Campus, Jawaharlal Nehru Marg, New Delhi', phone: '011-23231810', alternatePhone: '181', latitude: 28.6382, longitude: 77.2392, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 },
        { id: 10, name: 'Bandra Police Station', type: 'POLICE_STATION', city: 'Mumbai', state: 'Maharashtra', address: 'Hill Road, Bandra West, Mumbai 400050', phone: '022-26423122', alternatePhone: '100', latitude: 19.0544, longitude: 72.8305, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.4 },
        { id: 11, name: 'Colaba Police Station', type: 'POLICE_STATION', city: 'Mumbai', state: 'Maharashtra', address: 'Shahid Bhagat Singh Road, Colaba, Mumbai 400001', phone: '022-22856817', alternatePhone: '112', latitude: 18.9219, longitude: 72.8318, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 },
        { id: 12, name: 'Dadar Women Safety Cell', type: 'WOMEN_DESK', city: 'Mumbai', state: 'Maharashtra', address: 'Shivaji Park, Dadar West, Mumbai 400028', phone: '022-24461091', alternatePhone: '1091', latitude: 19.0268, longitude: 72.8397, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.6 },
        { id: 13, name: 'Lilavati Hospital Emergency', type: 'HOSPITAL', city: 'Mumbai', state: 'Maharashtra', address: 'A-791 Bandra Reclamation, Mumbai 400050', phone: '022-26751000', alternatePhone: '108', latitude: 19.0510, longitude: 72.8286, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.7 },
        { id: 14, name: 'KEM Hospital Casualty', type: 'HOSPITAL', city: 'Mumbai', state: 'Maharashtra', address: 'Acharya Donde Marg, Parel, Mumbai 400012', phone: '022-24107000', alternatePhone: '108', latitude: 19.0028, longitude: 72.8419, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 },
        { id: 15, name: 'Indiranagar Police Station', type: 'POLICE_STATION', city: 'Bengaluru', state: 'Karnataka', address: '12th Main Road, HAL 2nd Stage, Bengaluru 560038', phone: '080-22942544', alternatePhone: '100', latitude: 12.9719, longitude: 77.6412, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 },
        { id: 16, name: 'Koramangala Police Station', type: 'POLICE_STATION', city: 'Bengaluru', state: 'Karnataka', address: '80 Feet Road, Koramangala 4th Block, Bengaluru', phone: '080-22942560', alternatePhone: '112', latitude: 12.9352, longitude: 77.6245, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.3 },
        { id: 17, name: 'Cubbon Park Vanitha Sahayavani', type: 'WOMEN_DESK', city: 'Bengaluru', state: 'Karnataka', address: 'Kasturba Road, Bengaluru 560001', phone: '080-22943225', alternatePhone: '1091', latitude: 12.9763, longitude: 77.5929, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.7 },
        { id: 18, name: 'Manipal Hospital Emergency', type: 'HOSPITAL', city: 'Bengaluru', state: 'Karnataka', address: '98 HAL Old Airport Road, Bengaluru 560017', phone: '080-25024444', alternatePhone: '108', latitude: 12.9592, longitude: 77.6480, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.7 },
        { id: 19, name: 'Victoria Hospital Trauma Care', type: 'HOSPITAL', city: 'Bengaluru', state: 'Karnataka', address: 'Fort Road, KR Market, Bengaluru 560002', phone: '080-26701150', alternatePhone: '108', latitude: 12.9634, longitude: 77.5736, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.3 },
        { id: 20, name: 'Banjara Hills Police Station', type: 'POLICE_STATION', city: 'Hyderabad', state: 'Telangana', address: 'Road No. 12, Banjara Hills, Hyderabad 500034', phone: '040-27853506', alternatePhone: '100', latitude: 17.4126, longitude: 78.4347, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 },
        { id: 21, name: 'SHE Teams Central Desk', type: 'WOMEN_DESK', city: 'Hyderabad', state: 'Telangana', address: 'Basheerbagh Police Commissionerate, Hyderabad', phone: '040-27852412', alternatePhone: '100', latitude: 17.4018, longitude: 78.4762, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.8 },
        { id: 22, name: 'Apollo Hospital Emergency – Jubilee', type: 'HOSPITAL', city: 'Hyderabad', state: 'Telangana', address: 'Film Nagar, Jubilee Hills, Hyderabad 500033', phone: '040-23607777', alternatePhone: '108', latitude: 17.4156, longitude: 78.4131, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.7 },
        { id: 23, name: 'Shivajinagar Police Station', type: 'POLICE_STATION', city: 'Pune', state: 'Maharashtra', address: 'JM Road, Shivajinagar, Pune 411005', phone: '020-25536262', alternatePhone: '100', latitude: 18.5308, longitude: 73.8475, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.4 },
        { id: 24, name: 'Ruby Hall Clinic Casualty', type: 'HOSPITAL', city: 'Pune', state: 'Maharashtra', address: '40 Sassoon Road, Sangamvadi, Pune 411001', phone: '020-66455100', alternatePhone: '108', latitude: 18.5336, longitude: 73.8772, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.6 },
        { id: 25, name: 'MI Road Police Station', type: 'POLICE_STATION', city: 'Jaipur', state: 'Rajasthan', address: 'Mirza Ismail Road, Jaipur 302001', phone: '0141-2372211', alternatePhone: '100', latitude: 26.9154, longitude: 75.8065, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.3 },
        { id: 26, name: 'SMS Hospital Emergency', type: 'HOSPITAL', city: 'Jaipur', state: 'Rajasthan', address: 'JLN Marg, Ashok Nagar, Jaipur 302004', phone: '0141-2518222', alternatePhone: '108', latitude: 26.9045, longitude: 75.8154, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.4 },
        { id: 27, name: 'Sector 17 Police Station', type: 'POLICE_STATION', city: 'Chandigarh', state: 'Chandigarh', address: 'Bank Square, Sector 17, Chandigarh 160017', phone: '0172-2703117', alternatePhone: '112', latitude: 30.7401, longitude: 76.7834, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.6 },
        { id: 28, name: 'PGIMER Emergency Block', type: 'HOSPITAL', city: 'Chandigarh', state: 'Chandigarh', address: 'Sector 12, Chandigarh 160012', phone: '0172-2755555', alternatePhone: '108', latitude: 30.7649, longitude: 76.7750, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.8 },
        { id: 29, name: 'Park Street Police Station', type: 'POLICE_STATION', city: 'Kolkata', state: 'West Bengal', address: '89 Park Street, Kolkata 700016', phone: '033-22296281', alternatePhone: '100', latitude: 22.5515, longitude: 88.3531, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.4 },
        { id: 30, name: 'SSKM Trauma Centre', type: 'HOSPITAL', city: 'Kolkata', state: 'West Bengal', address: '244 AJC Bose Road, Kolkata 700020', phone: '033-22041100', alternatePhone: '108', latitude: 22.5391, longitude: 88.3426, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 },
        { id: 31, name: 'T. Nagar Police Station', type: 'POLICE_STATION', city: 'Chennai', state: 'Tamil Nadu', address: 'North Usman Road, T. Nagar, Chennai 600017', phone: '044-23452500', alternatePhone: '100', latitude: 13.0418, longitude: 80.2341, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 },
        { id: 32, name: 'Apollo Hospital – Greams Road', type: 'HOSPITAL', city: 'Chennai', state: 'Tamil Nadu', address: '21 Greams Lane, Off Greams Road, Chennai 600006', phone: '044-28290200', alternatePhone: '108', latitude: 13.0633, longitude: 80.2518, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.8 },
        { id: 33, name: 'Hazratganj Women Police Station', type: 'WOMEN_DESK', city: 'Lucknow', state: 'Uttar Pradesh', address: 'MG Marg, Hazratganj, Lucknow 226001', phone: '0522-2621090', alternatePhone: '1090', latitude: 26.8505, longitude: 80.9462, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.6 },
        { id: 34, name: 'KGMU Trauma Centre', type: 'HOSPITAL', city: 'Lucknow', state: 'Uttar Pradesh', address: 'Chowk, Lucknow 226003', phone: '0522-2258880', alternatePhone: '108', latitude: 26.8689, longitude: 80.9163, open24x7: true, hasWomenHelpdesk: true, verified: true, rating: 4.5 }
    ],
    helplines: [
        { id: 1, number: '112', title: 'National Emergency', category: 'NATIONAL', description: 'Single pan-India emergency response for police, fire, and ambulance.', stateScope: 'All India', available24x7: true, priorityOrder: 1 },
        { id: 2, number: '1091', title: 'Women Helpline', category: 'WOMEN', description: '24x7 police women helpline for immediate safety assistance.', stateScope: 'All India', available24x7: true, priorityOrder: 2 },
        { id: 3, number: '181', title: 'Women Safety Desk', category: 'WOMEN', description: 'Domestic abuse support, counseling, and One Stop Centre routing.', stateScope: 'All India', available24x7: true, priorityOrder: 3 },
        { id: 4, number: '100', title: 'Police Control Room', category: 'POLICE', description: 'Direct connection to the nearest state police PCR dispatch desk.', stateScope: 'All India', available24x7: true, priorityOrder: 4 },
        { id: 5, number: '108', title: 'Ambulance & Medical', category: 'MEDICAL', description: 'Free emergency ambulance and trauma dispatch service.', stateScope: 'All India', available24x7: true, priorityOrder: 5 },
        { id: 6, number: '102', title: 'Maternal & Patient Ambulance', category: 'MEDICAL', description: 'Emergency hospital transport for pregnant women and infants.', stateScope: 'All India', available24x7: true, priorityOrder: 6 },
        { id: 7, number: '101', title: 'Fire & Rescue', category: 'DISASTER', description: 'Fire brigade and urgent structural rescue operations.', stateScope: 'All India', available24x7: true, priorityOrder: 7 },
        { id: 8, number: '1098', title: 'Childline India', category: 'CHILD', description: '24-hour emergency helpline for children in distress or danger.', stateScope: 'All India', available24x7: true, priorityOrder: 8 },
        { id: 9, number: '1930', title: 'Cyber Crime Helpline', category: 'CYBER', description: 'Report online fraud, harassment, impersonation, and stalking.', stateScope: 'All India', available24x7: true, priorityOrder: 9 },
        { id: 10, number: '139', title: 'Railway Security & RPF', category: 'RAILWAY', description: 'Integrated rail safety, RPF assistance, and medical aid on trains.', stateScope: 'All India', available24x7: true, priorityOrder: 10 },
        { id: 11, number: '14416', title: 'Tele-MANAS Mental Health', category: 'MENTAL_HEALTH', description: 'Free 24x7 government tele-mental health support and crisis line.', stateScope: 'All India', available24x7: true, priorityOrder: 11 },
        { id: 12, number: '14567', title: 'Elder Line (Senior Citizens)', category: 'SENIOR', description: 'Legal, emotional, and safety support for senior citizens.', stateScope: 'All India', available24x7: true, priorityOrder: 12 },
        { id: 13, number: '1073', title: 'Road Accident Emergency', category: 'DISASTER', description: 'National highway patrol and rapid accident response.', stateScope: 'All India', available24x7: true, priorityOrder: 13 },
        { id: 14, number: '1078', title: 'NDMA Disaster Relief', category: 'DISASTER', description: 'National Disaster Management Authority emergency coordination.', stateScope: 'All India', available24x7: true, priorityOrder: 14 },
        { id: 15, number: '1090', title: 'Women Powerline (UP)', category: 'WOMEN', description: 'Dedicated rapid women protection line across Uttar Pradesh.', stateScope: 'Uttar Pradesh', available24x7: true, priorityOrder: 15 },
        { id: 16, number: '7827170170', title: 'NCW WhatsApp Helpline', category: 'WOMEN', description: 'National Commission for Women 24x7 emergency WhatsApp desk.', stateScope: 'All India', available24x7: true, priorityOrder: 16 }
    ],
    logs: [
        { id: 1, userId: 3, category: 'ADMIN', action: 'PLATFORM_READY', details: 'Initialized Raksha v2 platform with 11 logical tables and nationwide directory.', ipAddress: 'vercel', createdAt: hoursAgo(6) },
        { id: 2, userId: 1, category: 'AUTH', action: 'USER_LOGIN', details: 'Logged in from mobile browser.', ipAddress: '103.21.58.12', createdAt: hoursAgo(5) },
        { id: 3, userId: 1, category: 'CONTACT', action: 'CONTACT_ADDED', details: 'Added primary guardian Sunita Sharma (Mother).', ipAddress: '103.21.58.12', createdAt: hoursAgo(4) },
        { id: 4, userId: 1, category: 'SOS', action: 'ALERT_RESOLVED', details: 'Resolved alert RAK-2026-1001 safely with PCR assistance.', ipAddress: '103.21.58.12', createdAt: hoursAgo(3) },
        { id: 5, userId: 2, category: 'SOS', action: 'ALERT_TRIGGERED', details: 'Triggered alert RAK-2026-1003 near Kurla Station East.', ipAddress: '49.36.112.44', createdAt: hoursAgo(2) },
        { id: 6, userId: 1, category: 'REPORT', action: 'REPORT_SUBMITTED', details: 'Submitted poor lighting report at North Campus Ridge.', ipAddress: '103.21.58.12', createdAt: hoursAgo(1) }
    ]
};

function addLog(userId, category, action, details, ip = 'vercel') {
    db.logs.unshift({ id: seq.log++, userId: userId || null, category, action, details, ipAddress: ip, createdAt: new Date().toISOString() });
    if (db.logs.length > 200) db.logs.length = 200;
}

function getAuthUser(req) {
    const h = req.headers.authorization || '';
    if (!h.startsWith('Bearer ')) return null;
    const claims = verifyToken(h.slice(7).trim());
    if (!claims) return null;
    return db.users.find(u => u.email.toLowerCase() === String(claims.sub).toLowerCase()) || null;
}

function requireAuth(req, res, next) {
    const user = getAuthUser(req);
    if (!user) return res.status(401).json({ error: 'Authentication required. Please log in.' });
    req.user = user;
    next();
}

function requireAdmin(req, res, next) {
    const user = getAuthUser(req);
    if (!user) return res.status(401).json({ error: 'Authentication required. Please log in.' });
    if (String(user.role).toUpperCase() !== 'ADMIN') return res.status(403).json({ error: 'Admin privileges required.' });
    req.user = user;
    next();
}

function totalRecords() {
    return db.users.length + db.contacts.length + db.alerts.length + db.breadcrumbs.length +
        db.walks.length + db.reports.length + db.reportVotes.length + db.zones.length +
        db.places.length + db.helplines.length + db.logs.length;
}

// ================= Health =================
app.get('/api', (req, res) => res.json({ status: 'online', message: 'Raksha v2 API Online!' }));
app.get('/api/health', (req, res) => res.json({
    status: 'online',
    service: 'Raksha v2 Serverless API (Vercel)',
    database: 'Connected (11 tables · Java /backend ready)',
    totalRecords: totalRecords(),
    timestamp: new Date().toISOString()
}));

// ================= Auth =================
app.post('/api/auth/signup', (req, res) => {
    const { fullName = '', email = '', password = '', phone = '', bloodGroup = '', city = 'New Delhi' } = req.body || {};
    const cleanEmail = String(email).trim().toLowerCase();
    if (String(fullName).trim().length < 2) return res.status(400).json({ error: 'Full name must be at least 2 characters.' });
    if (!cleanEmail.includes('@') || !cleanEmail.includes('.')) return res.status(400).json({ error: 'Please enter a valid email address.' });
    if (String(password).length < 6) return res.status(400).json({ error: 'Password must be at least 6 characters.' });
    if (db.users.some(u => u.email.toLowerCase() === cleanEmail)) {
        return res.status(409).json({ error: 'An account with this email already exists.' });
    }
    const user = {
        id: seq.user++,
        fullName: String(fullName).trim(),
        email: cleanEmail,
        phone: String(phone || '').trim(),
        passwordHash: hashPassword(String(password)),
        role: 'USER',
        bloodGroup: String(bloodGroup || '').trim(),
        allergies: '',
        medicalNotes: '',
        homeAddress: '',
        city: String(city || 'New Delhi').trim(),
        emergencyPin: '',
        avatarInitials: computeInitials(fullName),
        verified: true,
        createdAt: new Date().toISOString(),
        lastLoginAt: new Date().toISOString()
    };
    db.users.push(user);
    addLog(user.id, 'AUTH', 'USER_SIGNUP', `New account registered: ${user.email}`, req.ip);
    res.json({ token: signToken(user), user: toPublicUser(user) });
});

app.post('/api/auth/login', (req, res) => {
    const { email = '', password = '' } = req.body || {};
    const user = db.users.find(u => u.email.toLowerCase() === String(email).trim().toLowerCase());
    if (!user || !verifyPassword(String(password), user.passwordHash)) {
        return res.status(400).json({ error: 'Invalid email or password.' });
    }
    user.lastLoginAt = new Date().toISOString();
    addLog(user.id, 'AUTH', 'USER_LOGIN', 'Signed in successfully.', req.ip);
    res.json({ token: signToken(user), user: toPublicUser(user) });
});

app.get('/api/auth/me', requireAuth, (req, res) => {
    const u = req.user;
    res.json({
        ...toPublicUser(u),
        stats: {
            contacts: db.contacts.filter(c => c.userId === u.id).length,
            alerts: db.alerts.filter(a => a.userId === u.id).length,
            safeWalks: db.walks.filter(w => w.userId === u.id).length,
            reports: db.reports.filter(r => r.userId === u.id).length
        },
        recentLogs: db.logs.filter(l => l.userId === u.id).slice(0, 30)
    });
});

app.put('/api/auth/profile', requireAuth, (req, res) => {
    const u = req.user;
    const b = req.body || {};
    if (b.fullName && String(b.fullName).trim()) {
        u.fullName = String(b.fullName).trim();
        u.avatarInitials = computeInitials(u.fullName);
    }
    ['phone', 'bloodGroup', 'medicalNotes', 'allergies', 'homeAddress', 'emergencyPin'].forEach(k => {
        if (b[k] !== undefined) u[k] = String(b[k] || '').trim();
    });
    if (b.city && String(b.city).trim()) u.city = String(b.city).trim();
    addLog(u.id, 'AUTH', 'PROFILE_UPDATED', 'Updated emergency medical profile.', req.ip);
    res.json(toPublicUser(u));
});

app.put('/api/auth/change-password', requireAuth, (req, res) => {
    const { currentPassword = '', newPassword = '' } = req.body || {};
    if (!verifyPassword(String(currentPassword), req.user.passwordHash)) {
        return res.status(400).json({ error: 'Current password is incorrect.' });
    }
    if (String(newPassword).length < 6) {
        return res.status(400).json({ error: 'New password must be at least 6 characters.' });
    }
    req.user.passwordHash = hashPassword(String(newPassword));
    addLog(req.user.id, 'AUTH', 'PASSWORD_CHANGED', 'Account password updated.', req.ip);
    res.json({ message: 'Password updated successfully.' });
});

// ================= Dashboard Summary =================
app.get('/api/dashboard/summary', requireAuth, (req, res) => {
    const u = req.user;
    res.json({
        contacts: db.contacts.filter(c => c.userId === u.id).length,
        totalAlerts: db.alerts.filter(a => a.userId === u.id).length,
        activeAlerts: db.alerts.filter(a => a.userId === u.id && a.status === 'ACTIVE').length,
        safeWalks: db.walks.filter(w => w.userId === u.id).length,
        reports: db.reports.filter(r => r.userId === u.id).length,
        breadcrumbs: db.breadcrumbs.filter(b => b.userId === u.id).length,
        hasActiveSafeWalk: db.walks.some(w => w.userId === u.id && w.status === 'ACTIVE'),
        emergencyPlacesCount: db.places.length,
        helplinesCount: db.helplines.length,
        city: u.city
    });
});

// ================= Contacts =================
app.get('/api/contacts', requireAuth, (req, res) => {
    const list = db.contacts
        .filter(c => c.userId === req.user.id)
        .sort((a, b) => (b.isPrimary - a.isPrimary) || (a.priorityOrder - b.priorityOrder));
    res.json(list);
});

app.post('/api/contacts', requireAuth, (req, res) => {
    const { name = '', relationship = 'Guardian', phone = '', email = '', isPrimary } = req.body || {};
    if (!String(name).trim() || !String(phone).trim()) {
        return res.status(400).json({ error: 'Contact name and phone number are required.' });
    }
    const mine = db.contacts.filter(c => c.userId === req.user.id);
    const makePrimary = isPrimary !== undefined ? Boolean(isPrimary) : mine.length === 0;
    if (makePrimary) mine.forEach(c => { c.isPrimary = false; });
    const c = {
        id: seq.contact++,
        userId: req.user.id,
        name: String(name).trim(),
        relationship: String(relationship || 'Guardian').trim(),
        phone: String(phone).trim(),
        email: String(email || '').trim(),
        priorityOrder: mine.length + 1,
        notifySms: true,
        notifyWhatsapp: true,
        notifyEmail: Boolean(email && String(email).includes('@')),
        isPrimary: makePrimary,
        createdAt: new Date().toISOString()
    };
    db.contacts.push(c);
    addLog(req.user.id, 'CONTACT', 'CONTACT_ADDED', `Added guardian: ${c.name}`, req.ip);
    res.json(c);
});

app.patch('/api/contacts/:id/primary', requireAuth, (req, res) => {
    const id = Number(req.params.id);
    const mine = db.contacts.filter(c => c.userId === req.user.id);
    const target = mine.find(c => c.id === id);
    if (!target) return res.status(404).json({ error: 'Contact not found.' });
    mine.forEach(c => { c.isPrimary = c.id === id; });
    res.json(target);
});

app.delete('/api/contacts/:id', requireAuth, (req, res) => {
    const id = Number(req.params.id);
    const idx = db.contacts.findIndex(c => c.id === id && c.userId === req.user.id);
    if (idx === -1) return res.status(404).json({ error: 'Contact not found.' });
    const [removed] = db.contacts.splice(idx, 1);
    addLog(req.user.id, 'CONTACT', 'CONTACT_DELETED', `Removed guardian: ${removed.name}`, req.ip);
    res.json({ deleted: true, id });
});

// ================= SOS & Breadcrumbs =================
function formatAlert(a, includeTrail = false) {
    const u = db.users.find(x => x.id === a.userId);
    const out = {
        ...a,
        userName: u ? u.fullName : 'Guest User',
        userEmail: u ? u.email : ''
    };
    if (includeTrail) {
        out.breadcrumbs = db.breadcrumbs
            .filter(b => b.alertId === a.id)
            .map(b => ({ lat: b.latitude, lng: b.longitude, label: b.label || 'Track', recordedAt: b.recordedAt }));
    }
    return out;
}

app.post('/api/sos', async (req, res) => {
    const user = getAuthUser(req);
    const { latitude, longitude, severity = 'CRITICAL', triggerType = 'MANUAL_SOS', message = '', addressSnapshot = '', batteryLevel = null, contacts: rawContacts } = req.body || {};
    const lat = latitude !== undefined && latitude !== null ? Number(latitude) : null;
    const lng = longitude !== undefined && longitude !== null ? Number(longitude) : null;

    const userContacts = user
        ? db.contacts.filter(c => c.userId === user.id)
        : (Array.isArray(rawContacts) ? rawContacts : []);

    const code = `RAK-${new Date().getFullYear()}-${1000 + db.alerts.length + 1}`;
    const alert = {
        id: seq.alert++,
        userId: user ? user.id : null,
        alertCode: code,
        severity: String(severity || 'CRITICAL').toUpperCase(),
        triggerType: String(triggerType || 'MANUAL_SOS').toUpperCase(),
        status: 'ACTIVE',
        latitude: lat,
        longitude: lng,
        addressSnapshot: addressSnapshot || (lat != null && lng != null ? `${lat.toFixed(4)}, ${lng.toFixed(4)}` : 'GPS Pending'),
        message: message || 'I need immediate help! Please track my live location.',
        batteryLevel,
        contactsNotified: userContacts.length,
        emailDispatched: false,
        createdAt: new Date().toISOString(),
        resolvedAt: null,
        resolutionNote: null
    };

    const mapsUrl = (lat != null && lng != null)
        ? `https://www.google.com/maps/search/?api=1&query=${lat},${lng}`
        : 'https://www.google.com/maps';

    // Dispatch Gmail SMTP if env vars are configured on Vercel
    const emailTargets = userContacts.map(c => c.email || (c.phone && c.phone.includes('@') ? c.phone : '')).filter(e => e && e.includes('@'));
    if (transporter && (emailTargets.length > 0 || myEmail)) {
        try {
            await transporter.sendMail({
                from: `Raksha Safety System <${myEmail}>`,
                to: (emailTargets.length ? emailTargets : [myEmail]).join(', '),
                subject: `🚨 RAKSHA EMERGENCY ALERT [${code}] - ${alert.severity}`,
                html: `<div style="padding:24px;border:3px solid #ef4444;border-radius:12px;font-family:sans-serif;"><h2 style="color:#ef4444;margin:0 0 10px">RAKSHA EMERGENCY ALERT</h2><p><b>Code:</b> ${code} | <b>Severity:</b> ${alert.severity}</p><p>${alert.message}</p><p><a href="${mapsUrl}" style="background:#ef4444;color:#fff;padding:12px 20px;border-radius:8px;text-decoration:none;font-weight:bold;">TRACK LIVE LOCATION</a></p></div>`
            });
            alert.emailDispatched = true;
        } catch {}
    }

    db.alerts.unshift(alert);
    if (lat != null && lng != null) {
        db.breadcrumbs.unshift({
            id: seq.crumb++, userId: alert.userId, alertId: alert.id,
            latitude: lat, longitude: lng, accuracyMeters: 12, speedKmh: 0,
            label: `SOS Triggered (${alert.severity})`, recordedAt: new Date().toISOString()
        });
    }
    addLog(alert.userId, 'SOS', 'ALERT_TRIGGERED', `Alert ${code} [${alert.severity}] triggered via ${alert.triggerType}`, req.ip);

    const waText = encodeURIComponent(`🚨 RAKSHA SOS ALERT (${code})\nSeverity: ${alert.severity}\n${alert.message}\nLive Location: ${mapsUrl}`);
    const whatsappLinks = userContacts
        .filter(c => c.phone && !String(c.phone).includes('@'))
        .map(c => {
            let digits = String(c.phone).replace(/[^0-9]/g, '');
            if (digits.length === 10) digits = '91' + digits;
            return { name: c.name || 'Guardian', phone: c.phone, url: `https://wa.me/${digits}?text=${waText}` };
        });

    res.json({
        ...formatAlert(alert, false),
        mapsUrl,
        whatsappShareUrl: `https://wa.me/?text=${waText}`,
        whatsappLinks
    });
});

app.get('/api/sos/my', requireAuth, (req, res) => {
    const mine = db.alerts.filter(a => a.userId === req.user.id).sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
    res.json(mine.map(a => formatAlert(a, true)));
});

app.patch('/api/sos/:id/resolve', requireAuth, (req, res) => {
    const a = db.alerts.find(x => x.id === Number(req.params.id));
    if (!a) return res.status(404).json({ error: 'Alert not found.' });
    if (a.userId !== req.user.id && req.user.role !== 'ADMIN') return res.status(403).json({ error: 'Access denied.' });
    a.status = String((req.body && req.body.status) || 'RESOLVED').toUpperCase();
    a.resolutionNote = (req.body && req.body.resolutionNote) || 'Marked safe by user.';
    a.resolvedAt = new Date().toISOString();
    addLog(req.user.id, 'SOS', 'ALERT_RESOLVED', `Alert ${a.alertCode} marked ${a.status}`, req.ip);
    res.json(formatAlert(a, true));
});

app.post('/api/location/ping', requireAuth, (req, res) => {
    const { latitude, longitude, label = 'Manual Check-in Ping' } = req.body || {};
    if (latitude == null || longitude == null) return res.status(400).json({ error: 'Latitude and longitude required.' });
    const b = { id: seq.crumb++, userId: req.user.id, alertId: null, latitude: Number(latitude), longitude: Number(longitude), label, recordedAt: new Date().toISOString() };
    db.breadcrumbs.unshift(b);
    res.json(b);
});

app.get('/api/location/history', requireAuth, (req, res) => {
    res.json(db.breadcrumbs.filter(b => b.userId === req.user.id).slice(0, 50).map(b => {
        const a = b.alertId ? db.alerts.find(x => x.id === b.alertId) : null;
        return { ...b, alertCode: a ? a.alertCode : null };
    }));
});

// ================= Safe Walk =================
function checkOverdueForUser(userId) {
    db.walks.filter(w => w.userId === userId && w.status === 'ACTIVE' && new Date(w.checkInDeadline).getTime() < Date.now())
        .forEach(w => escalateWalk(w));
}

function escalateWalk(w) {
    w.status = 'OVERDUE_ALERTED';
    w.guardianNotified = true;
    w.completedAt = new Date().toISOString();
    const code = `RAK-${new Date().getFullYear()}-${1000 + db.alerts.length + 1}`;
    db.alerts.unshift({
        id: seq.alert++, userId: w.userId, alertCode: code, severity: 'HIGH', triggerType: 'MISSED_CHECKIN',
        status: 'ACTIVE', latitude: w.startLat, longitude: w.startLng,
        addressSnapshot: `En route to: ${w.destination || 'Unknown'}`,
        message: `Auto-triggered: Missed Safe Walk check-in for '${w.title}'.`,
        contactsNotified: db.contacts.filter(c => c.userId === w.userId).length,
        emailDispatched: false, createdAt: new Date().toISOString(), resolvedAt: null, resolutionNote: null
    });
    addLog(w.userId, 'SAFE_WALK', 'OVERDUE_AUTO_SOS', `Missed check-in triggered SOS ${code}`, 'scheduler');
}

app.get('/api/safewalk/active', requireAuth, (req, res) => {
    checkOverdueForUser(req.user.id);
    const w = db.walks.find(x => x.userId === req.user.id && x.status === 'ACTIVE');
    if (!w) return res.json({ active: false });
    res.json({ ...w, active: true });
});

app.get('/api/safewalk/history', requireAuth, (req, res) => {
    checkOverdueForUser(req.user.id);
    res.json(db.walks.filter(w => w.userId === req.user.id).sort((a, b) => new Date(b.startedAt) - new Date(a.startedAt)));
});

app.post('/api/safewalk/start', requireAuth, (req, res) => {
    db.walks.filter(w => w.userId === req.user.id && w.status === 'ACTIVE').forEach(w => { w.status = 'CANCELLED'; w.completedAt = new Date().toISOString(); });
    const mins = Math.max(1, Math.min(360, Number(req.body.expectedMinutes) || 20));
    const now = Date.now();
    const w = {
        id: seq.walk++, userId: req.user.id,
        title: String(req.body.title || 'Safe Walk Session').trim(),
        startLocation: String(req.body.startLocation || 'Current Location').trim(),
        destination: String(req.body.destination || 'Home').trim(),
        startLat: req.body.startLat != null ? Number(req.body.startLat) : null,
        startLng: req.body.startLng != null ? Number(req.body.startLng) : null,
        expectedMinutes: mins, status: 'ACTIVE', guardianNotified: false,
        startedAt: new Date(now).toISOString(), checkInDeadline: minsFromNow(mins, now), completedAt: null,
        notes: req.body.notes || ''
    };
    db.walks.unshift(w);
    addLog(req.user.id, 'SAFE_WALK', 'SESSION_STARTED', `Started Safe Walk '${w.title}' (${mins}m)`, req.ip);
    res.json(w);
});

app.post('/api/safewalk/:id/extend', requireAuth, (req, res) => {
    const w = db.walks.find(x => x.id === Number(req.params.id) && x.userId === req.user.id);
    if (!w) return res.status(404).json({ error: 'Session not found.' });
    const add = Math.max(1, Number((req.body && req.body.minutes) || 10));
    w.checkInDeadline = minsFromNow(add, new Date(w.checkInDeadline).getTime());
    w.expectedMinutes += add;
    res.json(w);
});

app.post('/api/safewalk/:id/checkin', requireAuth, (req, res) => {
    const w = db.walks.find(x => x.id === Number(req.params.id) && x.userId === req.user.id);
    if (!w) return res.status(404).json({ error: 'Session not found.' });
    w.status = 'CHECKED_IN';
    w.completedAt = new Date().toISOString();
    addLog(req.user.id, 'SAFE_WALK', 'CHECKED_IN', `Completed Safe Walk safely: ${w.title}`, req.ip);
    res.json(w);
});

app.post('/api/safewalk/:id/cancel', requireAuth, (req, res) => {
    const w = db.walks.find(x => x.id === Number(req.params.id) && x.userId === req.user.id);
    if (!w) return res.status(404).json({ error: 'Session not found.' });
    w.status = 'CANCELLED';
    w.completedAt = new Date().toISOString();
    res.json(w);
});

app.post('/api/safewalk/:id/trigger-overdue', requireAuth, (req, res) => {
    const w = db.walks.find(x => x.id === Number(req.params.id) && x.userId === req.user.id);
    if (!w) return res.status(404).json({ error: 'Session not found.' });
    if (w.status === 'ACTIVE') escalateWalk(w);
    res.json(w);
});

// ================= Reports & Zones =================
app.get('/api/reports', (req, res) => {
    const user = getAuthUser(req);
    const { city, category, severity, status, q } = req.query;
    const ql = String(q || '').toLowerCase();
    const out = db.reports
        .filter(r => !city || city === 'ALL' || r.city.toLowerCase() === String(city).toLowerCase())
        .filter(r => !category || category === 'ALL' || r.category.toLowerCase() === String(category).toLowerCase())
        .filter(r => !severity || severity === 'ALL' || r.severity.toLowerCase() === String(severity).toLowerCase())
        .filter(r => !status || status === 'ALL' || r.status.toLowerCase() === String(status).toLowerCase())
        .filter(r => !ql || `${r.title} ${r.description} ${r.areaName} ${r.city}`.toLowerCase().includes(ql))
        .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
        .map(r => {
            const author = db.users.find(u => u.id === r.userId);
            const voted = user ? db.reportVotes.some(v => v.reportId === r.id && v.userId === user.id) : false;
            return {
                ...r,
                reporterName: author ? author.fullName : 'Community Member',
                voted,
                canDelete: Boolean(user && (r.userId === user.id || user.role === 'ADMIN'))
            };
        });
    res.json(out);
});

app.post('/api/reports', requireAuth, (req, res) => {
    const { title = '', category = 'POOR_LIGHTING', severity = 'MEDIUM', description = '', areaName = 'Local Area', city, latitude, longitude } = req.body || {};
    if (!String(title).trim() || !String(description).trim()) return res.status(400).json({ error: 'Title and description are required.' });
    const r = {
        id: seq.report++, userId: req.user.id,
        title: String(title).trim(), category: String(category).toUpperCase(),
        severity: String(severity).toUpperCase(), description: String(description).trim(),
        areaName: String(areaName).trim(), city: String(city || req.user.city || 'New Delhi').trim(),
        latitude: Number(latitude), longitude: Number(longitude),
        upvotes: 0, verified: false, status: category === 'SAFE_SPOT' ? 'RESOLVED' : 'OPEN',
        createdAt: new Date().toISOString()
    };
    db.reports.unshift(r);
    addLog(req.user.id, 'REPORT', 'REPORT_SUBMITTED', `Submitted ${r.category} report in ${r.city}: ${r.title}`, req.ip);
    res.json({ ...r, reporterName: req.user.fullName, voted: false, canDelete: true });
});

app.post('/api/reports/:id/upvote', requireAuth, (req, res) => {
    const r = db.reports.find(x => x.id === Number(req.params.id));
    if (!r) return res.status(404).json({ error: 'Report not found.' });
    const idx = db.reportVotes.findIndex(v => v.reportId === r.id && v.userId === req.user.id);
    let voted;
    if (idx !== -1) { db.reportVotes.splice(idx, 1); r.upvotes = Math.max(0, r.upvotes - 1); voted = false; }
    else { db.reportVotes.push({ reportId: r.id, userId: req.user.id }); r.upvotes += 1; voted = true; }
    res.json({ id: r.id, upvotes: r.upvotes, voted });
});

app.delete('/api/reports/:id', requireAuth, (req, res) => {
    const id = Number(req.params.id);
    const idx = db.reports.findIndex(x => x.id === id);
    if (idx === -1) return res.status(404).json({ error: 'Report not found.' });
    const r = db.reports[idx];
    if (r.userId !== req.user.id && req.user.role !== 'ADMIN') return res.status(403).json({ error: 'You can only delete your own reports.' });
    db.reports.splice(idx, 1);
    res.json({ deleted: true, id });
});

app.get('/api/zones', (req, res) => {
    const { city } = req.query;
    const out = (!city || city === 'ALL') ? db.zones : db.zones.filter(z => z.city.toLowerCase() === String(city).toLowerCase());
    res.json([...out].sort((a, b) => a.safetyScore - b.safetyScore));
});

app.get('/api/zones/score', (req, res) => {
    const lat = Number(req.query.lat);
    const lng = Number(req.query.lng);
    let nearestZone = null, minD = Infinity;
    for (const z of db.zones) {
        const d = distanceKm(lat, lng, z.centerLat, z.centerLng);
        if (d < minD) { minD = d; nearestZone = z; }
    }
    const base = nearestZone && minD <= 15 ? nearestZone.safetyScore : 78;
    const nearbyOpenReports = db.reports.filter(r => r.category !== 'SAFE_SPOT' && r.status !== 'RESOLVED' && distanceKm(lat, lng, r.latitude, r.longitude) <= 3).length;
    const nearbySafeSpots = db.reports.filter(r => r.category === 'SAFE_SPOT' && distanceKm(lat, lng, r.latitude, r.longitude) <= 3).length;
    const police = db.places.filter(p => p.type === 'POLICE_STATION' || p.type === 'WOMEN_DESK')
        .map(p => ({ p, d: distanceKm(lat, lng, p.latitude, p.longitude) }))
        .sort((a, b) => a.d - b.d)[0];
    const pDist = police ? police.d : 10;
    const pBonus = pDist <= 2 ? 5 : (pDist <= 5 ? 2 : 0);
    const score = Math.max(30, Math.min(98, base - Math.min(18, nearbyOpenReports * 4) + Math.min(8, nearbySafeSpots * 2) + pBonus));
    const riskLevel = score >= 82 ? 'SAFE' : (score >= 68 ? 'MODERATE' : (score >= 52 ? 'CAUTION' : 'HIGH_RISK'));
    const label = riskLevel === 'SAFE' ? 'Secure Area' : (riskLevel === 'MODERATE' ? 'Normal Vigilance' : (riskLevel === 'CAUTION' ? 'Caution Zone' : 'High Risk Area'));
    res.json({
        score, riskLevel, label, nearbyOpenReports, nearbySafeSpots,
        nearestZoneName: nearestZone ? nearestZone.name : 'Monitored Sector',
        nearestZoneCity: nearestZone ? nearestZone.city : '',
        lightingRating: nearestZone && minD <= 15 ? nearestZone.lightingRating : 'Good',
        patrolFrequency: nearestZone && minD <= 15 ? nearestZone.patrolFrequency : 'Moderate',
        nearestPoliceDistanceKm: pDist
    });
});

// ================= Directory & Helplines =================
app.get('/api/helplines', (req, res) => {
    const { category, q } = req.query;
    const ql = String(q || '').toLowerCase();
    res.json(db.helplines
        .filter(h => !category || category === 'ALL' || h.category.toLowerCase() === String(category).toLowerCase())
        .filter(h => !ql || `${h.number} ${h.title} ${h.description}`.toLowerCase().includes(ql))
        .sort((a, b) => a.priorityOrder - b.priorityOrder));
});

app.get('/api/places/cities', (req, res) => {
    res.json([...new Set(db.places.map(p => p.city))].sort());
});

app.get('/api/places/nearest', (req, res) => {
    const lat = Number(req.query.lat);
    const lng = Number(req.query.lng);
    const { type, limit = 5 } = req.query;
    res.json(db.places
        .filter(p => !type || type === 'ALL' || p.type.toLowerCase() === String(type).toLowerCase())
        .map(p => ({ ...p, distanceKm: distanceKm(lat, lng, p.latitude, p.longitude) }))
        .sort((a, b) => a.distanceKm - b.distanceKm)
        .slice(0, Math.max(1, Math.min(50, Number(limit) || 5))));
});

app.get('/api/places', (req, res) => {
    const { type, city, q, lat, lng } = req.query;
    const ql = String(q || '').toLowerCase();
    const hasCoords = lat !== undefined && lng !== undefined;
    const out = db.places
        .filter(p => !type || type === 'ALL' || p.type.toLowerCase() === String(type).toLowerCase())
        .filter(p => !city || city === 'ALL' || p.city.toLowerCase() === String(city).toLowerCase())
        .filter(p => !ql || `${p.name} ${p.city} ${p.address} ${p.state}`.toLowerCase().includes(ql))
        .map(p => hasCoords ? { ...p, distanceKm: distanceKm(Number(lat), Number(lng), p.latitude, p.longitude) } : p);
    if (hasCoords) out.sort((a, b) => a.distanceKm - b.distanceKm);
    res.json(out);
});

// ================= Admin Analytics =================
app.get('/api/admin/analytics', requireAdmin, (req, res) => {
    const alertsByStatus = {};
    db.alerts.forEach(a => { alertsByStatus[a.status] = (alertsByStatus[a.status] || 0) + 1; });
    const reportsByCategory = {};
    db.reports.forEach(r => { reportsByCategory[r.category] = (reportsByCategory[r.category] || 0) + 1; });
    const cityBuckets = {};
    db.zones.forEach(z => { (cityBuckets[z.city] = cityBuckets[z.city] || []).push(z.safetyScore); });
    const citySafetyScores = {};
    Object.entries(cityBuckets).map(([c, arr]) => [c, Math.round(arr.reduce((s, v) => s + v, 0) / arr.length)])
        .sort((a, b) => b[1] - a[1])
        .forEach(([c, s]) => { citySafetyScores[c] = s; });

    const trendLabels = [], trendAlerts = [], trendReports = [];
    for (let i = 6; i >= 0; i--) {
        const d = new Date(Date.now() - i * 86400 * 1000);
        const key = d.toISOString().slice(0, 10);
        trendLabels.push(d.toLocaleDateString('en-IN', { month: 'short', day: '2-digit' }));
        trendAlerts.push(db.alerts.filter(a => String(a.createdAt).startsWith(key)).length);
        trendReports.push(db.reports.filter(r => String(r.createdAt).startsWith(key)).length);
    }

    res.json({
        totalRecords: totalRecords(),
        activeAlerts: db.alerts.filter(a => a.status === 'ACTIVE' || a.status === 'RESPONDING').length,
        openReports: db.reports.filter(r => r.status === 'OPEN').length,
        activeSafeWalks: db.walks.filter(w => w.status === 'ACTIVE').length,
        tableCounts: {
            users: db.users.length,
            emergency_contacts: db.contacts.length,
            sos_alerts: db.alerts.length,
            location_breadcrumbs: db.breadcrumbs.length,
            safe_walk_sessions: db.walks.length,
            safety_reports: db.reports.length,
            report_votes: db.reportVotes.length,
            safety_zones: db.zones.length,
            emergency_places: db.places.length,
            helplines: db.helplines.length,
            activity_logs: db.logs.length
        },
        alertsByStatus,
        reportsByCategory,
        citySafetyScores,
        trend: { labels: trendLabels, alerts: trendAlerts, reports: trendReports }
    });
});

app.get('/api/admin/users', requireAdmin, (req, res) => {
    res.json(db.users.map(u => ({
        ...toPublicUser(u),
        contactsCount: db.contacts.filter(c => c.userId === u.id).length,
        alertsCount: db.alerts.filter(a => a.userId === u.id).length,
        reportsCount: db.reports.filter(r => r.userId === u.id).length
    })));
});

app.patch('/api/admin/users/:id/role', requireAdmin, (req, res) => {
    const u = db.users.find(x => x.id === Number(req.params.id));
    if (!u) return res.status(404).json({ error: 'User not found.' });
    const role = String((req.body && req.body.role) || 'USER').toUpperCase();
    if (role !== 'USER' && role !== 'ADMIN') return res.status(400).json({ error: 'Invalid role.' });
    u.role = role;
    addLog(req.user.id, 'ADMIN', 'ROLE_UPDATED', `Set ${u.email} role to ${role}`, req.ip);
    res.json(toPublicUser(u));
});

app.get('/api/admin/alerts', requireAdmin, (req, res) => {
    res.json(db.alerts.map(a => formatAlert(a, false)));
});

app.patch('/api/admin/alerts/:id/status', requireAdmin, (req, res) => {
    const a = db.alerts.find(x => x.id === Number(req.params.id));
    if (!a) return res.status(404).json({ error: 'Alert not found.' });
    a.status = String((req.body && req.body.status) || 'RESPONDING').toUpperCase();
    if (['RESOLVED', 'FALSE_ALARM'].includes(a.status)) a.resolvedAt = new Date().toISOString();
    addLog(req.user.id, 'ADMIN', 'ALERT_MODERATED', `Alert ${a.alertCode} -> ${a.status}`, req.ip);
    res.json({ id: a.id, status: a.status });
});

app.post('/api/admin/places', requireAdmin, (req, res) => {
    const p = { id: seq.place++, ...req.body, verified: true };
    if (!p.name || !p.city) return res.status(400).json({ error: 'Place name and city are required.' });
    db.places.push(p);
    addLog(req.user.id, 'ADMIN', 'PLACE_ADDED', `Added ${p.type}: ${p.name}`, req.ip);
    res.json(p);
});

app.delete('/api/admin/places/:id', requireAdmin, (req, res) => {
    const id = Number(req.params.id);
    db.places = db.places.filter(p => p.id !== id);
    res.json({ deleted: true, id });
});

app.get('/api/admin/logs', requireAdmin, (req, res) => {
    res.json(db.logs.slice(0, 100).map(l => {
        const u = db.users.find(x => x.id === l.userId);
        return { ...l, userName: u ? u.fullName : 'System' };
    }));
});

// Serve static Raksha v2 frontend for local `node server.js` runs
const staticDir = path.join(__dirname, 'backend', 'src', 'main', 'resources', 'static');
app.use(express.static(staticDir));
app.get('/favicon.ico', (req, res) => res.status(204).end());

if (require.main === module) {
    const PORT = process.env.PORT || 3000;
    app.listen(PORT, () => console.log(`Raksha v2 running on http://localhost:${PORT}`));
}

module.exports = app;