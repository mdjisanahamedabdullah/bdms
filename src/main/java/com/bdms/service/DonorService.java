package com.bdms.service;

import com.bdms.dao.DonorDAO;
import com.bdms.model.BloodGroupCompatibility;
import com.bdms.model.Donor;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Business Logic Service for BDMS.
 * Implements validation, eligibility evaluation, and emergency donor matching.
 */
public class DonorService {

    private final DonorDAO donorDAO;

    public DonorService() {
        this.donorDAO = new DonorDAO();
    }

    public DonorService(DonorDAO donorDAO) {
        this.donorDAO = donorDAO;
    }

    public ValidationResult validateDonor(Donor donor) {
        if (donor.getName() == null || donor.getName().trim().isEmpty()) {
            return new ValidationResult(false, "Donor name cannot be empty.");
        }
        if (donor.getName().trim().length() < 2) {
            return new ValidationResult(false, "Donor name must be at least 2 characters.");
        }

        if (donor.getBloodGroup() == null || donor.getBloodGroup().trim().isEmpty()) {
            return new ValidationResult(false, "Please select a valid Blood Group.");
        }

        if (donor.getAge() < 18 || donor.getAge() > 65) {
            return new ValidationResult(false, "Donor age must be between 18 and 65 years (Standard WHO Blood Donor Criteria).");
        }

        if (donor.getPhone() == null || donor.getPhone().trim().isEmpty()) {
            return new ValidationResult(false, "Contact phone number is required.");
        }

        String phoneClean = donor.getPhone().replaceAll("[\\s\\-\\(\\)]", "");
        if (phoneClean.length() < 7 || phoneClean.length() > 15) {
            return new ValidationResult(false, "Phone number format appears invalid (expected 7-15 digits).");
        }

        if (donor.getCity() == null || donor.getCity().trim().isEmpty()) {
            return new ValidationResult(false, "City / Location is required.");
        }

        if (donor.getLastDonationDate() != null) {
            if (donor.getLastDonationDate().isAfter(LocalDate.now())) {
                return new ValidationResult(false, "Last donation date cannot be in the future.");
            }
        }

        return new ValidationResult(true, "Validation passed.");
    }

    public boolean registerDonor(Donor donor) {
        if (donor.getDonorCode() == null || donor.getDonorCode().trim().isEmpty()) {
            donor.setDonorCode(donorDAO.generateNextDonorCode());
        }
        return donorDAO.insertDonor(donor);
    }

    public boolean updateDonor(Donor donor) {
        return donorDAO.updateDonor(donor);
    }

    public boolean deleteDonor(int id) {
        return donorDAO.deleteDonor(id);
    }

    public List<Donor> getAllDonors() {
        return donorDAO.getAllDonors();
    }

    public List<Donor> searchDonors(String bloodGroup, String city, String keyword, String eligibilityFilter) {
        return donorDAO.searchDonors(bloodGroup, city, keyword, eligibilityFilter);
    }

    /**
     * Emergency Match Finder:
     * Finds all donors whose blood type is medically compatible with recipientGroup,
     * filters to those who are currently eligible, and prioritizes same-city donors!
     */
    public List<Donor> findEmergencyMatches(String recipientGroup, String targetCity) {
        List<String> compatibleGroups = BloodGroupCompatibility.getCompatibleDonorsFor(recipientGroup);
        if (compatibleGroups.isEmpty()) return Collections.emptyList();

        List<Donor> allDonors = donorDAO.getAllDonors();
        return allDonors.stream()
                .filter(d -> compatibleGroups.contains(d.getBloodGroup()))
                .filter(Donor::isEligible)
                .sorted((d1, d2) -> {
                    // Prioritize exact city match first (case-insensitive and substring match)
                    boolean d1CityMatch = targetCity != null && !targetCity.trim().isEmpty() 
                            && (d1.getCity().equalsIgnoreCase(targetCity.trim()) || d1.getCity().toLowerCase().contains(targetCity.trim().toLowerCase()));
                    boolean d2CityMatch = targetCity != null && !targetCity.trim().isEmpty() 
                            && (d2.getCity().equalsIgnoreCase(targetCity.trim()) || d2.getCity().toLowerCase().contains(targetCity.trim().toLowerCase()));
                    if (d1CityMatch && !d2CityMatch) return -1;
                    if (!d1CityMatch && d2CityMatch) return 1;

                    // Then prioritize exact blood group match over generic compatible
                    boolean d1ExactBg = d1.getBloodGroup().equalsIgnoreCase(recipientGroup);
                    boolean d2ExactBg = d2.getBloodGroup().equalsIgnoreCase(recipientGroup);
                    if (d1ExactBg && !d2ExactBg) return -1;
                    if (!d1ExactBg && d2ExactBg) return 1;

                    return Long.compare(d2.getDaysSinceLastDonation(), d1.getDaysSinceLastDonation());
                })
                .collect(Collectors.toList());
    }

    public List<String> getDistinctCities() {
        return donorDAO.getDistinctCities();
    }

    public static class ValidationResult {
        public final boolean valid;
        public final String message;

        public ValidationResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }
    }
}
