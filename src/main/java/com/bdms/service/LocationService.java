package com.bdms.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Service providing real-time IP Geolocation detection, hospital landmark presets,
 * local address geocoding, and Haversine spherical distance calculations for BDMS.
 */
public class LocationService {

    private static final String IPWHOIS_URL = "https://ipwho.is/";
    private static final String IPAPI_URL = "http://ip-api.com/json/";

    // Default reference location (Khulna City Center, Bangladesh)
    public static final double DEFAULT_LAT = 22.8456;
    public static final double DEFAULT_LON = 89.5403;
    public static final String DEFAULT_CITY = "Khulna";

    // Central active location state shared across application panels
    private static volatile GeoLocation activeLocation = new GeoLocation("Khulna City Center, Bangladesh", DEFAULT_LAT, DEFAULT_LON, "Default Location");

    public static GeoLocation getActiveLocation() {
        return activeLocation;
    }

    public static void setActiveLocation(GeoLocation loc) {
        if (loc != null) activeLocation = loc;
    }

    /**
     * Resolves the primary Bangladesh district name from location name or coordinates.
     */
    public static String resolveDistrictName(String locationName, double lat, double lon) {
        if (locationName != null && !locationName.trim().isEmpty()) {
            String lower = locationName.toLowerCase().trim();
            if (lower.contains("dhaka")) return "Dhaka";
            if (lower.contains("chittagong") || lower.contains("chattogram")) return "Chittagong";
            if (lower.contains("rajshahi")) return "Rajshahi";
            if (lower.contains("khulna")) return "Khulna";
            if (lower.contains("sylhet")) return "Sylhet";
            if (lower.contains("barisal") || lower.contains("barishal")) return "Barisal";
            if (lower.contains("rangpur")) return "Rangpur";
            if (lower.contains("mymensingh")) return "Mymensingh";
            if (lower.contains("bogra") || lower.contains("bogura")) return "Bogra";
            if (lower.contains("comilla") || lower.contains("cumilla")) return "Comilla";
            if (lower.contains("cox")) return "Cox's Bazar";
            if (lower.contains("jessore") || lower.contains("jashore")) return "Jessore";
            if (lower.contains("gazipur")) return "Gazipur";
            if (lower.contains("narayanganj")) return "Narayanganj";
            if (lower.contains("kushtia")) return "Kushtia";
            if (lower.contains("dinajpur")) return "Dinajpur";
            if (lower.contains("tangail")) return "Tangail";
            if (lower.contains("faridpur")) return "Faridpur";
            if (lower.contains("feni")) return "Feni";
            if (lower.contains("brahmanbaria")) return "Brahmanbaria";
            if (lower.contains("noakhali")) return "Noakhali";
            if (lower.contains("chandpur")) return "Chandpur";
            if (lower.contains("satkhira")) return "Satkhira";
            if (lower.contains("bagerhat")) return "Bagerhat";
            if (lower.contains("patuakhali")) return "Patuakhali";
            if (lower.contains("bhola")) return "Bhola";
            if (lower.contains("pabna")) return "Pabna";
            if (lower.contains("sirajganj")) return "Sirajganj";
            if (lower.contains("jamalpur")) return "Jamalpur";
            if (lower.contains("netrokona")) return "Netrokona";
            if (lower.contains("kurigram")) return "Kurigram";
            if (lower.contains("nilphamari") || lower.contains("saidpur")) return "Nilphamari";
        }

        // Coordinate-based approximate snapping if name doesn't contain district
        if (lat >= 23.5 && lat <= 24.1 && lon >= 90.1 && lon <= 90.6) return "Dhaka";
        if (lat >= 22.1 && lat <= 22.6 && lon >= 91.6 && lon <= 92.0) return "Chittagong";
        if (lat >= 24.2 && lat <= 24.6 && lon >= 88.4 && lon <= 88.8) return "Rajshahi";
        if (lat >= 22.7 && lat <= 23.0 && lon >= 89.4 && lon <= 89.7) return "Khulna";
        if (lat >= 24.7 && lat <= 25.1 && lon >= 91.6 && lon <= 92.1) return "Sylhet";
        if (lat >= 22.5 && lat <= 22.9 && lon >= 90.1 && lon <= 90.6) return "Barisal";
        if (lat >= 25.5 && lat <= 26.0 && lon >= 89.0 && lon <= 89.5) return "Rangpur";
        if (lat >= 24.5 && lat <= 24.9 && lon >= 90.2 && lon <= 90.6) return "Mymensingh";

        return DEFAULT_CITY;
    }

    /**
     * Data Transfer Object representing a detected or selected geographic location.
     */
    public static class GeoLocation {
        public String ip = "127.0.0.1";
        public String city = "Khulna";
        public String region = "Khulna Division";
        public String country = "Bangladesh";
        public double latitude = DEFAULT_LAT;
        public double longitude = DEFAULT_LON;
        public String source = "Default Preset (Khulna)";
        public boolean isSuccess = true;

        public GeoLocation() {}

        public GeoLocation(String city, double lat, double lon, String source) {
            this.city = city;
            this.latitude = lat;
            this.longitude = lon;
            this.source = source;
            this.isSuccess = true;
        }

        public String getFormattedCoordinates() {
            String latDir = latitude >= 0 ? "N" : "S";
            String lonDir = longitude >= 0 ? "E" : "W";
            return String.format(Locale.US, "%.4f° %s, %.4f° %s", Math.abs(latitude), latDir, Math.abs(longitude), lonDir);
        }

        public String getDisplayName() {
            return city + (region != null && !region.isEmpty() && !region.equals(city) ? ", " + region : "");
        }

        @Override
        public String toString() {
            return getDisplayName() + " [" + getFormattedCoordinates() + "]";
        }
    }

    /**
     * Named landmark preset (e.g. Hospital, City Center, Emergency Clinic).
     */
    public static class LocationPreset {
        public final String name;
        public final String category; // Hospital, Landmark, City
        public final String city;
        public final double latitude;
        public final double longitude;

        public LocationPreset(String name, String category, String city, double latitude, double longitude) {
            this.name = name;
            this.category = category;
            this.city = city;
            this.latitude = latitude;
            this.longitude = longitude;
        }

        @Override
        public String toString() {
            return name + " (" + city + ")";
        }
    }

    /**
     * Alias for fetchCurrentIpLocation to detect user's live public IP.
     */
    public static GeoLocation detectCurrentLocation() {
        return fetchCurrentIpLocation();
    }

    /**
     * Detects user's real public location via free IP geolocation REST APIs.
     * Tries primary service (ipwho.is), falls back to secondary (ip-api.com),
     * and gracefully falls back to local Khulna default if offline.
     */
    public static GeoLocation fetchCurrentIpLocation() {
        // 1. Try ipwho.is
        try {
            String json = httpGet(IPWHOIS_URL, 4500);
            if (json != null && json.contains("\"success\":true")) {
                GeoLocation loc = new GeoLocation();
                loc.ip = extractString(json, "ip", "Unknown");
                loc.city = extractString(json, "city", DEFAULT_CITY);
                loc.region = extractString(json, "region", "Khulna Division");
                loc.country = extractString(json, "country", "Bangladesh");
                loc.latitude = extractDouble(json, "latitude", DEFAULT_LAT);
                loc.longitude = extractDouble(json, "longitude", DEFAULT_LON);
                loc.source = "Live IP Geolocation (ipwho.is)";
                loc.isSuccess = true;
                return loc;
            }
        } catch (Exception e) {
            System.err.println("[LocationService] ipwho.is query failed: " + e.getMessage() + ", trying fallback...");
        }

        // 2. Fallback to ip-api.com
        try {
            String json = httpGet(IPAPI_URL, 4500);
            if (json != null && json.contains("\"status\":\"success\"")) {
                GeoLocation loc = new GeoLocation();
                loc.ip = extractString(json, "query", "Unknown");
                loc.city = extractString(json, "city", DEFAULT_CITY);
                loc.region = extractString(json, "regionName", "Khulna Division");
                loc.country = extractString(json, "country", "Bangladesh");
                loc.latitude = extractDouble(json, "lat", DEFAULT_LAT);
                loc.longitude = extractDouble(json, "lon", DEFAULT_LON);
                loc.source = "Live IP Geolocation (ip-api.com)";
                loc.isSuccess = true;
                return loc;
            }
        } catch (Exception e) {
            System.err.println("[LocationService] ip-api.com query failed: " + e.getMessage());
        }

        // 3. Fallback to pre-configured regional default
        GeoLocation fallback = new GeoLocation();
        fallback.city = "Khulna";
        fallback.region = "Khulna Division";
        fallback.country = "Bangladesh";
        fallback.latitude = DEFAULT_LAT;
        fallback.longitude = DEFAULT_LON;
        fallback.source = "Offline Regional Fallback (Khulna Center)";
        fallback.isSuccess = false;
        return fallback;
    }

    /**
     * Calculates the great-circle spherical distance in kilometers between two GPS coordinates
     * using the Haversine formula:
     * a = sin²(Δφ/2) + cos φ1 ⋅ cos φ2 ⋅ sin²(Δλ/2)
     * c = 2 ⋅ atan2( √a, √(1−a) )
     * d = R ⋅ c
     * where R = 6,371 km (Earth's mean radius).
     */
    public static double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        if (Math.abs(lat1) < 0.0001 || Math.abs(lon1) < 0.0001 || Math.abs(lat2) < 0.0001 || Math.abs(lon2) < 0.0001) {
            return -1.0; // Invalid coordinates
        }

        final double R = 6371.0; // Earth mean radius in kilometers

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double rLat1 = Math.toRadians(lat1);
        double rLat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0)
                 + Math.cos(rLat1) * Math.cos(rLat2)
                 * Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0);

        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));

        double dist = R * c;
        return Math.round(dist * 10.0) / 10.0; // Round to 1 decimal place
    }

    /**
     * Returns curated hospital and regional location presets across Bangladesh.
     */
    public static List<LocationPreset> getPredefinedLocationPresets() {
        List<LocationPreset> list = new ArrayList<>();

        // 1. Khulna Division
        list.add(new LocationPreset("Khulna Medical College Hospital (KMCH)", "Hospital", "Khulna", 22.8375, 89.5401));
        list.add(new LocationPreset("Shahid Sheikh Abu Naser Specialized Hospital", "Hospital", "Khulna", 22.8480, 89.5320));
        list.add(new LocationPreset("Gazi Medical College Hospital", "Hospital", "Khulna", 22.8182, 89.5398));
        list.add(new LocationPreset("Khulna District General Hospital (Sadar Hospital)", "Hospital", "Khulna", 22.8150, 89.5600));
        list.add(new LocationPreset("Khulna City Medical College Hospital", "Hospital", "Khulna", 22.8683, 89.5186));
        list.add(new LocationPreset("Shibbari More City Center", "Landmark", "Khulna", 22.8211, 89.5539));
        list.add(new LocationPreset("Jessore 250 Bed General Hospital", "Hospital", "Jessore", 23.1664, 89.2081));
        list.add(new LocationPreset("Kushtia 250 Bed General Hospital", "Hospital", "Kushtia", 23.9013, 89.1205));
        list.add(new LocationPreset("Satkhira Medical College Hospital", "Hospital", "Satkhira", 22.7185, 89.0710));
        list.add(new LocationPreset("Bagerhat Sadar Hospital", "Hospital", "Bagerhat", 22.6602, 89.7895));

        // 2. Dhaka Division
        list.add(new LocationPreset("Dhaka Medical College Hospital (DMCH)", "Hospital", "Dhaka", 23.7259, 90.3976));
        list.add(new LocationPreset("BSMMU (PG Hospital) Dhaka", "Hospital", "Dhaka", 23.7388, 90.3957));
        list.add(new LocationPreset("Kurmitola General Hospital", "Hospital", "Dhaka", 23.8210, 90.4130));
        list.add(new LocationPreset("Dhanmondi Central Area", "Landmark", "Dhaka", 23.7509, 90.3742));
        list.add(new LocationPreset("Uttara Sector 10 Hub", "Landmark", "Dhaka", 23.8759, 90.3795));
        list.add(new LocationPreset("Mirpur-10 Circle", "Landmark", "Dhaka", 23.8069, 90.3687));
        list.add(new LocationPreset("Gulshan-2 Circle", "Landmark", "Dhaka", 23.7925, 90.4078));
        list.add(new LocationPreset("Shaheed Tajuddin Ahmad Medical College", "Hospital", "Gazipur", 23.9989, 90.4203));
        list.add(new LocationPreset("Narayanganj 300 Bed Hospital (Khanpur)", "Hospital", "Narayanganj", 23.6238, 90.4990));
        list.add(new LocationPreset("Tangail General Hospital", "Hospital", "Tangail", 24.2513, 89.9167));
        list.add(new LocationPreset("Bangabandhu Sheikh Mujib MCH Faridpur", "Hospital", "Faridpur", 23.6070, 89.8429));

        // 3. Chittagong Division
        list.add(new LocationPreset("Chittagong Medical College Hospital (CMCH)", "Hospital", "Chittagong", 22.3598, 91.8216));
        list.add(new LocationPreset("Agrabad Commercial Area", "Landmark", "Chittagong", 22.3275, 91.8122));
        list.add(new LocationPreset("GEC Circle Nasirabad", "Landmark", "Chittagong", 22.3592, 91.8215));
        list.add(new LocationPreset("Cox's Bazar 250 Bed District Sadar Hospital", "Hospital", "Cox's Bazar", 21.4435, 91.9840));
        list.add(new LocationPreset("Comilla Medical College Hospital", "Hospital", "Comilla", 23.4607, 91.1809));
        list.add(new LocationPreset("Feni 250 Bed District Sadar Hospital", "Hospital", "Feni", 23.0159, 91.3976));
        list.add(new LocationPreset("Brahmanbaria 250 Bed District Hospital", "Hospital", "Brahmanbaria", 23.9608, 91.1115));
        list.add(new LocationPreset("Abdul Malek Ukil Medical College", "Hospital", "Noakhali", 22.8696, 91.0991));

        // 4. Rajshahi Division
        list.add(new LocationPreset("Rajshahi Medical College Hospital (RMCH)", "Hospital", "Rajshahi", 24.3705, 88.5831));
        list.add(new LocationPreset("Motihar University Area", "Landmark", "Rajshahi", 24.3636, 88.6284));
        list.add(new LocationPreset("Shaheed Ziaur Rahman MCH Bogra", "Hospital", "Bogra", 24.8465, 89.3730));
        list.add(new LocationPreset("Pabna 250 Bed General Hospital", "Hospital", "Pabna", 24.0117, 89.2444));

        // 5. Sylhet Division
        list.add(new LocationPreset("Sylhet MAG Osmani Medical College", "Hospital", "Sylhet", 24.8996, 91.8596));
        list.add(new LocationPreset("Zindabazar Point Central", "Landmark", "Sylhet", 24.8949, 91.8687));
        list.add(new LocationPreset("Moulvibazar 250 Bed Hospital", "Hospital", "Moulvibazar", 24.4829, 91.7774));
        list.add(new LocationPreset("Habiganj 250 Bed District Hospital", "Hospital", "Habiganj", 24.3749, 91.4155));

        // 6. Barisal Division
        list.add(new LocationPreset("Barisal Sher-e-Bangla Medical College (SBMCH)", "Hospital", "Barisal", 22.6896, 90.3547));
        list.add(new LocationPreset("Band Road River View", "Landmark", "Barisal", 22.7010, 90.3535));
        list.add(new LocationPreset("Patuakhali Medical College Hospital", "Hospital", "Patuakhali", 22.3596, 90.3299));
        list.add(new LocationPreset("Bhola 250 Bed District Sadar Hospital", "Hospital", "Bhola", 22.6859, 90.6482));

        // 7. Rangpur Division
        list.add(new LocationPreset("Rangpur Medical College Hospital (RpMCH)", "Hospital", "Rangpur", 25.7533, 89.2435));
        list.add(new LocationPreset("Jahaj Company More Central", "Landmark", "Rangpur", 25.7468, 89.2505));
        list.add(new LocationPreset("M Abdur Rahim Medical College Dinajpur", "Hospital", "Dinajpur", 25.6217, 88.6354));

        // 8. Mymensingh Division
        list.add(new LocationPreset("Mymensingh Medical College Hospital (MMCH)", "Hospital", "Mymensingh", 24.7471, 90.4203));
        list.add(new LocationPreset("Ganginar Par Commercial Point", "Landmark", "Mymensingh", 24.7577, 90.4065));
        list.add(new LocationPreset("Jamalpur 250 Bed General Hospital", "Hospital", "Jamalpur", 24.9375, 89.9377));

        return list;
    }

    /**
     * Resolves approximate GPS coordinates based on donor's city and street address
     * using the built-in geographic dictionary.
     */
    public static double[] geocodeAddress(String city, String address) {
        String c = (city != null) ? city.trim().toLowerCase() : "";
        String a = (address != null) ? address.trim().toLowerCase() : "";

        // Specific Khulna Neighborhoods
        if (c.contains("khulna") || a.contains("khulna")) {
            if (a.contains("boyra") || a.contains("kmch")) return new double[]{22.8375, 89.5401};
            if (a.contains("sonadanga") || a.contains("gazi")) return new double[]{22.8182, 89.5398};
            if (a.contains("daulatpur")) return new double[]{22.8683, 89.5186};
            if (a.contains("khalishpur")) return new double[]{22.8524, 89.5342};
            if (a.contains("gollamari")) return new double[]{22.8025, 89.5358};
            if (a.contains("shibbari")) return new double[]{22.8211, 89.5539};
            if (a.contains("rupsha")) return new double[]{22.7981, 89.5786};
            if (a.contains("mujgunni") || a.contains("abu naser")) return new double[]{22.8480, 89.5320};
            if (a.contains("fulbarigate") || a.contains("kuet")) return new double[]{22.9002, 89.5020};
            if (a.contains("phultala")) return new double[]{22.9750, 89.4667};
            if (a.contains("batiaghata")) return new double[]{22.7417, 89.5167};
            if (a.contains("dumuria")) return new double[]{22.8083, 89.4250};
            // Default Khulna with subtle deterministic jitter
            int hash = Math.abs((city + address).hashCode());
            double jLat = ((hash % 100) - 50) * 0.0003;
            double jLon = (((hash / 100) % 100) - 50) * 0.0003;
            return new double[]{DEFAULT_LAT + jLat, DEFAULT_LON + jLon};
        }

        // Dhaka Division
        if (c.contains("dhaka") || a.contains("dhaka")) {
            if (a.contains("dhanmondi")) return new double[]{23.7509, 90.3742};
            if (a.contains("uttara")) return new double[]{23.8759, 90.3795};
            if (a.contains("gulshan") || a.contains("banani")) return new double[]{23.7925, 90.4078};
            if (a.contains("mirpur")) return new double[]{23.8069, 90.3687};
            if (a.contains("mohammadpur")) return new double[]{23.7658, 90.3584};
            if (a.contains("motijheel")) return new double[]{23.7330, 90.4172};
            if (a.contains("savar")) return new double[]{23.8442, 90.2588};
            if (a.contains("dmch") || a.contains("medical")) return new double[]{23.7259, 90.3976};
            return new double[]{23.8103, 90.4125};
        }
        if (c.contains("gazipur") || a.contains("gazipur")) return new double[]{23.9989, 90.4203};
        if (c.contains("narayanganj") || a.contains("narayanganj")) return new double[]{23.6238, 90.4990};
        if (c.contains("tangail") || a.contains("tangail")) return new double[]{24.2513, 89.9167};
        if (c.contains("faridpur") || a.contains("faridpur")) return new double[]{23.6070, 89.8429};
        if (c.contains("narsingdi") || a.contains("narsingdi")) return new double[]{23.9226, 90.7177};
        if (c.contains("gopalganj") || a.contains("gopalganj")) return new double[]{23.0051, 89.8266};

        // Chittagong Division
        if (c.contains("chittagong") || c.contains("chattogram") || a.contains("chittagong")) {
            if (a.contains("agrabad")) return new double[]{22.3275, 91.8122};
            if (a.contains("gec") || a.contains("nasirabad")) return new double[]{22.3592, 91.8215};
            if (a.contains("panchlaish")) return new double[]{22.3650, 91.8320};
            if (a.contains("halishahar")) return new double[]{22.3450, 91.7850};
            if (a.contains("cmch") || a.contains("medical")) return new double[]{22.3598, 91.8216};
            return new double[]{22.3569, 91.7832};
        }
        if (c.contains("cox's bazar") || c.contains("coxs bazar") || a.contains("cox")) return new double[]{21.4435, 91.9840};
        if (c.contains("comilla") || c.contains("cumilla") || a.contains("comilla")) return new double[]{23.4607, 91.1809};
        if (c.contains("feni") || a.contains("feni")) return new double[]{23.0159, 91.3976};
        if (c.contains("brahmanbaria") || a.contains("brahmanbaria")) return new double[]{23.9608, 91.1115};
        if (c.contains("noakhali") || a.contains("noakhali")) return new double[]{22.8696, 91.0991};
        if (c.contains("chandpur") || a.contains("chandpur")) return new double[]{23.2333, 90.6667};

        // Khulna Division (other districts)
        if (c.contains("jessore") || c.contains("jashore") || a.contains("jessore")) return new double[]{23.1664, 89.2081};
        if (c.contains("kushtia") || a.contains("kushtia")) return new double[]{23.9013, 89.1205};
        if (c.contains("satkhira") || a.contains("satkhira")) return new double[]{22.7185, 89.0710};
        if (c.contains("bagerhat") || a.contains("bagerhat")) return new double[]{22.6602, 89.7895};
        if (c.contains("jhenaidah") || a.contains("jhenaidah")) return new double[]{23.5450, 89.1726};
        if (c.contains("chuadanga") || a.contains("chuadanga")) return new double[]{23.6402, 88.8418};
        if (c.contains("magura") || a.contains("magura")) return new double[]{23.4873, 89.4198};
        if (c.contains("narail") || a.contains("narail")) return new double[]{23.1725, 89.5127};

        // Rajshahi Division
        if (c.contains("rajshahi") || a.contains("rajshahi")) {
            if (a.contains("kazihata") || a.contains("rmch")) return new double[]{24.3705, 88.5831};
            if (a.contains("motihar")) return new double[]{24.3636, 88.6284};
            return new double[]{24.3745, 88.6042};
        }
        if (c.contains("bogra") || c.contains("bogura") || a.contains("bogra")) return new double[]{24.8465, 89.3730};
        if (c.contains("pabna") || a.contains("pabna")) return new double[]{24.0117, 89.2444};
        if (c.contains("sirajganj") || a.contains("sirajganj")) return new double[]{24.4534, 89.7008};
        if (c.contains("naogaon") || a.contains("naogaon")) return new double[]{24.8103, 88.9414};
        if (c.contains("natore") || a.contains("natore")) return new double[]{24.4102, 88.9799};

        // Sylhet Division
        if (c.contains("sylhet") || a.contains("sylhet")) {
            if (a.contains("amberkhana")) return new double[]{24.9036, 91.8681};
            if (a.contains("zindabazar")) return new double[]{24.8949, 91.8687};
            if (a.contains("uposhohor")) return new double[]{24.8825, 91.8812};
            if (a.contains("osmani") || a.contains("medical")) return new double[]{24.8996, 91.8596};
            return new double[]{24.8949, 91.8687};
        }
        if (c.contains("moulvibazar") || a.contains("moulvibazar")) return new double[]{24.4829, 91.7774};
        if (c.contains("habiganj") || a.contains("habiganj")) return new double[]{24.3749, 91.4155};
        if (c.contains("sunamganj") || a.contains("sunamganj")) return new double[]{25.0658, 91.4073};

        // Barisal Division
        if (c.contains("barisal") || c.contains("barishal") || a.contains("barisal")) {
            if (a.contains("sbmch") || a.contains("medical")) return new double[]{22.6896, 90.3547};
            return new double[]{22.7010, 90.3535};
        }
        if (c.contains("patuakhali") || a.contains("patuakhali")) return new double[]{22.3596, 90.3299};
        if (c.contains("bhola") || a.contains("bhola")) return new double[]{22.6859, 90.6482};
        if (c.contains("pirojpur") || a.contains("pirojpur")) return new double[]{22.5841, 89.9720};
        if (c.contains("jhalokathi") || a.contains("jhalokathi")) return new double[]{22.6406, 90.1987};

        // Rangpur Division
        if (c.contains("rangpur") || a.contains("rangpur")) {
            if (a.contains("dhap") || a.contains("rpmch")) return new double[]{25.7533, 89.2435};
            return new double[]{25.7439, 89.2752};
        }
        if (c.contains("dinajpur") || a.contains("dinajpur")) return new double[]{25.6217, 88.6354};
        if (c.contains("kurigram") || a.contains("kurigram")) return new double[]{25.8054, 89.6362};
        if (c.contains("gaibandha") || a.contains("gaibandha")) return new double[]{25.3288, 89.5406};
        if (c.contains("saidpur") || c.contains("nilphamari")) return new double[]{25.7785, 88.8917};

        // Mymensingh Division
        if (c.contains("mymensingh") || a.contains("mymensingh")) {
            if (a.contains("charpara") || a.contains("mmch")) return new double[]{24.7471, 90.4203};
            if (a.contains("ganginar")) return new double[]{24.7577, 90.4065};
            return new double[]{24.7471, 90.4203};
        }
        if (c.contains("jamalpur") || a.contains("jamalpur")) return new double[]{24.9375, 89.9377};
        if (c.contains("netrokona") || a.contains("netrokona")) return new double[]{24.8770, 90.7279};
        if (c.contains("sherpur") || a.contains("sherpur")) return new double[]{25.0205, 90.0153};

        // Default Khulna Center
        return new double[]{DEFAULT_LAT, DEFAULT_LON};
    }

    private static String httpGet(String urlStr, int timeoutMs) throws Exception {
        URL url = URI.create(urlStr).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", "BDMS-NearbyDonorRadar/2.0");
        conn.setConnectTimeout(timeoutMs);
        conn.setReadTimeout(timeoutMs);

        int code = conn.getResponseCode();
        if (code != 200) {
            throw new Exception("HTTP " + code);
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

    private static String extractString(String json, String key, String defaultVal) {
        try {
            int idx = json.indexOf("\"" + key + "\":");
            if (idx != -1) {
                int start = json.indexOf("\"", idx + key.length() + 3);
                if (start != -1) {
                    int end = json.indexOf("\"", start + 1);
                    if (end != -1) {
                        return json.substring(start + 1, end).trim();
                    }
                }
            }
        } catch (Exception ignored) {}
        return defaultVal;
    }

    private static double extractDouble(String json, String key, double defaultVal) {
        try {
            int idx = json.indexOf("\"" + key + "\":");
            if (idx != -1) {
                int start = idx + key.length() + 3;
                int end = json.indexOf(",", start);
                if (end == -1) end = json.indexOf("}", start);
                String val = json.substring(start, end).replaceAll("[^0-9.\\-]", "").trim();
                return Double.parseDouble(val);
            }
        } catch (Exception ignored) {}
        return defaultVal;
    }
}
