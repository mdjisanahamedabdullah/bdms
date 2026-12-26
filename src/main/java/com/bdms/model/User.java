package com.bdms.model;

import java.time.LocalDateTime;

/**
 * Model representing a System User (Admin, Staff, or Volunteer).
 */
public class User {
    private int id;
    private String username;
    private String password;
    private String fullName;
    private String role; // Admin, Volunteer, Staff
    private String email;
    private LocalDateTime createdAt;

    public User() {}

    public User(int id, String username, String password, String fullName, String role, String email, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
        this.email = email;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
