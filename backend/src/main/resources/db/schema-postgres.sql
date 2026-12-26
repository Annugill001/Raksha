-- Raksha Safety Platform - PostgreSQL Production Schema
-- Matches the 11 Spring Data JPA entities managed by Hibernate

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone VARCHAR(30),
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    blood_group VARCHAR(10),
    medical_notes VARCHAR(500),
    allergies VARCHAR(300),
    home_address VARCHAR(300),
    city VARCHAR(80) DEFAULT 'New Delhi',
    emergency_pin VARCHAR(12),
    avatar_initials VARCHAR(4),
    verified BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    last_login_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS emergency_contacts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    relationship VARCHAR(60) DEFAULT 'Guardian',
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(150),
    priority_order INT NOT NULL DEFAULT 1,
    notify_sms BOOLEAN NOT NULL DEFAULT TRUE,
    notify_email BOOLEAN NOT NULL DEFAULT TRUE,
    notify_whatsapp BOOLEAN NOT NULL DEFAULT TRUE,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sos_alerts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    alert_code VARCHAR(32) NOT NULL UNIQUE,
    severity VARCHAR(24) NOT NULL DEFAULT 'CRITICAL',
    trigger_type VARCHAR(24) NOT NULL DEFAULT 'MANUAL_SOS',
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    address_snapshot VARCHAR(300),
    message VARCHAR(500),
    battery_level INT,
    contacts_notified INT NOT NULL DEFAULT 0,
    email_dispatched BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP,
    resolution_note VARCHAR(400)
);

CREATE TABLE IF NOT EXISTS location_breadcrumbs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    alert_id BIGINT REFERENCES sos_alerts(id) ON DELETE CASCADE,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    accuracy_meters DOUBLE PRECISION,
    speed_kmh DOUBLE PRECISION,
    label VARCHAR(120),
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS safe_walk_sessions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(150) NOT NULL,
    start_location VARCHAR(200),
    destination VARCHAR(200),
    start_lat DOUBLE PRECISION,
    start_lng DOUBLE PRECISION,
    dest_lat DOUBLE PRECISION,
    dest_lng DOUBLE PRECISION,
    expected_minutes INT NOT NULL DEFAULT 20,
    check_in_deadline TIMESTAMP NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    guardian_notified BOOLEAN NOT NULL DEFAULT FALSE,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP,
    notes VARCHAR(200)
);

CREATE TABLE IF NOT EXISTS safety_reports (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    title VARCHAR(160) NOT NULL,
    category VARCHAR(40) NOT NULL DEFAULT 'POOR_LIGHTING',
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    description VARCHAR(1000) NOT NULL,
    area_name VARCHAR(150),
    city VARCHAR(80) DEFAULT 'New Delhi',
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    upvotes INT NOT NULL DEFAULT 0,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS report_votes (
    id BIGSERIAL PRIMARY KEY,
    report_id BIGINT NOT NULL REFERENCES safety_reports(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_report_user_vote UNIQUE (report_id, user_id)
);

CREATE TABLE IF NOT EXISTS safety_zones (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(140) NOT NULL,
    city VARCHAR(80) NOT NULL,
    area_type VARCHAR(40) DEFAULT 'COMMERCIAL',
    center_lat DOUBLE PRECISION NOT NULL,
    center_lng DOUBLE PRECISION NOT NULL,
    radius_meters INT NOT NULL DEFAULT 900,
    safety_score INT NOT NULL DEFAULT 80,
    risk_level VARCHAR(20) NOT NULL DEFAULT 'MODERATE',
    lighting_rating VARCHAR(30) DEFAULT 'Good',
    patrol_frequency VARCHAR(30) DEFAULT 'Moderate',
    report_count INT NOT NULL DEFAULT 0,
    notes VARCHAR(400),
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS emergency_places (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    type VARCHAR(32) NOT NULL,
    city VARCHAR(80) NOT NULL,
    state VARCHAR(80),
    address VARCHAR(300),
    phone VARCHAR(40),
    alternate_phone VARCHAR(40),
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    open24x7 BOOLEAN NOT NULL DEFAULT TRUE,
    has_women_helpdesk BOOLEAN NOT NULL DEFAULT FALSE,
    verified BOOLEAN NOT NULL DEFAULT TRUE,
    rating DOUBLE PRECISION DEFAULT 4.4
);

CREATE TABLE IF NOT EXISTS helplines (
    id BIGSERIAL PRIMARY KEY,
    number VARCHAR(20) NOT NULL,
    title VARCHAR(100) NOT NULL,
    category VARCHAR(30) NOT NULL,
    description VARCHAR(280),
    state_scope VARCHAR(80) DEFAULT 'All India',
    available24x7 BOOLEAN NOT NULL DEFAULT TRUE,
    priority_order INT NOT NULL DEFAULT 10
);

CREATE TABLE IF NOT EXISTS activity_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    action VARCHAR(120) NOT NULL,
    category VARCHAR(30) NOT NULL,
    details VARCHAR(400),
    ip_address VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_contacts_user ON emergency_contacts(user_id);
CREATE INDEX IF NOT EXISTS idx_sos_user ON sos_alerts(user_id);
CREATE INDEX IF NOT EXISTS idx_sos_status ON sos_alerts(status);
CREATE INDEX IF NOT EXISTS idx_loc_alert ON location_breadcrumbs(alert_id);
CREATE INDEX IF NOT EXISTS idx_reports_city ON safety_reports(city);
CREATE INDEX IF NOT EXISTS idx_zones_city ON safety_zones(city);
CREATE INDEX IF NOT EXISTS idx_places_type ON emergency_places(type);
CREATE INDEX IF NOT EXISTS idx_logs_created ON activity_logs(created_at);
