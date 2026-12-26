package com.bdms.dao;

import com.bdms.model.User;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * Data Access Object for User Authentication.
 */
public class UserDAO {

    /**
     * Authenticates a user against MySQL.
     */
    public User authenticate(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username.trim());
            pstmt.setString(2, password.trim());

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    User u = new User();
                    u.setId(rs.getInt("id"));
                    u.setUsername(rs.getString("username"));
                    u.setPassword(rs.getString("password"));
                    u.setFullName(rs.getString("full_name"));
                    u.setRole(rs.getString("role"));
                    u.setEmail(rs.getString("email"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        u.setCreatedAt(ts.toLocalDateTime());
                    }
                    return u;
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] Authentication error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Checks if a username already exists in the users table.
     */
    public boolean usernameExists(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] usernameExists error: " + e.getMessage());
        }
        return false;
    }

    /**
     * Registers a new Admin or Volunteer account in the database.
     */
    public boolean registerUser(User user) {
        if (user == null || user.getUsername() == null || user.getPassword() == null) {
            return false;
        }
        if (usernameExists(user.getUsername())) {
            return false;
        }
        String sql = "INSERT INTO users (username, password, full_name, role, email) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getUsername().trim());
            pstmt.setString(2, user.getPassword().trim());
            pstmt.setString(3, user.getFullName() != null && !user.getFullName().trim().isEmpty()
                    ? user.getFullName().trim() : user.getUsername().trim());
            String role = "Volunteer".equalsIgnoreCase(user.getRole()) ? "Volunteer" : "Admin";
            pstmt.setString(4, role);
            pstmt.setString(5, user.getEmail() != null ? user.getEmail().trim() : "");
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO] Registration error: " + e.getMessage());
            return false;
        }
    }
}
