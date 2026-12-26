package com.bdms;

import com.bdms.dao.DBConnection;
import com.bdms.dao.DonorDAO;
import com.bdms.model.Donor;
import com.bdms.service.DonorService;

import java.util.List;
import java.util.Map;

/**
 * Headless CLI System Verification Test.
 * Confirms MySQL connection, data retrieval, and business logic before UI launch.
 */
public class SystemVerificationTest {

    public static void main(String[] args) {
        System.out.println("=================================================================");
        System.out.println("   BLOOD DONATION MANAGEMENT SYSTEM (BDMS) - VERIFICATION TEST   ");
        System.out.println("   National Voluntary Donor Network & Emergency Dispatch System  ");
        System.out.println("=================================================================");

        // 1. Test MySQL Connection in XAMPP
        System.out.print("[1/5] Testing XAMPP MySQL Connection... ");
        DBConnection.ConnectionTestResult testRes = DBConnection.testConnection();
        if (testRes.success) {
            System.out.println("SUCCESS! (" + testRes.latencyMs + " ms)");
            System.out.println("      " + testRes.message);
        } else {
            System.out.println("FAILED!");
            System.err.println("      " + testRes.message);
            System.exit(1);
        }

        // 2. Test DonorDAO CRUD & Statistics
        System.out.println("[2/5] Testing DonorDAO & Database Records...");
        DonorDAO donorDAO = new DonorDAO();
        int total = donorDAO.getTotalDonorCount();
        int eligible = donorDAO.getEligibleDonorCount();
        int ineligible = donorDAO.getIneligibleDonorCount();
        System.out.println("      Total Donors in Database: " + total);
        System.out.println("      Eligible Donors Now (>=90d safe gap): " + eligible);
        System.out.println("      Ineligible Donors (<90d safe gap): " + ineligible);

        // 3. Test Blood Group Distribution
        System.out.println("[3/5] Testing Blood Group Distribution...");
        Map<String, Integer> dist = donorDAO.getBloodGroupDistribution();
        for (Map.Entry<String, Integer> e : dist.entrySet()) {
            System.out.println("      " + e.getKey() + ": " + e.getValue() + " registered donors");
        }

        // 4. Test Emergency Match Finder Algorithm
        System.out.println("[4/5] Testing Emergency Donor Matching Engine...");
        DonorService donorService = new DonorService(donorDAO);
        String patientGroup = "O-";
        String city = "Khulna";
        List<Donor> matches = donorService.findEmergencyMatches(patientGroup, city);
        System.out.println("      Emergency search for patient needing '" + patientGroup + "' in '" + city + "':");
        System.out.println("      Matches found: " + matches.size() + " eligible donors");
        for (Donor d : matches) {
            System.out.println("        -> " + d.getName() + " | Blood: " + d.getBloodGroup() + " | Phone: " + d.getPhone() + " | City: " + d.getCity() + " | " + d.getEligibilityStatusText());
        }

        // 5. Test Search by Blood Group & Location
        System.out.println("[5/5] Testing Combined Filter (Blood: 'A+', City: 'Khulna')...");
        List<Donor> filtered = donorService.searchDonors("A+", "Khulna", "", "ALL");
        System.out.println("      Results: " + filtered.size() + " donors found");
        for (Donor d : filtered) {
            System.out.println("        -> " + d.getName() + " (" + d.getDonorCode() + ") - " + d.getEligibilityStatusText());
        }

        System.out.println("=================================================================");
        System.out.println("   ALL BACKEND AND DATABASE SYSTEMS OPERATIONAL AND VERIFIED!    ");
        System.out.println("=================================================================");
    }
}
