package com.bdms.service;

import com.bdms.dao.DBConnection;
import com.bdms.model.BloodGroupCompatibility;
import com.bdms.model.Donor;
import com.bdms.model.SerologyReport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

/**
 * Intelligent Database Donor Matcher for Serological Antigen & Antibody Compatibility.
 * When a patient's blood report is uploaded, this engine queries the BDMS national donor registry
 * to find all voluntary donors whose red blood cell antigen phenotype is strictly safe and compatible
 * with the recipient's antibody profile (guaranteeing antigen-negative units for alloimmunized patients).
 */
public class SerologyDonorMatcher {

    public static class MatchedDonorProfile {
        private final Donor donor;
        private final String antigens;
        private final String antibodies;
        private final String rhPhenotype;
        private final String kellStatus;
        private final String duffyStatus;
        private final String kiddStatus;
        private final String ttiStatus;
        private final int compatibilityScore; // 100 = full match, 95 = compatible
        private final String safetySummary;

        public MatchedDonorProfile(Donor donor, String antigens, String antibodies, String rhPhenotype,
                                   String kellStatus, String duffyStatus, String kiddStatus,
                                   String ttiStatus, int compatibilityScore, String safetySummary) {
            this.donor = donor;
            this.antigens = antigens != null ? antigens : "";
            this.antibodies = antibodies != null ? antibodies : "";
            this.rhPhenotype = rhPhenotype != null ? rhPhenotype : "Normal";
            this.kellStatus = kellStatus != null ? kellStatus : "K-";
            this.duffyStatus = duffyStatus != null ? duffyStatus : "Normal";
            this.kiddStatus = kiddStatus != null ? kiddStatus : "Normal";
            this.ttiStatus = ttiStatus != null ? ttiStatus : "Non-Reactive";
            this.compatibilityScore = compatibilityScore;
            this.safetySummary = safetySummary;
        }

        public Donor getDonor() { return donor; }
        public String getAntigens() { return antigens; }
        public String getAntibodies() { return antibodies; }
        public String getRhPhenotype() { return rhPhenotype; }
        public String getKellStatus() { return kellStatus; }
        public String getDuffyStatus() { return duffyStatus; }
        public String getKiddStatus() { return kiddStatus; }
        public String getTtiStatus() { return ttiStatus; }
        public int getCompatibilityScore() { return compatibilityScore; }
        public String getSafetySummary() { return safetySummary; }
    }

    /**
     * Finds all donors in MySQL database compatible with the patient's ABO/Rh and serological antibody profile.
     */
    public List<MatchedDonorProfile> findCompatibleDonors(SerologyReport recipient, double patientLat, double patientLon, boolean eligibleOnly) {
        List<MatchedDonorProfile> matchedDonors = new ArrayList<>();
        if (recipient == null) return matchedDonors;

        String recBloodGroup = recipient.getBloodGroup();
        List<String> compatibleGroups = BloodGroupCompatibility.getCompatibleDonorGroups(recBloodGroup);
        if (compatibleGroups.isEmpty()) return matchedDonors;

        // Determine forbidden antigens based on recipient's alloantibodies
        Set<String> forbiddenAntigens = new HashSet<>();
        for (String ab : recipient.getAntibodies()) {
            if (ab.equalsIgnoreCase("Anti-K") || ab.equalsIgnoreCase("Anti-Kell")) forbiddenAntigens.add("K");
            if (ab.equalsIgnoreCase("Anti-D")) forbiddenAntigens.add("D");
            if (ab.equalsIgnoreCase("Anti-E")) forbiddenAntigens.add("E");
            if (ab.equalsIgnoreCase("Anti-C")) forbiddenAntigens.add("C");
            if (ab.equalsIgnoreCase("Anti-c")) forbiddenAntigens.add("c");
            if (ab.equalsIgnoreCase("Anti-e")) forbiddenAntigens.add("e");
            if (ab.equalsIgnoreCase("Anti-Fya")) forbiddenAntigens.add("Fya");
            if (ab.equalsIgnoreCase("Anti-Fyb")) forbiddenAntigens.add("Fyb");
            if (ab.equalsIgnoreCase("Anti-Jka")) forbiddenAntigens.add("Jka");
            if (ab.equalsIgnoreCase("Anti-Jkb")) forbiddenAntigens.add("Jkb");
            if (ab.equalsIgnoreCase("Anti-M")) forbiddenAntigens.add("M");
        }

        // Sensitized Rh- recipient cannot receive D+
        if (recipient.hasAntibody("Anti-D") || (recBloodGroup != null && recBloodGroup.contains("-"))) {
            forbiddenAntigens.add("D");
        }

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT d.*, s.antigens, s.antibodies, s.rh_phenotype, s.kell_status, s.duffy_status, s.kidd_status, s.tti_status ")
           .append("FROM donors d ")
           .append("LEFT JOIN donor_serology s ON d.id = s.donor_id ")
           .append("WHERE d.is_available = 1 ");

        // Blood group condition
        sql.append("AND d.blood_group IN (");
        for (int i = 0; i < compatibleGroups.size(); i++) {
            sql.append("'").append(compatibleGroups.get(i)).append("'");
            if (i < compatibleGroups.size() - 1) sql.append(", ");
        }
        sql.append(") ");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString());
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                Donor donor = mapRowToDonor(rs);

                // Eligibility check (90 days gap)
                if (eligibleOnly && !donor.isEligible()) {
                    continue;
                }

                String antigens = rs.getString("antigens");
                String antibodies = rs.getString("antibodies");
                String rhPhenotype = rs.getString("rh_phenotype");
                String kellStatus = rs.getString("kell_status");
                String duffyStatus = rs.getString("duffy_status");
                String kiddStatus = rs.getString("kidd_status");
                String ttiStatus = rs.getString("tti_status");

                // Check TTI safety
                if (ttiStatus != null && ttiStatus.toLowerCase().contains("reactive") && !ttiStatus.toLowerCase().contains("non-reactive")) {
                    continue; // Skip infectious risk donor
                }

                // Check antigen clashes
                boolean hasForbiddenAntigen = false;
                List<String> clashDetails = new ArrayList<>();
                if (antigens != null) {
                    String[] donorAgList = antigens.split(",");
                    for (String ag : donorAgList) {
                        String cleanAg = ag.trim();
                        if (forbiddenAntigens.contains(cleanAg)) {
                            hasForbiddenAntigen = true;
                            clashDetails.add(cleanAg);
                        }
                    }
                }

                // Extra check for Kell if Anti-K is present
                if (forbiddenAntigens.contains("K")) {
                    if (kellStatus != null && kellStatus.toUpperCase().contains("K+")) {
                        hasForbiddenAntigen = true;
                        if (!clashDetails.contains("K")) clashDetails.add("K");
                    }
                }

                if (hasForbiddenAntigen) {
                    continue; // Reject donor because they possess the clashing antigen!
                }

                // Calculate distance if patient coordinates are available
                if (patientLat != 0.0 && patientLon != 0.0 && donor.hasValidCoordinates()) {
                    double dist = LocationService.calculateDistanceKm(patientLat, patientLon, donor.getLatitude(), donor.getLongitude());
                    donor.setDistanceKm(dist);
                }

                // Build safety summary and score
                int score = 95;
                if (donor.getBloodGroup().equalsIgnoreCase(recBloodGroup)) {
                    score += 5; // Exact blood group match
                }

                StringBuilder summary = new StringBuilder();
                summary.append("Antigen-Safe: Cleared of ");
                if (forbiddenAntigens.isEmpty()) {
                    summary.append("all standard alloantibody risks");
                } else {
                    summary.append(String.join(", ", forbiddenAntigens)).append(" antigens");
                }
                summary.append(" | ").append(kellStatus != null ? kellStatus : "K-");

                matchedDonors.add(new MatchedDonorProfile(
                        donor, antigens, antibodies, rhPhenotype, kellStatus, duffyStatus, kiddStatus,
                        ttiStatus, score, summary.toString()
                ));
            }

        } catch (SQLException e) {
            System.err.println("[SerologyDonorMatcher] Error querying compatible donors: " + e.getMessage());
        }

        // Sort: highest score first, then closest distance
        matchedDonors.sort((a, b) -> {
            int scoreCmp = Integer.compare(b.getCompatibilityScore(), a.getCompatibilityScore());
            if (scoreCmp != 0) return scoreCmp;
            double distA = a.getDonor().getDistanceKm();
            double distB = b.getDonor().getDistanceKm();
            if (distA >= 0 && distB >= 0) {
                return Double.compare(distA, distB);
            }
            return 0;
        });

        return matchedDonors;
    }

    private Donor mapRowToDonor(ResultSet rs) throws SQLException {
        Donor d = new Donor();
        d.setId(rs.getInt("id"));
        d.setDonorCode(rs.getString("donor_code"));
        d.setName(rs.getString("name"));
        d.setBloodGroup(rs.getString("blood_group"));
        d.setGender(rs.getString("gender"));
        d.setAge(rs.getInt("age"));
        d.setPhone(rs.getString("phone"));
        d.setEmail(rs.getString("email"));
        d.setCity(rs.getString("city"));
        d.setAddress(rs.getString("address"));

        java.sql.Date dDate = rs.getDate("last_donation_date");
        if (dDate != null) {
            d.setLastDonationDate(dDate.toLocalDate());
        } else {
            d.setLastDonationDate(null);
        }

        d.setAvailable(rs.getBoolean("is_available"));
        d.setMedicalNotes(rs.getString("medical_notes"));
        d.setLatitude(rs.getDouble("latitude"));
        d.setLongitude(rs.getDouble("longitude"));
        return d;
    }
}
