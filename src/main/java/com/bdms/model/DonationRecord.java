package com.bdms.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Model representing an individual Blood Donation event.
 */
public class DonationRecord {
    private int id;
    private int donorId;
    private String donorName;
    private String bloodGroup;
    private LocalDate donationDate;
    private String hospitalName;
    private String recipientName;
    private int unitsDonated;
    private String remarks;
    private LocalDateTime recordedAt;

    public DonationRecord() {
        this.donationDate = LocalDate.now();
        this.unitsDonated = 1;
        this.recordedAt = LocalDateTime.now();
    }

    public DonationRecord(int id, int donorId, String donorName, String bloodGroup,
                          LocalDate donationDate, String hospitalName, String recipientName,
                          int unitsDonated, String remarks, LocalDateTime recordedAt) {
        this.id = id;
        this.donorId = donorId;
        this.donorName = donorName;
        this.bloodGroup = bloodGroup;
        this.donationDate = donationDate;
        this.hospitalName = hospitalName;
        this.recipientName = recipientName;
        this.unitsDonated = unitsDonated;
        this.remarks = remarks;
        this.recordedAt = recordedAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getDonorId() { return donorId; }
    public void setDonorId(int donorId) { this.donorId = donorId; }

    public String getDonorName() { return donorName; }
    public void setDonorName(String donorName) { this.donorName = donorName; }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }

    public LocalDate getDonationDate() { return donationDate; }
    public void setDonationDate(LocalDate donationDate) { this.donationDate = donationDate; }

    public String getHospitalName() { return hospitalName; }
    public void setHospitalName(String hospitalName) { this.hospitalName = hospitalName; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public int getUnitsDonated() { return unitsDonated; }
    public void setUnitsDonated(int unitsDonated) { this.unitsDonated = unitsDonated; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
}
