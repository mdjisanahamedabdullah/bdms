package com.bdms.dao;

import com.bdms.model.DonationRecord;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for recording and tracking donations.
 */
public class DonationRecordDAO {

    /**
     * Records a new blood donation and updates the donor's last_donation_date in MySQL.
     */
    public boolean recordDonation(DonationRecord rec) {
        String insertSql = "INSERT INTO donation_history (donor_id, donation_date, hospital_name, recipient_name, blood_group, units_donated, remarks) "
                         + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String updateDonorSql = "UPDATE donors SET last_donation_date = ?, is_available = FALSE WHERE id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Transactional consistency

            try (PreparedStatement pstmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setInt(1, rec.getDonorId());
                pstmt.setDate(2, java.sql.Date.valueOf(rec.getDonationDate()));
                pstmt.setString(3, rec.getHospitalName());
                pstmt.setString(4, rec.getRecipientName());
                pstmt.setString(5, rec.getBloodGroup());
                pstmt.setInt(6, rec.getUnitsDonated());
                pstmt.setString(7, rec.getRemarks());

                pstmt.executeUpdate();
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        rec.setId(rs.getInt(1));
                    }
                }
            }

            try (PreparedStatement updateStmt = conn.prepareStatement(updateDonorSql)) {
                updateStmt.setDate(1, java.sql.Date.valueOf(rec.getDonationDate()));
                updateStmt.setInt(2, rec.getDonorId());
                updateStmt.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            System.err.println("[DonationRecordDAO] Error recording donation: " + e.getMessage());
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
        return false;
    }

    /**
     * Retrieves all recorded donations ordered by donation date descending.
     */
    public List<DonationRecord> getAllRecords() {
        List<DonationRecord> list = new ArrayList<>();
        String sql = "SELECT dh.*, d.name as donor_name "
                   + "FROM donation_history dh "
                   + "JOIN donors d ON dh.donor_id = d.id "
                   + "ORDER BY dh.donation_date DESC, dh.id DESC";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                DonationRecord r = new DonationRecord();
                r.setId(rs.getInt("id"));
                r.setDonorId(rs.getInt("donor_id"));
                r.setDonorName(rs.getString("donor_name"));
                r.setBloodGroup(rs.getString("blood_group"));
                r.setDonationDate(rs.getDate("donation_date").toLocalDate());
                r.setHospitalName(rs.getString("hospital_name"));
                r.setRecipientName(rs.getString("recipient_name"));
                r.setUnitsDonated(rs.getInt("units_donated"));
                r.setRemarks(rs.getString("remarks"));

                Timestamp ts = rs.getTimestamp("recorded_at");
                if (ts != null) {
                    r.setRecordedAt(ts.toLocalDateTime());
                }
                list.add(r);
            }
        } catch (SQLException e) {
            System.err.println("[DonationRecordDAO] Error fetching donation records: " + e.getMessage());
        }
        return list;
    }
}
