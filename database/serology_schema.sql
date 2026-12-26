-- ====================================================================
-- BDMS: Serological Antigen & Antibody Extension Schema
-- Adds deep serological cross-matching profile for voluntary blood donors
-- ====================================================================

USE `blood_donation_db`;

CREATE TABLE IF NOT EXISTS `donor_serology` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `donor_id` INT NOT NULL UNIQUE,
    `antigens` VARCHAR(255) NOT NULL COMMENT 'Comma separated RBC antigens e.g. A,D,C,e,k,Fya,Jka',
    `antibodies` VARCHAR(255) DEFAULT '' COMMENT 'Plasma isohemagglutinins and alloantibodies',
    `rh_phenotype` VARCHAR(50) DEFAULT 'CcDe' COMMENT 'Extended Rh phenotype',
    `kell_status` VARCHAR(30) DEFAULT 'K- (Kell Negative)' COMMENT 'Kell antigen status',
    `duffy_status` VARCHAR(30) DEFAULT 'Fya+ Fyb+' COMMENT 'Duffy blood group status',
    `kidd_status` VARCHAR(30) DEFAULT 'Jka+ Jkb+' COMMENT 'Kidd blood group status',
    `coombs_dat` VARCHAR(30) DEFAULT 'Negative' COMMENT 'Direct Antiglobulin Test',
    `tti_status` VARCHAR(50) DEFAULT 'Non-Reactive (Safe)' COMMENT 'Transfusion-Transmissible Infections',
    `tested_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT `fk_donor_serology` FOREIGN KEY (`donor_id`) REFERENCES `donors`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Populate serology records for all existing donors based on their ABO/Rh blood groups
INSERT INTO `donor_serology` (`donor_id`, `antigens`, `antibodies`, `rh_phenotype`, `kell_status`, `duffy_status`, `kidd_status`, `coombs_dat`, `tti_status`)
SELECT 
    d.id,
    CONCAT_WS(',',
        CASE 
            WHEN d.blood_group LIKE 'A%' AND d.blood_group NOT LIKE 'AB%' THEN 'A'
            WHEN d.blood_group LIKE 'B%' THEN 'B'
            WHEN d.blood_group LIKE 'AB%' THEN 'A,B'
            ELSE NULL 
        END,
        CASE WHEN d.blood_group LIKE '%+' THEN 'D' ELSE NULL END,
        CASE WHEN MOD(d.id, 3) = 0 THEN 'C,e,k,Fya,Jka' 
             WHEN MOD(d.id, 3) = 1 THEN 'c,E,e,k,Fyb,Jkb'
             ELSE 'C,c,e,k,Fya,Fyb,Jka' END,
        CASE WHEN MOD(d.id, 11) = 0 THEN 'K' ELSE NULL END -- ~9% Kell positive
    ) AS antigens,
    CASE 
        WHEN d.blood_group LIKE 'A%' AND d.blood_group NOT LIKE 'AB%' THEN 'Anti-B'
        WHEN d.blood_group LIKE 'B%' THEN 'Anti-A'
        WHEN d.blood_group LIKE 'O%' THEN 'Anti-A,Anti-B'
        ELSE '' 
    END AS antibodies,
    CASE 
        WHEN d.blood_group LIKE '%+' AND MOD(d.id, 2) = 0 THEN 'R1r (CDe/ce)'
        WHEN d.blood_group LIKE '%+' AND MOD(d.id, 2) = 1 THEN 'R1R2 (CDe/cDE)'
        ELSE 'rr (ce/ce)' 
    END AS rh_phenotype,
    CASE WHEN MOD(d.id, 11) = 0 THEN 'K+ (Kell Positive)' ELSE 'K- (Kell Negative)' END AS kell_status,
    CASE WHEN MOD(d.id, 2) = 0 THEN 'Fya+ Fyb+' ELSE 'Fya+ Fyb-' END AS duffy_status,
    CASE WHEN MOD(d.id, 2) = 0 THEN 'Jka+ Jkb+' ELSE 'Jka+ Jkb-' END AS kidd_status,
    'Negative' AS coombs_dat,
    CASE WHEN d.id = 999999 THEN 'Reactive (HBsAg)' ELSE 'Non-Reactive (Safe)' END AS tti_status
FROM `donors` d
ON DUPLICATE KEY UPDATE 
    antigens = VALUES(antigens),
    antibodies = VALUES(antibodies),
    rh_phenotype = VALUES(rh_phenotype),
    kell_status = VALUES(kell_status),
    duffy_status = VALUES(duffy_status),
    kidd_status = VALUES(kidd_status);
