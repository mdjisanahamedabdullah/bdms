-- BDMS Database Schema
-- Blood Donation Management System
-- Run this script as MySQL root user

CREATE DATABASE IF NOT EXISTS bdms_db 
CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

USE bdms_db;

-- Users table (Admin, Staff, Donors)
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'STAFF', 'DONOR') NOT NULL DEFAULT 'DONOR',
    email VARCHAR(100) UNIQUE,
    full_name VARCHAR(100),
    phone VARCHAR(20),
    is_active BOOLEAN DEFAULT TRUE,
    last_login TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_role (role)
) ENGINE=InnoDB;

-- Donors table (Extended profile for donors)
CREATE TABLE donors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    blood_group ENUM('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-') NOT NULL,
    date_of_birth DATE,
    gender ENUM('MALE', 'FEMALE', 'OTHER'),
    weight_kg DECIMAL(5,2),
    address TEXT,
    city VARCHAR(50),
    district VARCHAR(50),
    division VARCHAR(50),
    emergency_contact_name VARCHAR(100),
    emergency_contact_phone VARCHAR(20),
    last_donation_date DATE,
    total_donations INT DEFAULT 0,
    eligibility_status ENUM('ELIGIBLE', 'TEMPORARY_DEFERRED', 'PERMANENTLY_DEFERRED', 'PENDING_SCREENING') DEFAULT 'PENDING_SCREENING',
    deferral_reason TEXT,
    medical_notes TEXT,
    preferred_contact_method ENUM('SMS', 'EMAIL', 'CALL', 'WHATSAPP') DEFAULT 'SMS',
    is_available BOOLEAN DEFAULT TRUE,
    availability_notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_blood_group (blood_group),
    INDEX idx_city (city),
    INDEX idx_district (district),
    INDEX idx_eligibility (eligibility_status),
    INDEX idx_available (is_available),
    INDEX idx_last_donation (last_donation_date)
) ENGINE=InnoDB;

-- Blood inventory
CREATE TABLE blood_inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    blood_group ENUM('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-') NOT NULL,
    component_type ENUM('WHOLE_BLOOD', 'PACKED_RED_CELLS', 'PLATELETS', 'PLASMA', 'CRYOPRECIPITATE') NOT NULL,
    quantity_ml INT NOT NULL,
    unit_count INT DEFAULT 1,
    collection_date DATE NOT NULL,
    expiry_date DATE NOT NULL,
    donor_id BIGINT,
    status ENUM('AVAILABLE', 'RESERVED', 'ISSUED', 'EXPIRED', 'DISCARDED', 'QUARANTINE') DEFAULT 'AVAILABLE',
    storage_location VARCHAR(100),
    temperature_log JSON,  -- Store temperature readings
    screening_results JSON, -- HIV, Hepatitis, Syphilis, Malaria results
    collected_by BIGINT, -- staff user_id
    processed_by BIGINT, -- staff user_id
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (donor_id) REFERENCES donors(id) ON DELETE SET NULL,
    FOREIGN KEY (collected_by) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (processed_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_blood_group (blood_group),
    INDEX idx_component_type (component_type),
    INDEX idx_status (status),
    INDEX idx_expiry_date (expiry_date),
    INDEX idx_collection_date (collection_date),
    INDEX idx_donor_id (donor_id)
) ENGINE=InnoDB;

-- Donation records
CREATE TABLE donation_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    donation_number VARCHAR(30) NOT NULL UNIQUE,
    donor_id BIGINT NOT NULL,
    blood_group ENUM('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-') NOT NULL,
    component_type ENUM('WHOLE_BLOOD', 'PACKED_RED_CELLS', 'PLATELETS', 'PLASMA', 'CRYOPRECIPITATE') NOT NULL,
    quantity_ml INT NOT NULL,
    donation_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    donation_center VARCHAR(100),
    staff_id BIGINT, -- staff who collected
    pre_donation_bp VARCHAR(20), -- e.g., "120/80"
    pre_donation_hemoglobin DECIMAL(4,1), -- g/dL
    pre_donation_weight DECIMAL(5,2), -- kg
    screening_status ENUM('PENDING', 'PASSED', 'FAILED') DEFAULT 'PENDING',
    screening_results JSON,
    adverse_reaction BOOLEAN DEFAULT FALSE,
    reaction_details TEXT,
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (donor_id) REFERENCES donors(id) ON DELETE CASCADE,
    FOREIGN KEY (staff_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_donor_id (donor_id),
    INDEX idx_donation_date (donation_date),
    INDEX idx_blood_group (blood_group),
    INDEX idx_staff_id (staff_id),
    INDEX idx_donation_number (donation_number)
) ENGINE=InnoDB;

-- Blood requests
CREATE TABLE requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_number VARCHAR(30) NOT NULL UNIQUE,
    patient_name VARCHAR(100) NOT NULL,
    patient_age INT,
    patient_gender ENUM('MALE', 'FEMALE', 'OTHER'),
    blood_group ENUM('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-') NOT NULL,
    component_type ENUM('WHOLE_BLOOD', 'PACKED_RED_CELLS', 'PLATELETS', 'PLASMA', 'CRYOPRECIPITATE') NOT NULL,
    quantity_needed_ml INT NOT NULL,
    urgency_level ENUM('ROUTINE', 'URGENT', 'EMERGENCY', 'CRITICAL') DEFAULT 'ROUTINE',
    diagnosis TEXT,
    hospital_name VARCHAR(150),
    hospital_address TEXT,
    contact_person_name VARCHAR(100),
    contact_person_phone VARCHAR(20),
    contact_person_email VARCHAR(100),
    requesting_doctor VARCHAR(100),
    doctor_phone VARCHAR(20),
    status ENUM('PENDING', 'MATCHED', 'PARTIALLY_FULFILLED', 'FULFILLED', 'CANCELLED', 'EXPIRED') DEFAULT 'PENDING',
    requested_by BIGINT, -- user_id who created request
    assigned_staff BIGINT, -- staff handling the request
    matched_inventory_ids JSON, -- array of blood_inventory ids matched
    quantity_fulfilled_ml INT DEFAULT 0,
    request_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    required_by_date TIMESTAMP,
    fulfilled_date TIMESTAMP NULL,
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (requested_by) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (assigned_staff) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_blood_group (blood_group),
    INDEX idx_component_type (component_type),
    INDEX idx_urgency (urgency_level),
    INDEX idx_status (status),
    INDEX idx_request_date (request_date),
    INDEX idx_required_by (required_by_date),
    INDEX idx_hospital (hospital_name),
    INDEX idx_request_number (request_number)
) ENGINE=InnoDB;

-- Appointments
CREATE TABLE appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    appointment_number VARCHAR(30) NOT NULL UNIQUE,
    donor_id BIGINT NOT NULL,
    appointment_date DATE NOT NULL,
    time_slot_start TIME NOT NULL,
    time_slot_end TIME NOT NULL,
    center_location VARCHAR(150),
    center_address TEXT,
    status ENUM('SCHEDULED', 'CONFIRMED', 'CHECKED_IN', 'COMPLETED', 'CANCELLED', 'NO_SHOW', 'RESCHEDULED') DEFAULT 'SCHEDULED',
    donation_type ENUM('WHOLE_BLOOD', 'PLATELETS', 'PLASMA') DEFAULT 'WHOLE_BLOOD',
    reminder_sent BOOLEAN DEFAULT FALSE,
    reminder_sent_at TIMESTAMP NULL,
    checked_in_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    cancelled_reason TEXT,
    staff_notes TEXT,
    created_by BIGINT, -- user_id who scheduled
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (donor_id) REFERENCES donors(id) ON DELETE CASCADE,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_donor_id (donor_id),
    INDEX idx_appointment_date (appointment_date),
    INDEX idx_status (status),
    INDEX idx_center (center_location),
    INDEX idx_appointment_number (appointment_number)
) ENGINE=InnoDB;

-- Emergency alerts/broadcasts
CREATE TABLE emergency_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    alert_number VARCHAR(30) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    blood_group ENUM('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'),
    component_type ENUM('WHOLE_BLOOD', 'PACKED_RED_CELLS', 'PLATELETS', 'PLASMA', 'CRYOPRECIPITATE'),
    target_location VARCHAR(200), -- city/district
    target_radius_km INT, -- for location-based alerts
    urgency_level ENUM('URGENT', 'EMERGENCY', 'CRITICAL') DEFAULT 'EMERGENCY',
    status ENUM('DRAFT', 'SENT', 'EXPIRED', 'CANCELLED') DEFAULT 'DRAFT',
    sent_channels JSON, -- ['SMS', 'EMAIL', 'PUSH', 'WHATSAPP']
    sent_count INT DEFAULT 0,
    response_count INT DEFAULT 0,
    created_by BIGINT NOT NULL,
    sent_at TIMESTAMP NULL,
    expires_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_blood_group (blood_group),
    INDEX idx_status (status),
    INDEX idx_urgency (urgency_level),
    INDEX idx_created_at (created_at),
    INDEX idx_expires_at (expires_at)
) ENGINE=InnoDB;

-- Notification log
CREATE TABLE notification_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_user_id BIGINT,
    recipient_phone VARCHAR(20),
    recipient_email VARCHAR(100),
    channel ENUM('SMS', 'EMAIL', 'PUSH', 'WHATSAPP') NOT NULL,
    subject VARCHAR(200),
    message TEXT,
    related_entity_type VARCHAR(50), -- 'REQUEST', 'APPOINTMENT', 'ALERT', 'DONATION'
    related_entity_id BIGINT,
    status ENUM('PENDING', 'SENT', 'DELIVERED', 'FAILED', 'BOUNCED') DEFAULT 'PENDING',
    provider_response JSON,
    sent_at TIMESTAMP NULL,
    delivered_at TIMESTAMP NULL,
    failed_reason TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (recipient_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_recipient_user (recipient_user_id),
    INDEX idx_channel (channel),
    INDEX idx_status (status),
    INDEX idx_entity (related_entity_type, related_entity_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB;

-- Audit logs
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50),
    entity_id BIGINT,
    old_values JSON,
    new_values JSON,
    ip_address VARCHAR(45),
    user_agent TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_user_id (user_id),
    INDEX idx_action (action),
    INDEX idx_entity (entity_type, entity_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB;

-- Insert default admin user (password: admin123 - should be changed!)
INSERT INTO users (username, password_hash, role, email, full_name) VALUES 
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVEFDa', 'ADMIN', 'admin@bdms.local', 'System Administrator');

-- Insert default staff user (password: staff123)
INSERT INTO users (username, password_hash, role, email, full_name) VALUES 
('staff', '$2a$10$8K1p/a0dhrxAm7QiTRqUBuYq0B3qKzJxZ6VY2JL.QWERTYUIOPASDFG', 'STAFF', 'staff@bdms.local', 'Blood Bank Staff');

-- Blood group compatibility view
CREATE VIEW blood_compatibility AS
SELECT 
    recipient_bg AS recipient_blood_group,
    donor_bg AS donor_blood_group
FROM (
    SELECT 'O-' AS recipient_bg, 'O-' AS donor_bg UNION ALL
    SELECT 'O+', 'O-' UNION ALL SELECT 'O+', 'O+' UNION ALL
    SELECT 'A-', 'O-' UNION ALL SELECT 'A-', 'A-' UNION ALL
    SELECT 'A+', 'O-' UNION ALL SELECT 'A+', 'O+' UNION ALL SELECT 'A+', 'A-' UNION ALL SELECT 'A+', 'A+' UNION ALL
    SELECT 'B-', 'O-' UNION ALL SELECT 'B-', 'B-' UNION ALL
    SELECT 'B+', 'O-' UNION ALL SELECT 'B+', 'O+' UNION ALL SELECT 'B+', 'B-' UNION ALL SELECT 'B+', 'B+' UNION ALL
    SELECT 'AB-', 'O-' UNION ALL SELECT 'AB-', 'A-' UNION ALL SELECT 'AB-', 'B-' UNION ALL SELECT 'AB-', 'AB-' UNION ALL
    SELECT 'AB+', 'O-' UNION ALL SELECT 'AB+', 'O+' UNION ALL SELECT 'AB+', 'A-' UNION ALL SELECT 'AB+', 'A+' UNION ALL
    SELECT 'AB+', 'B-' UNION ALL SELECT 'AB+', 'B+' UNION ALL SELECT 'AB+', 'AB-' UNION ALL SELECT 'AB+', 'AB+'
) AS compat;

-- View for available blood inventory
CREATE VIEW available_inventory AS
SELECT 
    bi.id,
    bi.blood_group,
    bi.component_type,
    bi.quantity_ml,
    bi.unit_count,
    bi.collection_date,
    bi.expiry_date,
    bi.storage_location,
    DATEDIFF(bi.expiry_date, CURDATE()) AS days_until_expiry,
    d.full_name AS donor_name,
    d.city AS donor_city,
    d.district AS donor_district
FROM blood_inventory bi
LEFT JOIN donors d ON bi.donor_id = d.id
WHERE bi.status = 'AVAILABLE'
AND bi.expiry_date >= CURDATE()
AND bi.quantity_ml > 0;

-- View for pending requests with matching inventory count
CREATE VIEW pending_requests AS
SELECT 
    r.id,
    r.request_number,
    r.patient_name,
    r.blood_group,
    r.component_type,
    r.quantity_needed_ml,
    r.urgency_level,
    r.hospital_name,
    r.status,
    r.request_date,
    r.required_by_date,
    COALESCE((
        SELECT SUM(quantity_ml) 
        FROM blood_inventory bi 
        WHERE bi.blood_group = r.blood_group 
        AND bi.component_type = r.component_type 
        AND bi.status = 'AVAILABLE' 
        AND bi.expiry_date >= CURDATE()
    ), 0) AS available_quantity_ml
FROM requests r
WHERE r.status IN ('PENDING', 'MATCHED', 'PARTIALLY_FULFILLED');

-- Stored procedure to find compatible donors
DELIMITER //

CREATE PROCEDURE FindCompatibleDonors(
    IN p_blood_group ENUM('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'),
    IN p_city VARCHAR(50),
    IN p_limit INT
)
BEGIN
    SELECT 
        d.id,
        d.user_id,
        u.full_name,
        u.phone,
        u.email,
        d.blood_group,
        d.city,
        d.district,
        d.last_donation_date,
        d.total_donations,
        d.eligibility_status,
        d.is_available,
        CASE 
            WHEN d.last_donation_date IS NULL THEN 0
            ELSE DATEDIFF(CURDATE(), d.last_donation_date)
        END AS days_since_last_donation
    FROM donors d
    JOIN users u ON d.user_id = u.id
    JOIN blood_compatibility bc ON bc.donor_blood_group = d.blood_group
    WHERE bc.recipient_blood_group = p_blood_group
    AND d.eligibility_status = 'ELIGIBLE'
    AND d.is_available = TRUE
    AND u.is_active = TRUE
    AND (p_city IS NULL OR d.city = p_city)
    AND (d.last_donation_date IS NULL OR DATEDIFF(CURDATE(), d.last_donation_date) >= 90) -- 3 months gap
    ORDER BY d.last_donation_date ASC NULLS FIRST, d.total_donations DESC
    LIMIT p_limit;
END //

DELIMITER ;

-- Grant permissions (adjust as needed)
-- GRANT SELECT, INSERT, UPDATE, DELETE ON bdms_db.* TO 'bdms_user'@'localhost' IDENTIFIED BY 'secure_password';
-- FLUSH PRIVILEGES;

-- End of BDMS Schema