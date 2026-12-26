package com.bdms;

import com.bdms.dao.BloodRequestDAO;
import com.bdms.dao.DBConnection;
import com.bdms.dao.DonationRecordDAO;
import com.bdms.dao.DonorDAO;
import com.bdms.dao.UserDAO;
import com.bdms.model.BloodGroupCompatibility;
import com.bdms.model.BloodRequest;
import com.bdms.model.Donor;
import com.bdms.model.User;
import com.bdms.service.DonorService;
import com.bdms.service.FileImportService;
import com.bdms.service.LocationService;
import com.bdms.service.SearchController;
import com.bdms.ui.DonorCardDialog;
import com.bdms.ui.EmergencyAlertGeneratorDialog;
import com.bdms.ui.ImportDataDialog;
import com.bdms.ui.LoginFrame;
import com.bdms.ui.MainFrame;
import com.bdms.util.ThemeManager;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Comprehensive Trial & Error Test Suite.
 * Exercises every UI component, service, DAO, and workflow in BDMS to verify smooth operation.
 */
public class ComprehensiveUiAndFeatureTestSuite {

    public static void main(String[] args) {
        System.out.println("=======================================================================");
        System.out.println("   BDMS COMPREHENSIVE TRIAL & ERROR VERIFICATION TEST SUITE          ");
        System.out.println("   Testing All UI Components, Database Operations, and Business Rules ");
        System.out.println("=======================================================================");

        // Set headless property to false if graphics environment is available
        boolean hasDisplay = !GraphicsEnvironment.isHeadless();
        System.out.println("[Environment] Display available: " + hasDisplay);

        try {
            // -------------------------------------------------------------
            // PHASE 1: MySQL & Schema Verification
            // -------------------------------------------------------------
            System.out.print("\n[Phase 1/10] Checking XAMPP MySQL Database Connection... ");
            DBConnection.ConnectionTestResult connRes = DBConnection.testConnection();
            if (!connRes.success) {
                System.err.println("FAILED: " + connRes.message);
                System.exit(1);
            }
            System.out.println("OK (" + connRes.latencyMs + "ms)");

            // -------------------------------------------------------------
            // PHASE 2: User Authentication & Role Privileges
            // -------------------------------------------------------------
            System.out.println("\n[Phase 2/10] Testing User Authentication & Security DAO...");
            UserDAO userDAO = new UserDAO();
            User admin = userDAO.authenticate("admin", "admin123");
            if (admin == null || !"Admin".equalsIgnoreCase(admin.getRole())) {
                throw new RuntimeException("Admin authentication failed!");
            }
            System.out.println("      Admin authenticated: " + admin.getFullName() + " (" + admin.getRole() + ")");

            User volunteer = userDAO.authenticate("volunteer", "volunteer123");
            if (volunteer == null) {
                throw new RuntimeException("Volunteer authentication failed!");
            }
            System.out.println("      Volunteer authenticated: " + volunteer.getFullName() + " (" + volunteer.getRole() + ")");

            User badLogin = userDAO.authenticate("admin", "wrongpassword");
            if (badLogin != null) {
                throw new RuntimeException("Security breach: invalid password accepted!");
            }
            System.out.println("      Security barrier check: rejected invalid credentials correctly.");
            System.out.println("      -> Phase 2 PASSED!");

            // -------------------------------------------------------------
            // PHASE 3: Donor CRUD & 90-Day Safe Interval Validation
            // -------------------------------------------------------------
            System.out.println("\n[Phase 3/10] Testing Donor Lifecycle (Create -> Read -> Update -> Safe Gap -> Delete)...");
            DonorDAO donorDAO = new DonorDAO();
            DonorService donorService = new DonorService(donorDAO);

            String testCode = "BD-TEST-" + System.currentTimeMillis() % 10000;
            Donor testDonor = new Donor(
                    0, testCode, "Test Volunteer", "O+", "Male", 25,
                    "01700998877", "test.vol@gmail.com", "Khulna",
                    "Boyra Main Road, Khulna", null, true, "Healthy volunteer",
                    22.8375, 89.5401
            );

            // Validation check
            DonorService.ValidationResult val = donorService.validateDonor(testDonor);
            if (!val.valid) {
                throw new RuntimeException("Donor validation failed unexpectedly: " + val.message);
            }

            // Register
            boolean regOk = donorService.registerDonor(testDonor);
            if (!regOk) {
                throw new RuntimeException("Failed to register test donor!");
            }
            System.out.println("      Registered test donor: " + testDonor.getName() + " [Code: " + testCode + "]");

            // Query back
            Donor fetched = null;
            for (Donor d : donorDAO.getAllDonors()) {
                if (testCode.equals(d.getDonorCode())) {
                    fetched = d;
                    break;
                }
            }
            if (fetched == null) {
                throw new RuntimeException("Could not retrieve created donor by code!");
            }
            System.out.println("      Fetched back donor ID: " + fetched.getId() + " - Eligibility: " + fetched.getEligibilityStatusText());

            // Update
            fetched.setName("Test Volunteer (Updated)");
            fetched.setMedicalNotes("Updated health records.");
            boolean updateOk = donorService.updateDonor(fetched);
            if (!updateOk) {
                throw new RuntimeException("Failed to update test donor!");
            }
            System.out.println("      Updated test donor details successfully.");

            // Safe Gap Simulation: Record a donation today
            DonationRecordDAO donationDAO = new DonationRecordDAO();
            com.bdms.model.DonationRecord rec = new com.bdms.model.DonationRecord();
            rec.setDonorId(fetched.getId());
            rec.setDonorName(fetched.getName());
            rec.setBloodGroup(fetched.getBloodGroup());
            rec.setDonationDate(LocalDate.now());
            rec.setHospitalName("KMCH Blood Bank");
            rec.setRecipientName("Emergency Patient");
            rec.setUnitsDonated(1);
            rec.setRemarks("Direct verification test");
            boolean donOk = donationDAO.recordDonation(rec);
            if (!donOk) {
                throw new RuntimeException("Failed to record donation in database!");
            }

            // Re-fetch and verify safe interval logic (safe gap = 90 days)
            Donor postDonation = donorDAO.getDonorById(fetched.getId());
            if (postDonation.isEligible()) {
                throw new RuntimeException("Safe interval rule failed: donor donated today but is marked eligible!");
            }
            System.out.println("      Safe interval verified! Donor is now in safe gap: " + postDonation.getEligibilityStatusText());

            // Delete test donor to clean up
            boolean delOk = donorService.deleteDonor(fetched.getId());
            if (!delOk) {
                throw new RuntimeException("Failed to delete test donor!");
            }
            System.out.println("      Deleted test donor successfully. Database restored to pristine state.");
            System.out.println("      -> Phase 3 PASSED!");

            // -------------------------------------------------------------
            // PHASE 4: Multi-Criteria Search & Filtering
            // -------------------------------------------------------------
            System.out.println("\n[Phase 4/10] Testing Multi-Criteria Search Engine...");
            SearchController searchController = new SearchController(donorService);

            // 1. Search by Blood Group 'O-'
            List<Donor> oNeg = searchController.performSearch("O-", "All", "", "ALL");
            System.out.println("      Found " + oNeg.size() + " 'O-' universal donors.");
            if (oNeg.isEmpty()) throw new RuntimeException("No O- donors found in seed data!");

            // 2. Search by City 'Khulna' & Eligible Only
            List<Donor> khulnaEligible = searchController.performSearch("All", "Khulna", "", "ELIGIBLE");
            System.out.println("      Found " + khulnaEligible.size() + " eligible donors in Khulna.");

            // 3. Keyword Search
            List<Donor> keywordMatch = searchController.performSearch("All", "All", "Tanvir", "ALL");
            System.out.println("      Keyword search 'Tanvir': " + keywordMatch.size() + " donor(s) found.");
            if (keywordMatch.isEmpty()) throw new RuntimeException("Keyword search failed!");
            System.out.println("      -> Phase 4 PASSED!");

            // -------------------------------------------------------------
            // PHASE 5: Emergency RBC Transfusion Compatibility Matrix
            // -------------------------------------------------------------
            System.out.println("\n[Phase 5/10] Verifying Transfusion Compatibility Matrix (WHO & DGHS Standard)...");
            // Test compatibility rules
            if (!BloodGroupCompatibility.isCompatible("O-", "AB+")) throw new RuntimeException("O- should give to AB+!");
            if (!BloodGroupCompatibility.isCompatible("O-", "O-")) throw new RuntimeException("O- should give to O-!");
            if (BloodGroupCompatibility.isCompatible("A+", "O-")) throw new RuntimeException("A+ cannot give to O-!");
            if (BloodGroupCompatibility.isCompatible("B+", "A+")) throw new RuntimeException("B+ cannot give to A+!");
            if (!BloodGroupCompatibility.isCompatible("B-", "B+")) throw new RuntimeException("B- should give to B+!");

            List<String> bPlusDonors = BloodGroupCompatibility.getCompatibleDonorsFor("B+");
            System.out.println("      Allowed donor types for B+ recipient: " + bPlusDonors);
            if (!bPlusDonors.contains("O-") || !bPlusDonors.contains("B+")) {
                throw new RuntimeException("Compatibility lookup incomplete for B+!");
            }
            System.out.println("      -> Phase 5 PASSED!");

            // -------------------------------------------------------------
            // PHASE 6: 10-Kilometer Radar & Dynamic Relocation
            // -------------------------------------------------------------
            System.out.println("\n[Phase 6/10] Verifying 10 km Nearby Donor Radar & Relocation across Bangladesh...");
            double userLat = 22.8456;
            double userLon = 89.5403;
            List<Donor> radar10km = donorDAO.findNearbyDonors(userLat, userLon, 10.0, "", false, true);
            System.out.println("      Donors within 10 km of Khulna: " + radar10km.size());
            if (radar10km.isEmpty()) throw new RuntimeException("10 km radar scan returned empty list!");

            // Verify order
            for (int i = 1; i < radar10km.size(); i++) {
                if (radar10km.get(i).getDistanceKm() < radar10km.get(i - 1).getDistanceKm()) {
                    throw new RuntimeException("Radar donors are not sorted in ascending proximity order!");
                }
            }
            System.out.printf(Locale.US, "      Closest donor: %s (%s) at %s (transit: %s)%n",
                    radar10km.get(0).getName(), radar10km.get(0).getBloodGroup(),
                    radar10km.get(0).getFormattedDistance(), radar10km.get(0).getEstimatedTravelTime());

            // Relocate to Dhaka
            List<Donor> dhakaRadar = donorDAO.findNearbyDonors(23.7509, 90.3742, 10.0, "", false, false);
            System.out.println("      Relocated to Dhaka (Dhanmondi): " + dhakaRadar.size() + " donors in range.");
            System.out.println("      -> Phase 6 PASSED!");

            // -------------------------------------------------------------
            // PHASE 7: Emergency Hospital Requests & Alert Messages
            // -------------------------------------------------------------
            System.out.println("\n[Phase 7/10] Testing Hospital Blood Requests & Emergency Alert Generator...");
            BloodRequestDAO requestDAO = new BloodRequestDAO();
            BloodRequest req = new BloodRequest(
                    0, "Emergency Test Patient", "AB-", 2,
                    "Khulna General Hospital", "Khulna", "01755667788",
                    "Critical", "Pending", null
            );
            boolean reqOk = requestDAO.insertRequest(req);
            if (!reqOk) throw new RuntimeException("Failed to insert emergency blood request!");

            int pendingCount = requestDAO.getPendingCount();
            System.out.println("      Inserted emergency request. Total pending: " + pendingCount);

            // Compose alert
            EmergencyAlertGeneratorDialog alertDlg = new EmergencyAlertGeneratorDialog(null, req);
            alertDlg.dispose();
            System.out.println("      Alert generator message template composed successfully.");
            System.out.println("      -> Phase 7 PASSED!");

            // -------------------------------------------------------------
            // PHASE 8: Batch File Import (CSV Parser & Auto-Commit)
            // -------------------------------------------------------------
            System.out.println("\n[Phase 8/10] Testing Batch File Import (CSV & Excel Parser)...");
            File tempCsv = File.createTempFile("bdms_test_import_", ".csv");
            try (PrintWriter pw = new PrintWriter(new FileWriter(tempCsv))) {
                pw.println("Name,Blood Group,Gender,Age,Phone,Email,City,Address,Available");
                pw.println("Jamal Uddin,A+,Male,26,01799887766,jamal@gmail.com,Khulna,Boyra,1");
                pw.println("Rina Begum,O-,Female,23,01811223344,rina@gmail.com,Khulna,Sonadanga,1");
            }

            FileImportService importService = new FileImportService();
            FileImportService.ParseResult parseRes = importService.parseFile(tempCsv);
            System.out.println("      Parsed CSV rows: " + parseRes.items.size() + ", Valid: " + parseRes.validCount);
            if (parseRes.validCount != 2) throw new RuntimeException("CSV parser failed to validate 2 items!");

            FileImportService.BatchImportResult commitRes = importService.commitToDatabase(parseRes.items, true, null);
            System.out.println("      Committed to MySQL: Inserted=" + commitRes.insertedCount + ", Updated=" + commitRes.updatedCount);

            // Clean up imported test records
            for (Donor d : donorDAO.getAllDonors()) {
                if ("Jamal Uddin".equals(d.getName()) || "Rina Begum".equals(d.getName())) {
                    donorService.deleteDonor(d.getId());
                }
            }
            tempCsv.delete();
            System.out.println("      -> Phase 8 PASSED!");

            // -------------------------------------------------------------
            // PHASE 9: Swing UI Instantiation & Theme Switching
            // -------------------------------------------------------------
            System.out.println("\n[Phase 9/10] Testing UI Frame Construction & Theme Toggle...");
            // Test Theme Setup
            ThemeManager.setup();

            // Construct LoginFrame on EDT
            SwingUtilities.invokeAndWait(() -> {
                LoginFrame login = new LoginFrame();
                login.pack();
                login.dispose();
            });
            System.out.println("      LoginFrame constructed and packed cleanly.");

            // Construct MainFrame with all subpanels on EDT
            SwingUtilities.invokeAndWait(() -> {
                MainFrame main = new MainFrame(admin);
                main.pack();
                // Test dark mode toggle
                ThemeManager.toggleTheme(main);
                // Toggle back
                ThemeManager.toggleTheme(main);
                main.dispose();
            });
            System.out.println("      MainFrame (Dashboard, Search, Form, Emergency, Radar, Requests, History) instantiated & theme-toggled cleanly.");

            // Test Dialogs
            SwingUtilities.invokeAndWait(() -> {
                Donor sample = donorDAO.getAllDonors().get(0);
                DonorCardDialog cardDlg = new DonorCardDialog(null, sample);
                cardDlg.pack();
                cardDlg.dispose();

                ImportDataDialog impDlg = new ImportDataDialog(null, () -> {});
                impDlg.pack();
                impDlg.dispose();
            });
            System.out.println("      DonorCardDialog and ImportDataDialog constructed & packed cleanly.");
            System.out.println("      -> Phase 9 PASSED!");

            // -------------------------------------------------------------
            // PHASE 10: Real-Time API Geolocation & Weather
            // -------------------------------------------------------------
            System.out.println("\n[Phase 10/10] Verifying Free Live API Services...");
            LocationService.GeoLocation geo = LocationService.fetchCurrentIpLocation();
            System.out.println("      Live IP Geolocation: " + geo.ip + " -> " + geo.city + " [" + geo.getFormattedCoordinates() + "]");

            System.out.println("\n=======================================================================");
            System.out.println("   ALL 10 VERIFICATION PHASES PASSED WITH ZERO ERRORS!                ");
            System.out.println("   SOFTWARE RUNS SMOOTHLY LIKE BUTTER ACROSS ALL SUBSYSTEMS!          ");
            System.out.println("=======================================================================");

        } catch (Exception e) {
            System.err.println("\n[FATAL ERROR] Test suite encountered an exception:");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
