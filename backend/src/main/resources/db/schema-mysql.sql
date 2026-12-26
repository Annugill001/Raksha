-- Raksha Safety Platform - MySQL 8 Production Schema
CREATE DATABASE IF NOT EXISTS raksha_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE raksha_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    verified TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME,
    last_login_at DATETIME
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS emergency_contacts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    relationship VARCHAR(60) DEFAULT 'Guardian',
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(150),
    priority_order INT NOT NULL DEFAULT 1,
    notify_sms TINYINT(1) NOT NULL DEFAULT 1,
    notify_email TINYINT(1) NOT NULL DEFAULT 1,
    notify_whatsapp TINYINT(1) NOT NULL DEFAULT 1,
    is_primary TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sos_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    alert_code VARCHAR(32) NOT NULL UNIQUE,
    severity VARCHAR(24) NOT NULL DEFAULT 'CRITICAL',
    trigger_type VARCHAR(24) NOT NULL DEFAULT 'MANUAL_SOS',
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    latitude DOUBLE,
    longitude DOUBLE,
    address_snapshot VARCHAR(300),
    message VARCHAR(500),
    battery_level INT,
    contacts_notified INT NOT NULL DEFAULT 0,
    email_dispatched TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at DATETIME,
    resolution_note VARCHAR(400),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS location_breadcrumbs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    alert_id BIGINT,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    accuracy_meters DOUBLE,
    speed_kmh DOUBLE,
    label VARCHAR(120),
    recorded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (alert_id) REFERENCES sos_alerts(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS safe_walk_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    start_location VARCHAR(200),
    destination VARCHAR(200),
    start_lat DOUBLE,
    start_lng DOUBLE,
    dest_lat DOUBLE,
    dest_lng DOUBLE,
    expected_minutes INT NOT NULL DEFAULT 20,
    check_in_deadline DATETIME NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    guardian_notified TINYINT(1) NOT NULL DEFAULT 0,
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at DATETIME,
    notes VARCHAR(200),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS safety_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    title VARCHAR(160) NOT NULL,
    category VARCHAR(40) NOT NULL DEFAULT 'POOR_LIGHTING',
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    description VARCHAR(1000) NOT NULL,
    area_name VARCHAR(150),
    city VARCHAR(80) DEFAULT 'New Delhi',
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    upvotes INT NOT NULL DEFAULT 0,
    verified TINYINT(1) NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS report_votes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_report_user_vote (report_id, user_id),
    FOREIGN KEY (report_id) REFERENCES safety_reports(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS safety_zones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(140) NOT NULL,
    city VARCHAR(80) NOT NULL,
    area_type VARCHAR(40) DEFAULT 'COMMERCIAL',
    center_lat DOUBLE NOT NULL,
    center_lng DOUBLE NOT NULL,
    radius_meters INT NOT NULL DEFAULT 900,
    safety_score INT NOT NULL DEFAULT 80,
    risk_level VARCHAR(20) NOT NULL DEFAULT 'MODERATE',
    lighting_rating VARCHAR(30) DEFAULT 'Good',
    patrol_frequency VARCHAR(30) DEFAULT 'Moderate',
    report_count INT NOT NULL DEFAULT 0,
    notes VARCHAR(400),
    updated_at DATETIME
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS emergency_places (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    type VARCHAR(32) NOT NULL,
    city VARCHAR(80) NOT NULL,
    state VARCHAR(80),
    address VARCHAR(300),
    phone VARCHAR(40),
    alternate_phone VARCHAR(40),
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    open24x7 TINYINT(1) NOT NULL DEFAULT 1,
    has_women_helpdesk TINYINT(1) NOT NULL DEFAULT 0,
    verified TINYINT(1) NOT NULL DEFAULT 1,
    rating DOUBLE DEFAULT 4.4
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS helplines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    number VARCHAR(20) NOT NULL,
    title VARCHAR(100) NOT NULL,
    category VARCHAR(30) NOT NULL,
    description VARCHAR(280),
    state_scope VARCHAR(80) DEFAULT 'All India',
    available24x7 TINYINT(1) NOT NULL DEFAULT 1,
    priority_order INT NOT NULL DEFAULT 10
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS activity_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    action VARCHAR(120) NOT NULL,
    category VARCHAR(30) NOT NULL,
    details VARCHAR(400),
    ip_address VARCHAR(64),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;
