package com.bdms;

import com.bdms.dao.DBConnection;
import com.bdms.model.User;
import com.bdms.ui.LoginFrame;
import com.bdms.ui.MainFrame;
import com.bdms.util.ThemeManager;

import javax.swing.*;

/**
 * Main Application Launcher for Blood Donation Management System (BDMS).
 * Voluntary Blood Donor Registry & Emergency Dispatch Management System.
 */
public class MainApp {

    public static void main(String[] args) {
        // Setup modern FlatLaf theme and DPI scaling
        ThemeManager.setup();

        // Launch UI on Swing Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            try {
                // Test MySQL connection in background
                new Thread(() -> {
                    DBConnection.ConnectionTestResult res = DBConnection.testConnection();
                    if (!res.success) {
                        System.err.println("[BDMS Warning] MySQL Connection Failed: " + res.message);
                        System.err.println("[BDMS Hint] Make sure Apache & MySQL are running in XAMPP Control Panel.");
                    } else {
                        System.out.println("[BDMS Info] " + res.message);
                    }
                }).start();

                // Open Login Screen
                LoginFrame login = new LoginFrame();
                login.setVisible(true);

            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, 
                        "Fatal error starting BDMS: " + e.getMessage(), 
                        "Startup Error", 
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /**
     * Direct launcher without login (for rapid demonstration/testing).
     */
    public static void launchDirect() {
        ThemeManager.setup();
        SwingUtilities.invokeLater(() -> {
            User demoAdmin = new User(1, "admin", "", "System Administrator", "Admin", "admin@bdms.org", null);
            MainFrame mainFrame = new MainFrame(demoAdmin);
            mainFrame.setVisible(true);
        });
    }
}
