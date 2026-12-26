package com.bdms.dao;

import com.bdms.model.BloodRequest;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Emergency Blood Requests.
 */
public class BloodRequestDAO {

    public boolean insertRequest(BloodRequest req) {
        String sql = "INSERT INTO blood_requests (patient_name, blood_group, units_needed, hospital, city, contact_phone, urgency, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, req.getPatientName());
            pstmt.setString(2, req.getBloodGroup());
            pstmt.setInt(3, req.getUnitsNeeded());
            pstmt.setString(4, req.getHospital());
            pstmt.setString(5, req.getCity());
            pstmt.setString(6, req.getContactPhone());
            pstmt.setString(7, req.getUrgency());
            pstmt.setString(8, req.getStatus());

            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) req.setId(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[BloodRequestDAO] Error inserting request: " + e.getMessage());
        }
        return false;
    }

    public boolean updateStatus(int id, String newStatus) {
        String sql = "UPDATE blood_requests SET status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newStatus);
            pstmt.setInt(2, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[BloodRequestDAO] Error updating request status: " + e.getMessage());
        }
        return false;
    }

    public List<BloodRequest> getAllRequests() {
        List<BloodRequest> list = new ArrayList<>();
        String sql = "SELECT * FROM blood_requests ORDER BY (status = 'Pending') DESC, request_date DESC";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("[BloodRequestDAO] Error fetching requests: " + e.getMessage());
        }
        return list;
    }

    public int getPendingCount() {
        String sql = "SELECT COUNT(*) FROM blood_requests WHERE status = 'Pending'";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException ignored) {}
        return 0;
    }

    private BloodRequest mapRow(ResultSet rs) throws SQLException {
        BloodRequest req = new BloodRequest();
        req.setId(rs.getInt("id"));
        req.setPatientName(rs.getString("patient_name"));
        req.setBloodGroup(rs.getString("blood_group"));
        req.setUnitsNeeded(rs.getInt("units_needed"));
        req.setHospital(rs.getString("hospital"));
        req.setCity(rs.getString("city"));
        req.setContactPhone(rs.getString("contact_phone"));
        req.setUrgency(rs.getString("urgency"));
        req.setStatus(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("request_date");
        if (ts != null) {
            req.setRequestDate(ts.toLocalDateTime());
        }
        return req;
    }
}
