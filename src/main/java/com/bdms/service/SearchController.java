package com.bdms.service;

import com.bdms.model.Donor;

import java.util.List;

/**
 * Controller class to handle donor search operations.
 * Explicitly identified in the BDMS Project Proposal.
 */
public class SearchController {

    private final DonorService donorService;

    public SearchController() {
        this.donorService = new DonorService();
    }

    public SearchController(DonorService donorService) {
        this.donorService = donorService;
    }

    /**
     * Executes filtered search based on criteria from UI components.
     */
    public List<Donor> performSearch(String bloodGroup, String location, String query, String eligibility) {
        return donorService.searchDonors(bloodGroup, location, query, eligibility);
    }

    /**
     * Finds emergency donors for a specific blood group and location.
     */
    public List<Donor> findEmergencyDonors(String patientBloodGroup, String location) {
        return donorService.findEmergencyMatches(patientBloodGroup, location);
    }
}
