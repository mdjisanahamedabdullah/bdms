package com.bdms.dao;

import com.bdms.model.BloodGroupCompatibility;
import com.bdms.model.Donor;
import com.bdms.service.LocationService;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Data Access Object for Donor records in MySQL.
 */
public class DonorDAO {

    /**
     * Inserts a new donor into MySQL.
     */
    public boolean insertDonor(Donor donor) {
        if (!donor.hasValidCoordinates()) {
            double[] coords = LocationService.geocodeAddress(donor.getCity(), donor.getAddress());
            donor.setLatitude(coords[0]);
            donor.setLongitude(coords[1]);
        }

        String sql = "INSERT INTO donors (donor_code, name, blood_group, gender, age, phone, email, "
                   + "city, address, last_donation_date, is_available, medical_notes, latitude, longitude) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, donor.getDonorCode());
            pstmt.setString(2, donor.getName());
            pstmt.setString(3, donor.getBloodGroup());
            pstmt.setString(4, donor.getGender());
            pstmt.setInt(5, donor.getAge());
            pstmt.setString(6, donor.getPhone());
            pstmt.setString(7, donor.getEmail());
            pstmt.setString(8, donor.getCity());
            pstmt.setString(9, donor.getAddress());

            if (donor.getLastDonationDate() != null) {
                pstmt.setDate(10, java.sql.Date.valueOf(donor.getLastDonationDate()));
            } else {
                pstmt.setNull(10, Types.DATE);
            }

            pstmt.setBoolean(11, donor.isAvailable());
            pstmt.setString(12, donor.getMedicalNotes());
            pstmt.setDouble(13, donor.getLatitude());
            pstmt.setDouble(14, donor.getLongitude());

            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        donor.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[DonorDAO] Error inserting donor: " + e.getMessage());
        }
        return false;
    }

    /**
     * Updates an existing donor's details.
     */
    public boolean updateDonor(Donor donor) {
        if (!donor.hasValidCoordinates()) {
            double[] coords = LocationService.geocodeAddress(donor.getCity(), donor.getAddress());
            donor.setLatitude(coords[0]);
            donor.setLongitude(coords[1]);
        }

        String sql = "UPDATE donors SET name = ?, blood_group = ?, gender = ?, age = ?, phone = ?, "
                   + "email = ?, city = ?, address = ?, last_donation_date = ?, is_available = ?, "
                   + "medical_notes = ?, latitude = ?, longitude = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, donor.getName());
            pstmt.setString(2, donor.getBloodGroup());
            pstmt.setString(3, donor.getGender());
            pstmt.setInt(4, donor.getAge());
            pstmt.setString(5, donor.getPhone());
            pstmt.setString(6, donor.getEmail());
            pstmt.setString(7, donor.getCity());
            pstmt.setString(8, donor.getAddress());

            if (donor.getLastDonationDate() != null) {
                pstmt.setDate(9, java.sql.Date.valueOf(donor.getLastDonationDate()));
            } else {
                pstmt.setNull(9, Types.DATE);
            }

            pstmt.setBoolean(10, donor.isAvailable());
            pstmt.setString(11, donor.getMedicalNotes());
            pstmt.setDouble(12, donor.getLatitude());
            pstmt.setDouble(13, donor.getLongitude());
            pstmt.setInt(14, donor.getId());

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[DonorDAO] Error updating donor: " + e.getMessage());
        }
        return false;
    }

    /**
     * Deletes a donor by ID.
     */
    public boolean deleteDonor(int id) {
        String sql = "DELETE FROM donors WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[DonorDAO] Error deleting donor: " + e.getMessage());
        }
        return false;
    }

    /**
     * Fetches a single donor by ID.
     */
    public Donor getDonorById(int id) {
        String sql = "SELECT * FROM donors WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToDonor(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DonorDAO] Error fetching donor by ID: " + e.getMessage());
        }
        return null;
    }

    /**
     * Returns all donors ordered by ID descending.
     */
    public List<Donor> getAllDonors() {
        List<Donor> list = new ArrayList<>();
        String sql = "SELECT * FROM donors ORDER BY id DESC";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapRowToDonor(rs));
            }
        } catch (SQLException e) {
            System.err.println("[DonorDAO] Error fetching all donors: " + e.getMessage());
        }
        return list;
    }

    /**
     * Advanced Multi-criteria Search & Filtering.
     * Supports:
     * - Blood Group (e.g. "O+", "All")
     * - City / Location (e.g. "Khulna", "All")
     * - Keyword (searches Name, Phone, Address, Donor Code)
     * - Eligibility Filter ("ALL", "ELIGIBLE", "INELIGIBLE")
     */
    public List<Donor> searchDonors(String bloodGroup, String city, String keyword, String eligibilityFilter) {
        List<Donor> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM donors WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (bloodGroup != null && !bloodGroup.isEmpty() && !bloodGroup.equalsIgnoreCase("ALL")) {
            sql.append(" AND blood_group = ? ");
            params.add(bloodGroup.trim());
        }

        if (city != null && !city.isEmpty() && !city.equalsIgnoreCase("ALL")) {
            sql.append(" AND city = ? ");
            params.add(city.trim());
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = "%" + keyword.trim() + "%";
            sql.append(" AND (name LIKE ? OR phone LIKE ? OR address LIKE ? OR city LIKE ? OR donor_code LIKE ?) ");
            params.add(kw);
            params.add(kw);
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }

        sql.append(" ORDER BY id DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                pstmt.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Donor donor = mapRowToDonor(rs);

                    // Apply in-memory eligibility filter
                    if ("ELIGIBLE".equalsIgnoreCase(eligibilityFilter)) {
                        if (donor.isEligible()) {
                            list.add(donor);
                        }
                    } else if ("INELIGIBLE".equalsIgnoreCase(eligibilityFilter)) {
                        if (!donor.isEligible()) {
                            list.add(donor);
                        }
                    } else {
                        list.add(donor);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[DonorDAO] Error in searchDonors: " + e.getMessage());
        }
        return list;
    }

    /**
     * Returns all unique cities/districts present in the donors table, sorted alphabetically.
     */
    public List<String> getDistinctCities() {
        List<String> cities = new ArrayList<>();
        String sql = "SELECT DISTINCT city FROM donors WHERE city IS NOT NULL AND TRIM(city) != '' ORDER BY city ASC";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String c = rs.getString("city");
                if (c != null && !c.trim().isEmpty() && !cities.contains(c.trim())) {
                    cities.add(c.trim());
                }
            }
        } catch (SQLException e) {
            System.err.println("[DonorDAO] Error fetching distinct cities: " + e.getMessage());
        }
        return cities;
    }

    /**
     * Generates next unique donor code like "BD-1013".
     */
    public String generateNextDonorCode() {
        String sql = "SELECT MAX(id) FROM donors";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                int maxId = rs.getInt(1);
                return String.format("BD-%04d", (maxId + 1));
            }
        } catch (SQLException ignored) {}
        return "BD-1001";
    }

    /**
     * Returns total count of registered donors.
     */
    public int getTotalDonorCount() {
        String sql = "SELECT COUNT(*) FROM donors";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException ignored) {}
        return 0;
    }

    /**
     * Returns count of donors eligible to donate right now.
     */
    public int getEligibleDonorCount() {
        int count = 0;
        List<Donor> all = getAllDonors();
        for (Donor d : all) {
            if (d.isEligible()) count++;
        }
        return count;
    }

    /**
     * Returns count of donors not yet eligible (in waiting period or unavailable).
     */
    public int getIneligibleDonorCount() {
        return Math.max(0, getTotalDonorCount() - getEligibleDonorCount());
    }

    /**
     * Returns distribution map of donors grouped by Blood Group.
     */
    public Map<String, Integer> getBloodGroupDistribution() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String bg : new String[]{"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"}) {
            map.put(bg, 0);
        }
        String sql = "SELECT blood_group, COUNT(*) as cnt FROM donors GROUP BY blood_group";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("blood_group"), rs.getInt("cnt"));
            }
        } catch (SQLException ignored) {}
        return map;
    }

    /**
     * Returns list of all distinct cities currently in the donor database.
     */
    public List<String> getAllDistinctCities() {
        List<String> cities = new ArrayList<>();
        String sql = "SELECT DISTINCT city FROM donors WHERE city IS NOT NULL AND city != '' ORDER BY city ASC";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                cities.add(rs.getString("city"));
            }
        } catch (SQLException ignored) {}
        return cities;
    }

    private Donor mapRowToDonor(ResultSet rs) throws SQLException {
        Donor donor = new Donor();
        donor.setId(rs.getInt("id"));
        donor.setDonorCode(rs.getString("donor_code"));
        donor.setName(rs.getString("name"));
        donor.setBloodGroup(rs.getString("blood_group"));
        donor.setGender(rs.getString("gender"));
        donor.setAge(rs.getInt("age"));
        donor.setPhone(rs.getString("phone"));
        donor.setEmail(rs.getString("email"));
        donor.setCity(rs.getString("city"));
        donor.setAddress(rs.getString("address"));

        java.sql.Date d = rs.getDate("last_donation_date");
        if (d != null) {
            donor.setLastDonationDate(d.toLocalDate());
        } else {
            donor.setLastDonationDate(null);
        }

        donor.setAvailable(rs.getBoolean("is_available"));
        donor.setMedicalNotes(rs.getString("medical_notes"));

        try {
            donor.setLatitude(rs.getDouble("latitude"));
            donor.setLongitude(rs.getDouble("longitude"));
        } catch (SQLException ignored) {
            // In case older query or column wasn't fetched
        }
        return donor;
    }

    /**
     * Finds donors within a given radius (km) of user/target GPS coordinates,
     * matching blood group requirements (exact or compatible), and sorted by closest distance.
     */
    public List<Donor> findNearbyDonors(double userLat, double userLon, double maxRadiusKm,
                                       String targetBloodGroup, boolean includeCompatible,
                                       boolean eligibleOnly) {
        List<Donor> all = getAllDonors();
        List<Donor> inRange = new ArrayList<>();

        List<String> validGroups = new ArrayList<>();
        if (targetBloodGroup != null && !targetBloodGroup.equalsIgnoreCase("Any")
                && !targetBloodGroup.equalsIgnoreCase("All") && !targetBloodGroup.isEmpty()) {
            if (includeCompatible) {
                validGroups = BloodGroupCompatibility.getCompatibleDonorGroups(targetBloodGroup);
            } else {
                validGroups.add(targetBloodGroup.trim().toUpperCase());
            }
        }

        for (Donor d : all) {
            if (!d.isAvailable()) continue;
            if (eligibleOnly && !d.isEligible()) continue;

            if (!validGroups.isEmpty()) {
                if (d.getBloodGroup() == null || !validGroups.contains(d.getBloodGroup().toUpperCase())) {
                    continue;
                }
            }

            // Ensure donor has coordinates
            if (!d.hasValidCoordinates()) {
                double[] coords = LocationService.geocodeAddress(d.getCity(), d.getAddress());
                d.setLatitude(coords[0]);
                d.setLongitude(coords[1]);
                updateDonorCoordinates(d.getId(), coords[0], coords[1]);
            }

            double dist = LocationService.calculateDistanceKm(userLat, userLon, d.getLatitude(), d.getLongitude());
            d.setDistanceKm(dist);

            if (maxRadiusKm <= 0 || (dist >= 0 && dist <= maxRadiusKm)) {
                inRange.add(d);
            }
        }

        // Sort ascending: closest donor first
        inRange.sort(Comparator.comparingDouble(Donor::getDistanceKm));
        return inRange;
    }

    /**
     * Updates GPS coordinates for a specific donor.
     */
    public boolean updateDonorCoordinates(int donorId, double lat, double lon) {
        String sql = "UPDATE donors SET latitude = ?, longitude = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setDouble(1, lat);
            pstmt.setDouble(2, lon);
            pstmt.setInt(3, donorId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[DonorDAO] Error updating donor coordinates: " + e.getMessage());
        }
        return false;
    }
}
