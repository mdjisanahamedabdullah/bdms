package com.bdms.service;

import com.bdms.model.Donor;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Service to export donor records to standard CSV (Excel-compatible).
 */
public class ExportService {

    public static boolean exportDonorsToCSV(List<Donor> donors, File targetFile) {
        try (FileOutputStream fos = new FileOutputStream(targetFile);
             OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
             BufferedWriter writer = new BufferedWriter(osw)) {

            // Write UTF-8 BOM so Microsoft Excel opens it correctly
            fos.write(0xEF);
            fos.write(0xBB);
            fos.write(0xBF);

            // Write CSV Header
            writer.write("Donor ID,Donor Code,Name,Blood Group,Gender,Age,Phone,Email,City,Address,Last Donation Date,Eligibility Status,Days Since Last Donation,Notes");
            writer.newLine();

            // Write Rows
            for (Donor d : donors) {
                StringBuilder row = new StringBuilder();
                row.append(d.getId()).append(",");
                row.append(escapeCSV(d.getDonorCode())).append(",");
                row.append(escapeCSV(d.getName())).append(",");
                row.append(escapeCSV(d.getBloodGroup())).append(",");
                row.append(escapeCSV(d.getGender())).append(",");
                row.append(d.getAge()).append(",");
                row.append(escapeCSV(d.getPhone())).append(",");
                row.append(escapeCSV(d.getEmail() != null ? d.getEmail() : "")).append(",");
                row.append(escapeCSV(d.getCity())).append(",");
                row.append(escapeCSV(d.getAddress() != null ? d.getAddress() : "")).append(",");
                row.append(escapeCSV(d.getLastDonationDate() != null ? d.getLastDonationDate().toString() : "Never")).append(",");
                row.append(escapeCSV(d.isEligible() ? "Eligible" : "Ineligible")).append(",");
                row.append(d.getDaysSinceLastDonation() >= 0 ? d.getDaysSinceLastDonation() : "").append(",");
                row.append(escapeCSV(d.getMedicalNotes() != null ? d.getMedicalNotes() : ""));

                writer.write(row.toString());
                writer.newLine();
            }

            writer.flush();
            return true;
        } catch (IOException e) {
            System.err.println("[ExportService] Error exporting CSV: " + e.getMessage());
            return false;
        }
    }

    private static String escapeCSV(String value) {
        if (value == null) return "\"\"";
        String clean = value.replace("\"", "\"\"");
        if (clean.contains(",") || clean.contains("\n") || clean.contains("\"")) {
            return "\"" + clean + "\"";
        }
        return "\"" + clean + "\"";
    }
}
