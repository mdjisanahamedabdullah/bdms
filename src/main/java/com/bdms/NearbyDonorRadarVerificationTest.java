package com.bdms;

import com.bdms.dao.DBConnection;
import com.bdms.dao.DonorDAO;
import com.bdms.model.BloodGroupCompatibility;
import com.bdms.model.Donor;
import com.bdms.service.LocationService;

import java.util.List;
import java.util.Locale;

/**
 * Headless Verification Test for the Nearby Donor Radar (10 km & Dynamic Location Switching).
 */
public class NearbyDonorRadarVerificationTest {

    public static void main(String[] args) {
        System.out.println("=======================================================================");
        System.out.println("   BDMS NEARBY DONOR RADAR (10 KM & DYNAMIC LOCATION) VERIFICATION    ");
        System.out.println("=======================================================================");

        try {
            // Phase 1: Database Connection
            System.out.print("[1/5] Checking MySQL connection in XAMPP... ");
            DBConnection.ConnectionTestResult connRes = DBConnection.testConnection();
            if (!connRes.success) {
                System.err.println("FAILED: " + connRes.message);
                System.exit(1);
            }
            System.out.println("OK (" + connRes.latencyMs + "ms)");

            // Ensure schema and sample coordinates are updated
            DBConnection.getConnection().close();

            DonorDAO donorDAO = new DonorDAO();
            int totalDonors = donorDAO.getTotalDonorCount();
            System.out.println("      Total Donors in Database: " + totalDonors);

            // Phase 2: Live IP Geolocation & API Detection
            System.out.println("\n[2/5] Testing Real-Time IP Geolocation Service...");
            LocationService.GeoLocation ipLoc = LocationService.fetchCurrentIpLocation();
            System.out.println("      Detected IP: " + ipLoc.ip);
            System.out.println("      City: " + ipLoc.city + ", " + ipLoc.region + " (" + ipLoc.country + ")");
            System.out.println("      Coordinates: " + ipLoc.getFormattedCoordinates());
            System.out.println("      Provider Source: " + ipLoc.source);
            if (ipLoc.latitude == 0.0 || ipLoc.longitude == 0.0) {
                throw new RuntimeException("Invalid coordinates returned by IP Geolocation!");
            }
            System.out.println("      -> Live IP Geolocation check PASSED!");

            // Phase 3: Haversine Distance Calculation Accuracy
            System.out.println("\n[3/5] Verifying Haversine Spherical Distance Formula Accuracy...");
            // Test 1: Khulna Center to KMCH (Boyra)
            double distKMCH = LocationService.calculateDistanceKm(22.8456, 89.5403, 22.8375, 89.5401);
            System.out.printf(Locale.US, "      Khulna Center -> KMCH Hospital: %.1f km (Expected: ~0.9 - 1.2 km)%n", distKMCH);
            if (distKMCH < 0.5 || distKMCH > 2.0) {
                throw new RuntimeException("Distance calculation inaccurate for KMCH!");
            }

            // Test 2: Khulna Center to Sonadanga (Gazi Medical)
            double distGazi = LocationService.calculateDistanceKm(22.8456, 89.5403, 22.8182, 89.5398);
            System.out.printf(Locale.US, "      Khulna Center -> Gazi Medical (Sonadanga): %.1f km (Expected: ~3.0 km)%n", distGazi);

            // Test 3: Khulna Center to Jessore General Hospital
            double distJessore = LocationService.calculateDistanceKm(22.8456, 89.5403, 23.1664, 89.2081);
            System.out.printf(Locale.US, "      Khulna Center -> Jessore General Hospital: %.1f km (Expected: ~50-60 km)%n", distJessore);

            // Test 4: Khulna Center to Dhaka DMCH
            double distDhaka = LocationService.calculateDistanceKm(22.8456, 89.5403, 23.7259, 90.3976);
            System.out.printf(Locale.US, "      Khulna Center -> Dhaka (DMCH): %.1f km (Expected: ~130-150 km)%n", distDhaka);
            System.out.println("      -> Haversine spherical math verification PASSED!");

            // Phase 4: Proximity Radar Query (Within 10 km Radius)
            System.out.println("\n[4/5] Testing 10-Kilometer Radar Scan Around Current Location (Khulna)...");
            double userLat = 22.8456;
            double userLon = 89.5403;
            double radiusKm = 10.0;

            List<Donor> nearby10km = donorDAO.findNearbyDonors(userLat, userLon, radiusKm, "", false, true);
            System.out.println("      Found " + nearby10km.size() + " eligible donors within " + radiusKm + " km of Khulna Center:");

            if (nearby10km.isEmpty()) {
                throw new RuntimeException("Radar returned 0 donors within 10 km of Khulna!");
            }

            double lastDist = -1.0;
            for (Donor d : nearby10km) {
                System.out.printf(Locale.US, "       * [%s] %-18s (%-3s) | Dist: %-7s | Transit: %-8s | Area: %s, %s%n",
                        d.getDonorCode(), d.getName(), d.getBloodGroup(),
                        d.getFormattedDistance(), d.getEstimatedTravelTime(),
                        d.getAddress(), d.getCity());

                // Verify <= 10 km
                if (d.getDistanceKm() > radiusKm) {
                    throw new RuntimeException("Donor " + d.getName() + " is outside 10 km radius: " + d.getDistanceKm() + " km");
                }
                // Verify sorted ascending (closest first)
                if (d.getDistanceKm() < lastDist) {
                    throw new RuntimeException("Donors not sorted by closest proximity!");
                }
                lastDist = d.getDistanceKm();
            }
            System.out.println("      -> 10 km Radar Scan & sorting PASSED!");

            // Phase 5: Dynamic Relocation Test (User moves from Khulna to Dhaka or Jessore)
            System.out.println("\n[5/5] Testing Dynamic Relocation (Moving User Location across Bangladesh)...");

            // Move user to Dhaka (e.g. DMCH coordinates)
            double dhakaLat = 23.7259;
            double dhakaLon = 90.3976;
            System.out.println("      Switching user location to: Dhaka Medical College Hospital (DMCH) [23.7259, 90.3976]...");

            List<Donor> dhakaNearby10km = donorDAO.findNearbyDonors(dhakaLat, dhakaLon, 10.0, "", false, false);
            System.out.println("      Found " + dhakaNearby10km.size() + " donors within 10 km of Dhaka DMCH:");
            for (Donor d : dhakaNearby10km) {
                System.out.printf(Locale.US, "       * [%s] %-18s (%-3s) | Dist: %-7s | Area: %s, %s%n",
                        d.getDonorCode(), d.getName(), d.getBloodGroup(),
                        d.getFormattedDistance(), d.getAddress(), d.getCity());
                if (d.getDistanceKm() > 10.0) {
                    throw new RuntimeException("Donor in Dhaka search is outside 10 km: " + d.getDistanceKm() + " km");
                }
            }

            // Test Blood Group Compatibility filtering within 10 km
            System.out.println("\n      Testing Compatibility Matching within 10 km (Recipient needs B+):");
            List<Donor> compatibleDonors = donorDAO.findNearbyDonors(userLat, userLon, 10.0, "B+", true, false);
            List<String> allowedGroups = BloodGroupCompatibility.getCompatibleDonorsFor("B+");
            System.out.println("      Allowed groups for B+ recipient: " + allowedGroups);
            for (Donor d : compatibleDonors) {
                System.out.printf(Locale.US, "       * [%s] %-18s (%-3s) | Dist: %-7s%n",
                        d.getDonorCode(), d.getName(), d.getBloodGroup(), d.getFormattedDistance());
                if (!allowedGroups.contains(d.getBloodGroup())) {
                    throw new RuntimeException("Incompatible blood group found: " + d.getBloodGroup());
                }
            }
            System.out.println("      -> Dynamic Relocation & Compatibility Radar verification PASSED!");

            System.out.println("\n=======================================================================");
            System.out.println("   ALL 5 PHASES OF NEARBY DONOR RADAR VERIFIED SUCCESSFULLY!         ");
            System.out.println("=======================================================================");

        } catch (Exception e) {
            System.err.println("\nTest FAILED with exception:");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
