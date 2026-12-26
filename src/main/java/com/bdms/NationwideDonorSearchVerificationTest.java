package com.bdms;

import com.bdms.dao.DBConnection;
import com.bdms.dao.DonorDAO;
import com.bdms.model.Donor;
import com.bdms.service.DonorService;
import com.bdms.service.LocationService;
import com.bdms.service.SearchController;

import java.util.List;

/**
 * Automated Verification Test Suite for Nationwide Donors,
 * Multi-District Search, and Proximity Radar Across Bangladesh.
 */
public class NationwideDonorSearchVerificationTest {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("   NATIONWIDE DONOR DATA & MULTI-DISTRICT VERIFICATION TEST SUITE   ");
        System.out.println("====================================================================");

        int totalPhases = 6;
        int passedPhases = 0;

        DonorDAO donorDAO = new DonorDAO();
        DonorService donorService = new DonorService(donorDAO);
        SearchController searchController = new SearchController(donorService);

        // -----------------------------------------------------------------
        // PHASE 1: Nationwide Donor Registry Verification
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 1/6] Verifying Nationwide Registry Volume & Diversity...");
        try {
            int totalDonors = donorDAO.getTotalDonorCount();
            List<String> distinctCities = donorDAO.getDistinctCities();
            System.out.println("  -> Total registered donors: " + totalDonors);
            System.out.println("  -> Total distinct districts/cities: " + distinctCities.size());
            System.out.println("  -> Sample districts: " + distinctCities.subList(0, Math.min(10, distinctCities.size())));

            if (totalDonors >= 100 && distinctCities.size() >= 30) {
                System.out.println("  [PASS] Phase 1: Registry contains " + totalDonors + " donors spanning " + distinctCities.size() + " districts.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 1: Expected >= 100 donors and >= 30 districts, found " + totalDonors + " / " + distinctCities.size());
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 1 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 2: Multi-District Search Filtering
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 2/6] Verifying Exact City/District Search Filter...");
        try {
            String[] testDistricts = {
                    "Dhaka", "Chittagong", "Rajshahi", "Khulna", "Sylhet",
                    "Barisal", "Rangpur", "Mymensingh", "Bogra", "Comilla", "Cox's Bazar", "Jessore"
            };

            boolean allDistrictsFound = true;
            for (String district : testDistricts) {
                List<Donor> results = donorDAO.searchDonors("ALL", district, null, "ALL");
                System.out.printf("  -> District '%-12s': %2d donor(s) registered\n", district, results.size());
                if (results.isEmpty()) {
                    allDistrictsFound = false;
                }
            }

            if (allDistrictsFound) {
                System.out.println("  [PASS] Phase 2: All 12 tested major districts returned active donor records.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 2: Some major districts returned 0 donors.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 2 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 3: Search Bar Keyword Matching (City / Neighborhood / Name)
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 3/6] Verifying Universal Search Bar Keyword Matching...");
        try {
            String[] keywords = {"Sylhet", "Uttara", "Saatmatha", "Band Road", "Charpara", "Agrabad", "Dhanmondi"};
            boolean allMatched = true;

            for (String kw : keywords) {
                List<Donor> results = searchController.performSearch("ALL", "All", kw, "ALL");
                System.out.printf("  -> Keyword '%-12s': %2d match(es) found\n", kw, results.size());
                if (results.isEmpty()) {
                    allMatched = false;
                }
            }

            if (allMatched) {
                System.out.println("  [PASS] Phase 3: Universal keyword search correctly matched cities and landmarks.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 3: Some keywords failed to match.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 3 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 4: 10 km Proximity Radar Across All 8 Administrative Divisions
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 4/6] Verifying 10 km Proximity Radar Across All 8 Divisions...");
        try {
            class HospitalTest {
                String name;
                double lat;
                double lon;
                HospitalTest(String n, double la, double lo) { name = n; lat = la; lon = lo; }
            }

            HospitalTest[] divisionCenters = {
                    new HospitalTest("DMCH (Dhaka)", 23.7259, 90.3976),
                    new HospitalTest("CMCH (Chittagong)", 22.3598, 91.8216),
                    new HospitalTest("RMCH (Rajshahi)", 24.3705, 88.5831),
                    new HospitalTest("SOMCH (Sylhet)", 24.8996, 91.8596),
                    new HospitalTest("KMCH (Khulna)", 22.8375, 89.5401),
                    new HospitalTest("SBMCH (Barisal)", 22.6896, 90.3547),
                    new HospitalTest("RpMCH (Rangpur)", 25.7533, 89.2435),
                    new HospitalTest("MMCH (Mymensingh)", 24.7471, 90.4203)
            };

            boolean allDivisionsDetected = true;
            for (HospitalTest h : divisionCenters) {
                List<Donor> nearby = donorDAO.findNearbyDonors(h.lat, h.lon, 10.0, null, false, false);
                System.out.printf("  -> Radar at %-20s: %2d donor(s) within 10 km [Closest: %.2f km]\n",
                        h.name, nearby.size(), nearby.isEmpty() ? 0.0 : nearby.get(0).getDistanceKm());
                if (nearby.isEmpty()) {
                    allDivisionsDetected = false;
                }
            }

            if (allDivisionsDetected) {
                System.out.println("  [PASS] Phase 4: 10 km Proximity Radar successfully detected donors in all 8 administrative divisions.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 4: Proximity radar failed to detect donors in one or more divisions.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 4 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 5: Cross-Matching Emergency Donor Search Across Districts
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 5/6] Verifying Emergency Cross-Matching Across Districts...");
        try {
            // Patient B+ in Sylhet
            List<Donor> sylhetMatches = donorService.findEmergencyMatches("B+", "Sylhet");
            System.out.println("  -> Emergency B+ in Sylhet: " + sylhetMatches.size() + " compatible matches");
            for (int i = 0; i < Math.min(3, sylhetMatches.size()); i++) {
                Donor d = sylhetMatches.get(i);
                System.out.printf("     Match %d: %s (%s) - %s [Days since last donation: %d]\n",
                        i + 1, d.getName(), d.getBloodGroup(), d.getCity(), d.getDaysSinceLastDonation());
            }

            // Patient O- in Dhaka
            List<Donor> dhakaMatches = donorService.findEmergencyMatches("O-", "Dhaka");
            System.out.println("  -> Emergency O- in Dhaka: " + dhakaMatches.size() + " compatible matches");

            // Patient A+ in Chittagong
            List<Donor> ctgMatches = donorService.findEmergencyMatches("A+", "Chittagong");
            System.out.println("  -> Emergency A+ in Chittagong: " + ctgMatches.size() + " compatible matches");

            if (!sylhetMatches.isEmpty() && !dhakaMatches.isEmpty() && !ctgMatches.isEmpty()) {
                System.out.println("  [PASS] Phase 5: Emergency matcher returned compatible, eligible donors across diverse districts.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 5: Emergency matcher failed for one of the target districts.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 5 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 6: Dynamic Presets & Dropdown Coverage
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 6/6] Verifying Location Presets for Radar Dropdown...");
        try {
            List<LocationService.LocationPreset> presets = LocationService.getPredefinedLocationPresets();
            System.out.println("  -> Total hospital & landmark presets available: " + presets.size());
            if (presets.size() >= 35) {
                System.out.println("  [PASS] Phase 6: Rich preset catalogue contains " + presets.size() + " curated landmark coordinates.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 6: Expected >= 35 presets, found " + presets.size());
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 6 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // FINAL SUMMARY
        // -----------------------------------------------------------------
        System.out.println("\n====================================================================");
        System.out.println("   TEST EXECUTION SUMMARY: " + passedPhases + " / " + totalPhases + " PHASES PASSED");
        System.out.println("====================================================================");

        if (passedPhases == totalPhases) {
            System.out.println("ALL NATIONWIDE VERIFICATION TESTS PASSED SUCCESSFULLY! (100% SUCCESS)\n");
            System.exit(0);
        } else {
            System.err.println("SOME TESTS FAILED! (FAILURE)\n");
            System.exit(1);
        }
    }
}
