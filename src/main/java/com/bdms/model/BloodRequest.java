package com.bdms.model;

import java.time.LocalDateTime;

/**
 * Model representing an Emergency Blood Request from a hospital or patient.
 */
public class BloodRequest {
    private int id;
    private String patientName;
    private String bloodGroup;
    private int unitsNeeded;
    private String hospital;
    private String city;
    private String contactPhone;
    private String urgency; // Critical, Urgent, Normal
    private String status;  // Pending, Fulfilled, Cancelled
    private LocalDateTime requestDate;

    public BloodRequest() {
        this.unitsNeeded = 1;
        this.urgency = "Urgent";
        this.status = "Pending";
        this.requestDate = LocalDateTime.now();
    }

    public BloodRequest(int id, String patientName, String bloodGroup, int unitsNeeded,
                        String hospital, String city, String contactPhone,
                        String urgency, String status, LocalDateTime requestDate) {
        this.id = id;
        this.patientName = patientName;
        this.bloodGroup = bloodGroup;
        this.unitsNeeded = unitsNeeded;
        this.hospital = hospital;
        this.city = city;
        this.contactPhone = contactPhone;
        this.urgency = urgency;
        this.status = status;
        this.requestDate = requestDate;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }

    public int getUnitsNeeded() { return unitsNeeded; }
    public void setUnitsNeeded(int unitsNeeded) { this.unitsNeeded = unitsNeeded; }

    public String getHospital() { return hospital; }
    public void setHospital(String hospital) { this.hospital = hospital; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public String getUrgency() { return urgency; }
    public void setUrgency(String urgency) { this.urgency = urgency; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getRequestDate() { return requestDate; }
    public void setRequestDate(LocalDateTime requestDate) { this.requestDate = requestDate; }
}
