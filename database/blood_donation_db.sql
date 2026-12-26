-- ====================================================================
-- Blood Donation Management System (BDMS)
-- Database Schema for MySQL / XAMPP
-- Production Database Initialization Script
-- ====================================================================

CREATE DATABASE IF NOT EXISTS `blood_donation_db` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `blood_donation_db`;

-- Drop existing tables if re-initializing
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `donation_history`;
DROP TABLE IF EXISTS `blood_requests`;
DROP TABLE IF EXISTS `donors`;
DROP TABLE IF EXISTS `users`;
SET FOREIGN_KEY_CHECKS = 1;

-- --------------------------------------------------------------------
-- 1. Users Table (Authentication & Access Control)
-- --------------------------------------------------------------------
CREATE TABLE `users` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(50) NOT NULL UNIQUE,
    `password` VARCHAR(100) NOT NULL,
    `full_name` VARCHAR(100) NOT NULL,
    `role` VARCHAR(20) NOT NULL DEFAULT 'Admin',
    `email` VARCHAR(100),
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO `users` (`username`, `password`, `full_name`, `role`, `email`) VALUES
('admin', 'admin123', 'System Administrator', 'Admin', 'admin@bdms.org'),
('volunteer', 'volunteer123', 'Community Volunteer', 'Volunteer', 'volunteer@bdms.org'),
('coordinator', 'coord123', 'Regional Coordinator', 'Admin', 'coordinator@bdms.org');

-- --------------------------------------------------------------------
-- 2. Donors Table (Core Donor Directory)
-- --------------------------------------------------------------------
CREATE TABLE `donors` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `donor_code` VARCHAR(20) NOT NULL UNIQUE,
    `name` VARCHAR(100) NOT NULL,
    `blood_group` VARCHAR(5) NOT NULL,
    `gender` VARCHAR(10) NOT NULL,
    `age` INT NOT NULL,
    `phone` VARCHAR(25) NOT NULL,
    `email` VARCHAR(100),
    `city` VARCHAR(50) NOT NULL,
    `address` VARCHAR(255),
    `last_donation_date` DATE DEFAULT NULL,
    `is_available` BOOLEAN DEFAULT TRUE,
    `medical_notes` TEXT,
    `latitude` DECIMAL(10, 7) DEFAULT 0.0,
    `longitude` DECIMAL(10, 7) DEFAULT 0.0,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_blood_group` (`blood_group`),
    INDEX `idx_city` (`city`),
    INDEX `idx_availability` (`is_available`),
    INDEX `idx_last_donation` (`last_donation_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- --------------------------------------------------------------------
-- 3. Donation History Table (Past Donations & Tracking)
-- --------------------------------------------------------------------
CREATE TABLE `donation_history` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `donor_id` INT NOT NULL,
    `donation_date` DATE NOT NULL,
    `hospital_name` VARCHAR(150),
    `recipient_name` VARCHAR(100),
    `blood_group` VARCHAR(5) NOT NULL,
    `units_donated` INT DEFAULT 1,
    `remarks` VARCHAR(255),
    `recorded_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (`donor_id`) REFERENCES `donors`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- --------------------------------------------------------------------
-- 4. Blood Requests Table (Emergency Requests from Hospitals)
-- --------------------------------------------------------------------
CREATE TABLE `blood_requests` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `patient_name` VARCHAR(100) NOT NULL,
    `blood_group` VARCHAR(5) NOT NULL,
    `units_needed` INT DEFAULT 1,
    `hospital` VARCHAR(150) NOT NULL,
    `city` VARCHAR(50) NOT NULL,
    `contact_phone` VARCHAR(25) NOT NULL,
    `urgency` VARCHAR(20) DEFAULT 'Normal',
    `status` VARCHAR(20) DEFAULT 'Pending',
    `request_date` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- --------------------------------------------------------------------
-- Seed Sample Data (Bangladesh / Khulna Local Context with Coordinates)
-- --------------------------------------------------------------------
INSERT INTO `donors` (`donor_code`, `name`, `blood_group`, `gender`, `age`, `phone`, `email`, `city`, `address`, `last_donation_date`, `is_available`, `medical_notes`, `latitude`, `longitude`) VALUES
('BD-1001', 'Tanvir Hasan', 'O+', 'Male', 24, '01711223344', 'tanvir@gmail.com', 'Khulna', 'Boyra Main Road, Khulna', DATE_SUB(CURDATE(), INTERVAL 140 DAY), 1, 'Regular voluntary donor. Weight 68kg', 22.8375, 89.5401),
('BD-1002', 'Nusrat Jahan', 'A+', 'Female', 22, '01822334455', 'nusrat.jahan@gmail.com', 'Khulna', 'Sonadanga R/A, Road 3, Khulna', DATE_SUB(CURDATE(), INTERVAL 110 DAY), 1, 'Eligible. Hemoglobin 12.8. Weight: 55kg', 22.8182, 89.5398),
('BD-1003', 'Rashedul Karim', 'B+', 'Male', 28, '01933445566', 'rashed@outlook.com', 'Khulna', 'Daulatpur Bazaar, Khulna', DATE_SUB(CURDATE(), INTERVAL 25 DAY), 0, 'Donated recently at KMCH. Waiting period active.', 22.8683, 89.5186),
('BD-1004', 'Sharmin Akter', 'AB+', 'Female', 25, '01744556677', 'sharmin.a@yahoo.com', 'Khulna', 'Khalishpur Housing Estate, Khulna', NULL, 1, 'First time voluntary donor. BP normal.', 22.8524, 89.5342),
('BD-1005', 'Arifur Rahman', 'O-', 'Male', 31, '01555667788', 'arif.o_neg@gmail.com', 'Khulna', 'Gollamari, City Center, Khulna', DATE_SUB(CURDATE(), INTERVAL 105 DAY), 1, 'Universal donor (O-). Available on urgent emergency calls!', 22.8025, 89.5358),
('BD-1006', 'Sadia Islam', 'A-', 'Female', 23, '01666778899', 'sadia.islam@gmail.com', 'Jessore', 'Chowrasta, Jessore Sadar', DATE_SUB(CURDATE(), INTERVAL 45 DAY), 0, 'Recent donation. Safe gap remaining.', 23.1664, 89.2081),
('BD-1007', 'Mahmudul Hasan', 'B-', 'Male', 27, '01777889900', 'mahmud.h@gmail.com', 'Khulna', 'Shibbari More, Khulna', DATE_SUB(CURDATE(), INTERVAL 180 DAY), 1, 'Rare B- donor. Excellent health record.', 22.8211, 89.5539),
('BD-1008', 'Farhana Yeasmin', 'AB-', 'Female', 26, '01888990011', 'farhana.y@gmail.com', 'Dhaka', 'Dhanmondi 27, Dhaka', DATE_SUB(CURDATE(), INTERVAL 125 DAY), 1, 'Rare AB- donor. Ready to travel if needed.', 23.7509, 90.3742),
('BD-1009', 'Kamrul Islam', 'O+', 'Male', 29, '01999001122', 'kamrul.islam@gmail.com', 'Khulna', 'Rupsha Ferry Ghat, Khulna', DATE_SUB(CURDATE(), INTERVAL 30 DAY), 0, 'Donated at City Medical. Waiting 60 days.', 22.7981, 89.5786),
('BD-1010', 'Mehedi Hasan', 'B+', 'Male', 22, '01712345678', 'mehedi.hasan@bdms.org', 'Khulna', 'Central Area, Khulna', DATE_SUB(CURDATE(), INTERVAL 95 DAY), 1, 'Active community voluntary donor.', 22.8150, 89.5500),
('BD-1011', 'Tasmia Sultana', 'A+', 'Female', 21, '01823456789', 'tasmia@gmail.com', 'Khulna', 'Mujgunni Residential Area, Khulna', NULL, 1, 'First time donor. Willing to donate for community drives.', 22.8480, 89.5320),
('BD-1012', 'Zubair Hossain', 'O+', 'Male', 35, '01934567890', 'zubair.h@hotmail.com', 'Dhaka', 'Uttara Sector 10, Dhaka', DATE_SUB(CURDATE(), INTERVAL 210 DAY), 1, 'Frequent voluntary donor. BP 120/80.', 23.8759, 90.3795);

-- Seed Donation History
INSERT INTO `donation_history` (`donor_id`, `donation_date`, `hospital_name`, `recipient_name`, `blood_group`, `units_donated`, `remarks`) VALUES
(1, DATE_SUB(CURDATE(), INTERVAL 140 DAY), 'Khulna Medical College Hospital (KMCH)', 'Abdul Latif', 'O+', 1, 'Emergency surgery case'),
(2, DATE_SUB(CURDATE(), INTERVAL 110 DAY), 'Gazi Medical College Hospital, Khulna', 'Rahima Khatun', 'A+', 1, 'Cesarean delivery support'),
(3, DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'City Medical College, Khulna', 'Selim Reza', 'B+', 1, 'Road traffic accident victim'),
(5, DATE_SUB(CURDATE(), INTERVAL 105 DAY), 'Islami Bank Hospital, Khulna', 'Child Patient (ICU)', 'O-', 1, 'Critical infant transfusion'),
(7, DATE_SUB(CURDATE(), INTERVAL 180 DAY), 'KMCH Blood Bank', 'Fatema Begum', 'B-', 1, 'Thalassemia patient transfusion');

-- Seed Blood Requests
INSERT INTO `blood_requests` (`patient_name`, `blood_group`, `units_needed`, `hospital`, `city`, `contact_phone`, `urgency`, `status`) VALUES
('Kabir Ahmed', 'O-', 2, 'Khulna Medical College Hospital (KMCH)', 'Khulna', '01711002233', 'Critical', 'Pending'),
('Sabrina Sultana', 'A+', 1, 'Gazi Medical Hospital', 'Khulna', '01819556677', 'Urgent', 'Pending'),
('Al-Amin Sheikh', 'B+', 2, 'City Medical Hospital', 'Khulna', '01923889900', 'Normal', 'Pending'),
('Rokeya Begum', 'AB-', 1, 'Dhaka Medical College Hospital', 'Dhaka', '01678123456', 'Critical', 'Fulfilled');
