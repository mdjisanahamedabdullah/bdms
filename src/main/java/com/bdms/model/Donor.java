package com.bdms.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Model class representing a Blood Donor.
 * Part of BDMS (Blood Donation Management System).
 */
public class Donor {
    public static final int SAFE_DONATION_GAP_DAYS = 90; // WHO & Bangladesh Red Crescent standard (90 days)

    private int id;
    private String donorCode;
    private String name;
    private String bloodGroup; // A+, A-, B+, B-, AB+, AB-, O+, O-
    private String gender;     // Male, Female, Other
    private int age;
    private String phone;
    private String email;
    private String city;
    private String address;
    private LocalDate lastDonationDate; // null if first time donor
    private boolean available;
    private String medicalNotes;
    private double latitude;
    private double longitude;
    private double distanceKm = -1.0; // Distance in km from searched location (-1 if not calculated)

    public Donor() {
        this.available = true;
    }

    public Donor(int id, String donorCode, String name, String bloodGroup, String gender,
                 int age, String phone, String email, String city, String address,
                 LocalDate lastDonationDate, boolean available, String medicalNotes) {
        this(id, donorCode, name, bloodGroup, gender, age, phone, email, city, address,
             lastDonationDate, available, medicalNotes, 0.0, 0.0);
    }

    public Donor(int id, String donorCode, String name, String bloodGroup, String gender,
                 int age, String phone, String email, String city, String address,
                 LocalDate lastDonationDate, boolean available, String medicalNotes,
                 double latitude, double longitude) {
        this.id = id;
        this.donorCode = donorCode;
        this.name = name;
        this.bloodGroup = bloodGroup;
        this.gender = gender;
        this.age = age;
        this.phone = phone;
        this.email = email;
        this.city = city;
        this.address = address;
        this.lastDonationDate = lastDonationDate;
        this.available = available;
        this.medicalNotes = medicalNotes;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // --- Eligibility Calculation ---

    /**
     * Checks if the donor is eligible to donate blood today.
     * Rule: Must be marked available AND (have never donated OR gap >= 90 days).
     */
    public boolean isEligible() {
        if (!available) {
            return false;
        }
        if (lastDonationDate == null) {
            return true; // First time donor
        }
        long days = ChronoUnit.DAYS.between(lastDonationDate, LocalDate.now());
        return days >= SAFE_DONATION_GAP_DAYS;
    }

    /**
     * Returns the number of days since the donor's last blood donation.
     * Returns -1 if never donated.
     */
    public long getDaysSinceLastDonation() {
        if (lastDonationDate == null) {
            return -1;
        }
        return ChronoUnit.DAYS.between(lastDonationDate, LocalDate.now());
    }

    /**
     * Returns the days remaining until the donor becomes eligible.
     * Returns 0 if already eligible or never donated.
     */
    public long getDaysUntilEligible() {
        if (lastDonationDate == null) {
            return 0;
        }
        long passed = getDaysSinceLastDonation();
        if (passed >= SAFE_DONATION_GAP_DAYS) {
            return 0;
        }
        return SAFE_DONATION_GAP_DAYS - passed;
    }

    /**
     * Human-readable eligibility status string for UI display.
     */
    public String getEligibilityStatusText() {
        if (!available) {
            return "Unavailable (Flagged)";
        }
        if (lastDonationDate == null) {
            return "Eligible (First Time Donor)";
        }
        long passed = getDaysSinceLastDonation();
        if (passed >= SAFE_DONATION_GAP_DAYS) {
            return "Eligible (Donated " + passed + "d ago)";
        }
        long remaining = SAFE_DONATION_GAP_DAYS - passed;
        return "Ineligible (Wait " + remaining + "d)";
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getDonorCode() { return donorCode; }
    public void setDonorCode(String donorCode) { this.donorCode = donorCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public void setLastDonationDate(LocalDate lastDonationDate) { this.lastDonationDate = lastDonationDate; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public String getMedicalNotes() { return medicalNotes; }
    public void setMedicalNotes(String medicalNotes) { this.medicalNotes = medicalNotes; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }

    public boolean hasValidCoordinates() {
        return Math.abs(latitude) > 0.0001 && Math.abs(longitude) > 0.0001;
    }

    public String getFormattedDistance() {
        if (distanceKm < 0) return "--";
        if (distanceKm < 1.0) {
            return String.format("%d m", Math.round(distanceKm * 1000));
        }
        return String.format("%.1f km", distanceKm);
    }

    public String getEstimatedTravelTime() {
        if (distanceKm < 0) return "--";
        if (distanceKm <= 15.0) {
            int mins = (int) Math.round((distanceKm / 25.0) * 60.0) + 3;
            return "~" + Math.max(3, mins) + " min";
        } else {
            int mins = (int) Math.round((distanceKm / 45.0) * 60.0) + 8;
            return "~" + mins + " min";
        }
    }

    @Override
    public String toString() {
        return name + " (" + bloodGroup + ", " + city + ")";
    }
}
