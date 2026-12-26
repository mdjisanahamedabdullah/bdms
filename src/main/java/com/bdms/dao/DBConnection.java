package com.bdms.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Robust Database Connection Manager for XAMPP MySQL.
 * Handles automatic schema initialization, fallback configuration, and live status checking.
 */
public class DBConnection {

    private static String host = "localhost";
    private static int port = 3306;
    private static String dbName = "blood_donation_db";
    private static String user = "root";
    private static String password = "";
    private static String jdbcUrl;
    private static boolean useEmbeddedFallback = false;
    private static boolean schemaChecked = false;

    static {
        loadConfiguration();
    }

    public static void loadConfiguration() {
        Properties props = new Properties();
        boolean loaded = false;

        // 1. Try external db.properties in current directory
        File externalProps = new File("db.properties");
        if (externalProps.exists()) {
            try (FileInputStream fis = new FileInputStream(externalProps)) {
                props.load(fis);
                loaded = true;
            } catch (Exception ignored) {}
        }

        // 2. Fallback to classpath resource
        if (!loaded) {
            try (InputStream is = DBConnection.class.getResourceAsStream("/db.properties")) {
                if (is != null) {
                    props.load(is);
                    loaded = true;
                }
            } catch (Exception ignored) {}
        }

        if (loaded) {
            host = props.getProperty("db.host", host);
            try {
                port = Integer.parseInt(props.getProperty("db.port", String.valueOf(port)));
            } catch (NumberFormatException ignored) {}
            dbName = props.getProperty("db.name", dbName);
            user = props.getProperty("db.user", user);
            password = props.getProperty("db.password", password);
            jdbcUrl = props.getProperty("db.url");
        }

        if (jdbcUrl == null || jdbcUrl.trim().isEmpty()) {
            jdbcUrl = "jdbc:mysql://" + host + ":" + port + "/" + dbName
                    + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&createDatabaseIfNotExist=true&connectTimeout=1500";
        }
    }

    /**
     * Obtains an active connection to MySQL, or automatically falls back to embedded H2 (MySQL mode)
     * so standalone installations run out-of-the-box without XAMPP/MySQL.
     */
    public static Connection getConnection() throws SQLException {
        Connection conn = null;
        if (!useEmbeddedFallback) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                conn = DriverManager.getConnection(jdbcUrl, user, password);
            } catch (Exception mysqlErr) {
                System.out.println("[BDMS] MySQL not reachable (" + mysqlErr.getMessage() + "). Activating zero-setup embedded local database...");
                useEmbeddedFallback = true;
            }
        }

        if (useEmbeddedFallback) {
            try {
                Class.forName("org.h2.Driver");
            } catch (ClassNotFoundException e) {
                throw new SQLException("Embedded H2 Driver not found!", e);
            }
            File bdmsDir = new File(System.getProperty("user.home"), ".bdms");
            if (!bdmsDir.exists()) bdmsDir.mkdirs();
            String h2Path = new File(bdmsDir, "bdms_local").getAbsolutePath().replace("\\", "/");
            String h2Url = "jdbc:h2:file:" + h2Path + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE";
            conn = DriverManager.getConnection(h2Url, "sa", "");
        }

        // Ensure tables exist on first connect
        if (!schemaChecked) {
            ensureSchema(conn);
            schemaChecked = true;
        }

        return conn;
    }

    public static boolean isEmbeddedMode() {
        return useEmbeddedFallback;
    }

    /**
     * Checks if tables exist; if missing, automatically creates them and seeds sample data.
     */
    private static synchronized void ensureSchema(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            boolean donorsExist = false;
            boolean usersExist = false;
            java.sql.DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, "donors", new String[]{"TABLE"})) {
                if (rs.next()) donorsExist = true;
            }
            if (!donorsExist) {
                try (ResultSet rs = meta.getTables(null, null, "DONORS", new String[]{"TABLE"})) {
                    if (rs.next()) donorsExist = true;
                }
            }
            try (ResultSet rs = meta.getTables(null, null, "users", new String[]{"TABLE"})) {
                if (rs.next()) usersExist = true;
            }
            if (!usersExist) {
                try (ResultSet rs = meta.getTables(null, null, "USERS", new String[]{"TABLE"})) {
                    if (rs.next()) usersExist = true;
                }
            }

            if (!donorsExist || !usersExist) {
                System.out.println("[BDMS] Initializing database tables...");
                stmt.execute("CREATE TABLE IF NOT EXISTS users ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "username VARCHAR(50) NOT NULL UNIQUE, "
                        + "password VARCHAR(100) NOT NULL, "
                        + "full_name VARCHAR(100) NOT NULL, "
                        + "role VARCHAR(20) NOT NULL DEFAULT 'Admin', "
                        + "email VARCHAR(100), "
                        + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

                stmt.execute("CREATE TABLE IF NOT EXISTS donors ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "donor_code VARCHAR(20) NOT NULL UNIQUE, "
                        + "name VARCHAR(100) NOT NULL, "
                        + "blood_group VARCHAR(5) NOT NULL, "
                        + "gender VARCHAR(10) NOT NULL, "
                        + "age INT NOT NULL, "
                        + "phone VARCHAR(25) NOT NULL, "
                        + "email VARCHAR(100), "
                        + "city VARCHAR(50) NOT NULL, "
                        + "address VARCHAR(255), "
                        + "last_donation_date DATE DEFAULT NULL, "
                        + "is_available BOOLEAN DEFAULT TRUE, "
                        + "medical_notes TEXT, "
                        + "latitude DECIMAL(10, 7) DEFAULT 0.0, "
                        + "longitude DECIMAL(10, 7) DEFAULT 0.0, "
                        + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP)");

                // Ensure columns exist on already created tables
                try {
                    stmt.execute("ALTER TABLE donors ADD COLUMN latitude DECIMAL(10, 7) DEFAULT 0.0");
                } catch (SQLException ignored) {}
                try {
                    stmt.execute("ALTER TABLE donors ADD COLUMN longitude DECIMAL(10, 7) DEFAULT 0.0");
                } catch (SQLException ignored) {}

                stmt.execute("CREATE TABLE IF NOT EXISTS donation_history ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "donor_id INT NOT NULL, "
                        + "donation_date DATE NOT NULL, "
                        + "hospital_name VARCHAR(150), "
                        + "recipient_name VARCHAR(100), "
                        + "blood_group VARCHAR(5) NOT NULL, "
                        + "units_donated INT DEFAULT 1, "
                        + "remarks VARCHAR(255), "
                        + "recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "FOREIGN KEY (donor_id) REFERENCES donors(id) ON DELETE CASCADE)");

                stmt.execute("CREATE TABLE IF NOT EXISTS blood_requests ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "patient_name VARCHAR(100) NOT NULL, "
                        + "blood_group VARCHAR(5) NOT NULL, "
                        + "units_needed INT DEFAULT 1, "
                        + "hospital VARCHAR(150) NOT NULL, "
                        + "city VARCHAR(50) NOT NULL, "
                        + "contact_phone VARCHAR(25) NOT NULL, "
                        + "urgency VARCHAR(20) DEFAULT 'Normal', "
                        + "status VARCHAR(20) DEFAULT 'Pending', "
                        + "request_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

                // Default users
                stmt.execute("INSERT IGNORE INTO users (username, password, full_name, role, email) VALUES "
                        + "('admin', 'admin123', 'System Administrator', 'Admin', 'admin@bdms.org'), "
                        + "('volunteer', 'volunteer123', 'Community Volunteer', 'Volunteer', 'volunteer@bdms.org'), "
                        + "('coordinator', 'coord123', 'Regional Coordinator', 'Admin', 'coordinator@bdms.org')");

                // Sample Donors with GPS coordinates across Khulna neighborhoods and major cities
                java.time.LocalDate today = java.time.LocalDate.now();
                String d140 = today.minusDays(140).toString();
                String d110 = today.minusDays(110).toString();
                String d25  = today.minusDays(25).toString();
                String d105 = today.minusDays(105).toString();
                String d45  = today.minusDays(45).toString();
                String d180 = today.minusDays(180).toString();
                String d125 = today.minusDays(125).toString();
                String d30  = today.minusDays(30).toString();
                String d95  = today.minusDays(95).toString();
                String d210 = today.minusDays(210).toString();

                stmt.execute("INSERT IGNORE INTO donors (donor_code, name, blood_group, gender, age, phone, email, city, address, last_donation_date, is_available, medical_notes, latitude, longitude) VALUES "
                        + "('BD-1001', 'Tanvir Hasan', 'O+', 'Male', 24, '01711223344', 'tanvir@gmail.com', 'Khulna', 'Boyra Main Road, Khulna', '" + d140 + "', 1, 'Regular voluntary donor. Weight 68kg', 22.8375, 89.5401), "
                        + "('BD-1002', 'Nusrat Jahan', 'A+', 'Female', 22, '01822334455', 'nusrat.jahan@gmail.com', 'Khulna', 'Sonadanga R/A, Road 3, Khulna', '" + d110 + "', 1, 'Eligible. Hemoglobin 12.8', 22.8182, 89.5398), "
                        + "('BD-1003', 'Rashedul Karim', 'B+', 'Male', 28, '01933445566', 'rashed@outlook.com', 'Khulna', 'Daulatpur Bazaar, Khulna', '" + d25 + "', 0, 'Donated recently at KMCH. Safe gap active', 22.8683, 89.5186), "
                        + "('BD-1004', 'Sharmin Akter', 'AB+', 'Female', 25, '01744556677', 'sharmin.a@yahoo.com', 'Khulna', 'Khalishpur Housing Estate, Khulna', NULL, 1, 'First time voluntary donor', 22.8524, 89.5342), "
                        + "('BD-1005', 'Arifur Rahman', 'O-', 'Male', 31, '01555667788', 'arif.o_neg@gmail.com', 'Khulna', 'Gollamari, City Center', '" + d105 + "', 1, 'Universal donor (O-). Available on calls!', 22.8025, 89.5358), "
                        + "('BD-1006', 'Sadia Islam', 'A-', 'Female', 23, '01666778899', 'sadia.islam@gmail.com', 'Jessore', 'Chowrasta, Jessore Sadar', '" + d45 + "', 0, 'Recent donation. Safe gap remaining.', 23.1664, 89.2081), "
                        + "('BD-1007', 'Mahmudul Hasan', 'B-', 'Male', 27, '01777889900', 'mahmud.h@gmail.com', 'Khulna', 'Shibbari More, Khulna', '" + d180 + "', 1, 'Rare B- donor. Excellent health record.', 22.8211, 89.5539), "
                        + "('BD-1008', 'Farhana Yeasmin', 'AB-', 'Female', 26, '01888990011', 'farhana.y@gmail.com', 'Dhaka', 'Dhanmondi 27, Dhaka', '" + d125 + "', 1, 'Rare AB- donor.', 23.7509, 90.3742), "
                        + "('BD-1009', 'Kamrul Islam', 'O+', 'Male', 29, '01999001122', 'kamrul.islam@gmail.com', 'Khulna', 'Rupsha Ferry Ghat, Khulna', '" + d30 + "', 0, 'Donated at City Medical.', 22.7981, 89.5786), "
                        + "('BD-1010', 'Mehedi Hasan', 'B+', 'Male', 22, '01712345678', 'mehedi.hasan@bdms.org', 'Khulna', 'Central Area, Khulna', '" + d95 + "', 1, 'Active community voluntary donor.', 22.8150, 89.5500), "
                        + "('BD-1011', 'Tasmia Sultana', 'A+', 'Female', 21, '01823456789', 'tasmia@gmail.com', 'Khulna', 'Mujgunni R/A, Khulna', NULL, 1, 'First time donor.', 22.8480, 89.5320), "
                        + "('BD-1012', 'Zubair Hossain', 'O+', 'Male', 35, '01934567890', 'zubair.h@hotmail.com', 'Dhaka', 'Uttara Sector 10, Dhaka', '" + d210 + "', 1, 'Frequent voluntary donor.', 23.8759, 90.3795)");

                System.out.println("[BDMS] Database tables initialized successfully.");
            }

            // Always ensure donor_serology table exists (for AI Serological Cross-Matcher)
            try {
                stmt.execute("CREATE TABLE IF NOT EXISTS donor_serology ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "donor_id INT NOT NULL UNIQUE, "
                        + "antigens VARCHAR(255) NOT NULL, "
                        + "antibodies VARCHAR(255) DEFAULT '', "
                        + "rh_phenotype VARCHAR(50) DEFAULT 'CcDe', "
                        + "kell_status VARCHAR(30) DEFAULT 'K- (Kell Negative)', "
                        + "duffy_status VARCHAR(30) DEFAULT 'Fya+ Fyb+', "
                        + "kidd_status VARCHAR(30) DEFAULT 'Jka+ Jkb+', "
                        + "coombs_dat VARCHAR(30) DEFAULT 'Negative', "
                        + "tti_status VARCHAR(50) DEFAULT 'Non-Reactive (Safe)', "
                        + "tested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                        + "FOREIGN KEY (donor_id) REFERENCES donors(id) ON DELETE CASCADE)");
            } catch (SQLException ignored) {}

            // Always ensure latitude and longitude columns exist on already created tables
            try {
                stmt.execute("ALTER TABLE donors ADD COLUMN latitude DECIMAL(10, 7) DEFAULT 0.0");
            } catch (SQLException ignored) {}
            try {
                stmt.execute("ALTER TABLE donors ADD COLUMN longitude DECIMAL(10, 7) DEFAULT 0.0");
            } catch (SQLException ignored) {}

            // Auto-geocode any existing records with 0 coordinates
            try {
                stmt.execute("UPDATE donors SET latitude = 22.8375, longitude = 89.5401 WHERE (latitude = 0.0 OR latitude IS NULL) AND (address LIKE '%Boyra%' OR city = 'Khulna')");
                stmt.execute("UPDATE donors SET latitude = 23.1664, longitude = 89.2081 WHERE (latitude = 0.0 OR latitude IS NULL) AND city LIKE '%Jessore%'");
                stmt.execute("UPDATE donors SET latitude = 23.8103, longitude = 90.4125 WHERE (latitude = 0.0 OR latitude IS NULL) AND city LIKE '%Dhaka%'");
            } catch (SQLException ignored) {}

            // Auto-seed nationwide donors if database has fewer than 25 records
            try {
                ResultSet rsCnt = stmt.executeQuery("SELECT COUNT(*) FROM donors");
                if (rsCnt.next() && rsCnt.getInt(1) < 25) {
                    java.io.InputStream seedIs = DBConnection.class.getResourceAsStream("/database/nationwide_donors_seed.sql");
                    if (seedIs == null) {
                        java.io.File seedFile = new java.io.File("database/nationwide_donors_seed.sql");
                        if (!seedFile.exists()) seedFile = new java.io.File("H:/BloodDonationManagementSystem/database/nationwide_donors_seed.sql");
                        if (seedFile.exists()) seedIs = new java.io.FileInputStream(seedFile);
                    }
                    if (seedIs != null) {
                        try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(seedIs, java.nio.charset.StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) {
                                String trimmed = line.trim();
                                if (trimmed.startsWith("INSERT INTO donors")) {
                                    if (useEmbeddedFallback) {
                                        trimmed = trimmed.replace("INSERT INTO donors", "INSERT IGNORE INTO donors");
                                        int onDupIdx = trimmed.indexOf(" ON DUPLICATE KEY UPDATE");
                                        if (onDupIdx > 0) {
                                            trimmed = trimmed.substring(0, onDupIdx) + ";";
                                        }
                                        java.util.regex.Matcher m = java.util.regex.Pattern
                                                .compile("DATE_SUB\\(CURDATE\\(\\),\\s*INTERVAL\\s+(\\d+)\\s+DAY\\)")
                                                .matcher(trimmed);
                                        StringBuffer sb = new StringBuffer();
                                        java.time.LocalDate nowDate = java.time.LocalDate.now();
                                        while (m.find()) {
                                            int days = Integer.parseInt(m.group(1));
                                            m.appendReplacement(sb, "'" + nowDate.minusDays(days).toString() + "'");
                                        }
                                        m.appendTail(sb);
                                        trimmed = sb.toString();
                                    }
                                    try { stmt.execute(trimmed); } catch (Exception ignored) {}
                                }
                            }
                            System.out.println("[BDMS] Nationwide donors auto-seeded successfully.");
                        }
                    }
                }
            } catch (Exception ignored) {}
        } catch (SQLException e) {
            System.err.println("[BDMS] Error ensuring database schema: " + e.getMessage());
        }
    }

    /**
     * Tests connectivity to MySQL server and returns test result details.
     */
    public static ConnectionTestResult testConnection() {
        long start = System.currentTimeMillis();
        try (Connection conn = getConnection()) {
            long latency = System.currentTimeMillis() - start;
            if (useEmbeddedFallback) {
                return new ConnectionTestResult(true, "Local Embedded DB Ready", latency);
            }
            return new ConnectionTestResult(true, "MySQL Connected", latency);
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            return new ConnectionTestResult(false, "Connection Failed: " + e.getMessage(), latency);
        }
    }

    // --- Connection Test Result Holder ---
    public static class ConnectionTestResult {
        public final boolean success;
        public final String message;
        public final long latencyMs;

        public ConnectionTestResult(boolean success, String message, long latencyMs) {
            this.success = success;
            this.message = message;
            this.latencyMs = latencyMs;
        }
    }

    // Getters for display
    public static String getHost() { return host; }
    public static int getPort() { return port; }
    public static String getDbName() { return dbName; }
    public static String getUser() { return user; }
    public static String getJdbcUrl() { return jdbcUrl; }
}
