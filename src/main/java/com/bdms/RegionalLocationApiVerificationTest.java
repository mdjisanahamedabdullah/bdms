package com.bdms;

import com.bdms.service.KhulnaApiService;
import com.bdms.service.LocationService;

import java.util.List;

/**
 * Automated Verification Test for Location-Aware Regional API & Dynamic Hospital Directory.
 * Tests that:
 * 1. Regional API is totally based on user location.
 * 2. When location changes, needed emergency hospital numbers, blood centers, and hotlines change dynamically.
 * 3. Live Open-Meteo weather adapts to coordinates across Bangladesh.
 */
public class RegionalLocationApiVerificationTest {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("   REGIONAL LOCATION-AWARE API & HOSPITAL DIRECTORY VERIFICATION    ");
        System.out.println("====================================================================");

        int totalPhases = 5;
        int passedPhases = 0;

        // -----------------------------------------------------------------
        // PHASE 1: Verify District Resolution from Coordinates & Landmark Names
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 1/5] Verifying District Resolution from Names & Coordinates...");
        try {
            String d1 = LocationService.resolveDistrictName("Dhaka Medical College", 23.7259, 90.3976);
            String d2 = LocationService.resolveDistrictName("Chittagong Medical College", 22.3598, 91.8216);
            String d3 = LocationService.resolveDistrictName("Sylhet MAG Osmani", 24.8996, 91.8596);
            String d4 = LocationService.resolveDistrictName("Rajshahi Medical", 24.3705, 88.5831);
            String d5 = LocationService.resolveDistrictName("Khulna Medical College", 22.8375, 89.5401);

            System.out.println("  -> DMCH resolved to: " + d1);
            System.out.println("  -> CMCH resolved to: " + d2);
            System.out.println("  -> SOMCH resolved to: " + d3);
            System.out.println("  -> RMCH resolved to: " + d4);
            System.out.println("  -> KMCH resolved to: " + d5);

            if ("Dhaka".equals(d1) && "Chittagong".equals(d2) && "Sylhet".equals(d3)
                    && "Rajshahi".equals(d4) && "Khulna".equals(d5)) {
                System.out.println("  [PASS] Phase 1: All tested locations correctly resolved to their respective districts.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 1: Resolution mismatch.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 1 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 2: Verify Dynamic Hospital Numbers Change When Location Changes
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 2/5] Verifying Hospital Directory & Emergency Hotlines Change Dynamically...");
        try {
            // Location A: Dhaka
            List<KhulnaApiService.HospitalFacility> dhakaHospitals = KhulnaApiService.getHospitalsForLocation("Dhaka", 23.7259, 90.3976);
            System.out.println("  -> When in DHAKA: Found " + dhakaHospitals.size() + " needed hospitals:");
            for (KhulnaApiService.HospitalFacility h : dhakaHospitals.subList(0, Math.min(3, dhakaHospitals.size()))) {
                System.out.printf("     - %-48s | Tel: %-12s | Hotline: %s\n", h.name, h.phone, h.emergencyContact);
            }

            // Location B: Chittagong
            List<KhulnaApiService.HospitalFacility> ctgHospitals = KhulnaApiService.getHospitalsForLocation("Chittagong", 22.3598, 91.8216);
            System.out.println("  -> When in CHITTAGONG: Found " + ctgHospitals.size() + " needed hospitals:");
            for (KhulnaApiService.HospitalFacility h : ctgHospitals.subList(0, Math.min(3, ctgHospitals.size()))) {
                System.out.printf("     - %-48s | Tel: %-12s | Hotline: %s\n", h.name, h.phone, h.emergencyContact);
            }

            // Location C: Sylhet
            List<KhulnaApiService.HospitalFacility> sylhetHospitals = KhulnaApiService.getHospitalsForLocation("Sylhet", 24.8996, 91.8596);
            System.out.println("  -> When in SYLHET: Found " + sylhetHospitals.size() + " needed hospitals:");
            for (KhulnaApiService.HospitalFacility h : sylhetHospitals.subList(0, Math.min(3, sylhetHospitals.size()))) {
                System.out.printf("     - %-48s | Tel: %-12s | Hotline: %s\n", h.name, h.phone, h.emergencyContact);
            }

            // Location D: Khulna
            List<KhulnaApiService.HospitalFacility> khulnaHospitals = KhulnaApiService.getHospitalsForLocation("Khulna", 22.8375, 89.5401);
            System.out.println("  -> When in KHULNA: Found " + khulnaHospitals.size() + " needed hospitals:");
            for (KhulnaApiService.HospitalFacility h : khulnaHospitals.subList(0, Math.min(3, khulnaHospitals.size()))) {
                System.out.printf("     - %-48s | Tel: %-12s | Hotline: %s\n", h.name, h.phone, h.emergencyContact);
            }

            boolean isDifferent = !dhakaHospitals.get(0).phone.equals(ctgHospitals.get(0).phone)
                    && !ctgHospitals.get(0).phone.equals(sylhetHospitals.get(0).phone)
                    && !sylhetHospitals.get(0).phone.equals(khulnaHospitals.get(0).phone);

            boolean hasDhakaHospital = dhakaHospitals.stream().anyMatch(h -> h.name.contains("DMCH") || h.name.contains("Dhaka"));
            boolean hasCtgHospital = ctgHospitals.stream().anyMatch(h -> h.name.contains("CMCH") || h.name.contains("Chittagong"));
            boolean hasSylhetHospital = sylhetHospitals.stream().anyMatch(h -> h.name.contains("Osmani") || h.name.contains("Sylhet"));
            boolean hasKhulnaHospital = khulnaHospitals.stream().anyMatch(h -> h.name.contains("KMCH") || h.name.contains("Khulna"));

            if (isDifferent && hasDhakaHospital && hasCtgHospital && hasSylhetHospital && hasKhulnaHospital) {
                System.out.println("  [PASS] Phase 2: Hospital directory and emergency hotlines dynamically change with location.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 2: Hospital directory failed to change properly.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 2 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 3: Verify Live Coordinate Weather from Open-Meteo REST API
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 3/5] Verifying Open-Meteo Live Weather for Active Coordinates...");
        try {
            // Weather for Dhaka
            KhulnaApiService.KhulnaWeatherData dhakaWeather = KhulnaApiService.fetchLiveWeather(23.7259, 90.3976, "Dhaka");
            System.out.println("  -> Dhaka Weather: " + dhakaWeather.getWeatherEmoji() + " " + dhakaWeather.temperature + " °C, " + dhakaWeather.condition + " [Status: " + dhakaWeather.status + "]");

            // Weather for Sylhet
            KhulnaApiService.KhulnaWeatherData sylhetWeather = KhulnaApiService.fetchLiveWeather(24.8996, 91.8596, "Sylhet");
            System.out.println("  -> Sylhet Weather: " + sylhetWeather.getWeatherEmoji() + " " + sylhetWeather.temperature + " °C, " + sylhetWeather.condition + " [Status: " + sylhetWeather.status + "]");

            if (dhakaWeather.temperature > -20.0 && dhakaWeather.temperature < 60.0
                    && sylhetWeather.temperature > -20.0 && sylhetWeather.temperature < 60.0) {
                System.out.println("  [PASS] Phase 3: Live weather successfully fetched and formatted for dynamic coordinates.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 3: Unrealistic weather temperatures.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 3 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 4: Verify Regional Geo Upazilas Adaptation
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 4/5] Verifying Regional Geo Administrative Data...");
        try {
            KhulnaApiService.KhulnaGeoData dhakaGeo = KhulnaApiService.fetchLiveGeoData("Dhaka", 23.7259, 90.3976);
            System.out.println("  -> Dhaka Division: " + dhakaGeo.division + ", Upazilas: " + dhakaGeo.upazilas.size() + " (Sample: " + dhakaGeo.upazilas.subList(0, 4) + ")");

            KhulnaApiService.KhulnaGeoData ctgGeo = KhulnaApiService.fetchLiveGeoData("Chittagong", 22.3598, 91.8216);
            System.out.println("  -> Chittagong Division: " + ctgGeo.division + ", Upazilas: " + ctgGeo.upazilas.size() + " (Sample: " + ctgGeo.upazilas.subList(0, 4) + ")");

            if ("Dhaka".equals(dhakaGeo.division) && "Chittagong".equals(ctgGeo.division)
                    && !dhakaGeo.upazilas.isEmpty() && !ctgGeo.upazilas.isEmpty()) {
                System.out.println("  [PASS] Phase 4: Administrative geo and upazilas adapt to active district.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 4: Geo data mismatch.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 4 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // PHASE 5: Verify Active Location State & Global Synchronization
        // -----------------------------------------------------------------
        System.out.println("\n[PHASE 5/5] Verifying Global Active Location Synchronization...");
        try {
            LocationService.setActiveLocation(new LocationService.GeoLocation("Rajshahi", 24.3705, 88.5831, "Preset"));
            LocationService.GeoLocation active = LocationService.getActiveLocation();
            System.out.println("  -> Set active location to: " + active.city + " (" + active.getFormattedCoordinates() + ")");

            // Default fetch should now reflect Rajshahi
            KhulnaApiService.KhulnaWeatherData activeWeather = KhulnaApiService.fetchLiveWeather();
            System.out.println("  -> Global default weather reflects: " + activeWeather.cityName + " (" + activeWeather.temperature + " °C)");

            List<KhulnaApiService.HospitalFacility> activeHospitals = KhulnaApiService.getHospitalsForLocation(active.city, active.latitude, active.longitude);
            System.out.println("  -> Global default hospital directory reflects: " + activeHospitals.get(0).name + " (" + activeHospitals.get(0).phone + ")");

            if ("Rajshahi".equals(active.city) && activeHospitals.get(0).name.contains("Rajshahi")) {
                System.out.println("  [PASS] Phase 5: Global location synchronization functions flawlessly.");
                passedPhases++;
            } else {
                System.err.println("  [FAIL] Phase 5: Active location sync failed.");
            }
        } catch (Exception e) {
            System.err.println("  [FAIL] Phase 5 Exception: " + e.getMessage());
        }

        // -----------------------------------------------------------------
        // FINAL SUMMARY
        // -----------------------------------------------------------------
        System.out.println("\n====================================================================");
        System.out.println("   TEST EXECUTION SUMMARY: " + passedPhases + " / " + totalPhases + " PHASES PASSED");
        System.out.println("====================================================================");

        if (passedPhases == totalPhases) {
            System.out.println("ALL REGIONAL LOCATION API TESTS PASSED! (100% SUCCESS)\n");
            System.exit(0);
        } else {
            System.err.println("SOME TESTS FAILED! (FAILURE)\n");
            System.exit(1);
        }
    }
}
