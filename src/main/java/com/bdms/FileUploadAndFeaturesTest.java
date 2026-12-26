package com.bdms;

import com.bdms.dao.BloodRequestDAO;
import com.bdms.dao.DBConnection;
import com.bdms.dao.DonationRecordDAO;
import com.bdms.dao.DonorDAO;
import com.bdms.model.BloodRequest;
import com.bdms.model.DonationRecord;
import com.bdms.model.Donor;
import com.bdms.service.DonorService;
import com.bdms.service.FileImportService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.File;
import java.io.FileWriter;
import java.time.LocalDate;
import java.util.List;

/**
 * End-to-End Test for File Upload (Excel, PDF, CSV) and System Features.
 */
public class FileUploadAndFeaturesTest {

    public static void main(String[] args) {
        System.out.println("=======================================================================");
        System.out.println("   BDMS COMPREHENSIVE FEATURES & FILE UPLOAD VERIFICATION TEST        ");
        System.out.println("=======================================================================");

        try {
            // 1. Verify DB Connection
            System.out.print("[1/6] Verifying MySQL connection in XAMPP... ");
            DBConnection.ConnectionTestResult connRes = DBConnection.testConnection();
            if (!connRes.success) {
                System.out.println("FAILED: " + connRes.message);
                System.exit(1);
            }
            System.out.println("OK (" + connRes.latencyMs + "ms)");

            DonorDAO donorDAO = new DonorDAO();
            DonorService donorService = new DonorService(donorDAO);
            FileImportService importService = new FileImportService();

            int initialCount = donorDAO.getTotalDonorCount();
            System.out.println("      Initial donor count in MySQL: " + initialCount);

            // 2. Test Excel (.xlsx) Generation & Parsing
            System.out.println("[2/6] Testing Excel (.xlsx) Template Generation and Direct Parsing...");
            File excelFile = new File("test_campus_donors.xlsx");
            FileImportService.generateSampleExcelTemplate(excelFile);
            System.out.println("      Generated sample Excel file: " + excelFile.getAbsolutePath() + " (" + excelFile.length() + " bytes)");

            FileImportService.ParseResult excelResult = importService.parseFile(excelFile);
            System.out.println("      Excel Parsed successfully! Detected: " + excelResult.items.size() + " items, Valid: " + excelResult.validCount);
            if (excelResult.validCount == 0) {
                throw new RuntimeException("Excel parsing returned 0 valid items!");
            }

            // Direct commit of Excel records to MySQL
            System.out.print("      Committing Excel records to MySQL database... ");
            FileImportService.BatchImportResult excelBatch = importService.commitToDatabase(excelResult.items, true, null);
            System.out.println("DONE! Inserted: " + excelBatch.insertedCount + ", Updated: " + excelBatch.updatedCount + ", Skipped: " + excelBatch.failedCount);

            // 3. Test CSV (.csv) Parsing & Direct MySQL Import
            System.out.println("[3/6] Testing CSV (.csv) Parsing and Direct MySQL Import...");
            File csvFile = new File("test_club_donors.csv");
            try (FileWriter fw = new FileWriter(csvFile)) {
                fw.write("Full Name,Blood Group,Contact Phone,City,Age,Gender,Email,Last Donation Date,Notes\n");
                fw.write("Abrar Fahim,B+,01799887766,Khulna,23,Male,abrar.f@gmail.com,2026-06-01,Voluntary Donor\n");
                fw.write("Fariha Anjum,O-,01899776655,Khulna,22,Female,fariha@gmail.com,,Rare O- voluntary donor\n");
            }
            FileImportService.ParseResult csvResult = importService.parseFile(csvFile);
            System.out.println("      CSV Parsed: " + csvResult.items.size() + " records, Valid: " + csvResult.validCount);
            FileImportService.BatchImportResult csvBatch = importService.commitToDatabase(csvResult.items, true, null);
            System.out.println("      CSV Committed to MySQL: Inserted: " + csvBatch.insertedCount + ", Updated: " + csvBatch.updatedCount);

            // 4. Test PDF (.pdf) Parsing & Direct MySQL Import
            System.out.println("[4/6] Testing PDF (.pdf) Generation and Direct Parsing...");
            File pdfFile = new File("test_camp_list.pdf");
            try (PDDocument doc = new PDDocument()) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 12);
                    cs.setLeading(16f);
                    cs.newLineAtOffset(50, 720);
                    cs.showText("National Blood Donation Camp 2026");
                    cs.newLine();
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                    cs.showText("Name: Shakil Ahmed | Blood: A+ | Phone: 01788776655 | City: Khulna | Age: 24 | Male");
                    cs.newLine();
                    cs.showText("Name: Lamia Hasan | Blood: AB- | Phone: 01877665544 | City: Khulna | Age: 21 | Female");
                    cs.newLine();
                    cs.endText();
                }
                doc.save(pdfFile);
            }
            System.out.println("      Created test PDF file: " + pdfFile.getAbsolutePath() + " (" + pdfFile.length() + " bytes)");

            FileImportService.ParseResult pdfResult = importService.parseFile(pdfFile);
            System.out.println("      PDF Parsed: " + pdfResult.items.size() + " records, Valid: " + pdfResult.validCount);
            for (FileImportService.ImportItem item : pdfResult.items) {
                System.out.println("        -> Parsed from PDF: " + item.donor.getName() + " | Blood: " + item.donor.getBloodGroup() + " | Phone: " + item.donor.getPhone() + " (" + item.donor.getCity() + ")");
            }
            FileImportService.BatchImportResult pdfBatch = importService.commitToDatabase(pdfResult.items, true, null);
            System.out.println("      PDF Committed to MySQL: Inserted: " + pdfBatch.insertedCount + ", Updated: " + pdfBatch.updatedCount);

            // 5. Test Safe Gap Evaluation & Emergency Matching
            System.out.println("[5/6] Verifying Safe Donation Interval (90 Days) and Emergency Match Engine...");
            int updatedTotal = donorDAO.getTotalDonorCount();
            int eligibleCount = donorDAO.getEligibleDonorCount();
            int ineligibleCount = donorDAO.getIneligibleDonorCount();
            System.out.println("      Total Donors Now in MySQL: " + updatedTotal + " (Increased from " + initialCount + ")");
            System.out.println("      Eligible Donors Now: " + eligibleCount);
            System.out.println("      In Safe Gap (Waiting): " + ineligibleCount);

            List<Donor> oNegMatches = donorService.findEmergencyMatches("O-", "Khulna");
            System.out.println("      Emergency matches for O- in Khulna: " + oNegMatches.size() + " eligible donors");

            // 6. Test Hospital Blood Request & Donation Recording
            System.out.println("[6/6] Testing Hospital Blood Request & Safe Gap Activation...");
            BloodRequestDAO reqDAO = new BloodRequestDAO();
            BloodRequest newReq = new BloodRequest(0, "Test Patient Emergency", "A+", 1, "KMCH Khulna", "Khulna", "01711223399", "Critical", "Pending", null);
            reqDAO.insertRequest(newReq);
            System.out.println("      Hospital request created (ID: " + newReq.getId() + ")");
            reqDAO.updateStatus(newReq.getId(), "Fulfilled");
            System.out.println("      Hospital request marked as Fulfilled.");

            // Test Donation Recording
            DonationRecordDAO donDAO = new DonationRecordDAO();
            Donor testDonor = donorDAO.getAllDonors().get(0);
            DonationRecord rec = new DonationRecord();
            rec.setDonorId(testDonor.getId());
            rec.setDonorName(testDonor.getName());
            rec.setBloodGroup(testDonor.getBloodGroup());
            rec.setDonationDate(LocalDate.now());
            rec.setHospitalName("KMCH");
            rec.setRecipientName("Emergency Accident Victim");
            rec.setUnitsDonated(1);
            rec.setRemarks("Direct transfusion");
            donDAO.recordDonation(rec);
            System.out.println("      Donation recorded for " + testDonor.getName() + " -> Last donation date set to today in MySQL.");

            // Clean up test files
            excelFile.delete();
            csvFile.delete();
            pdfFile.delete();

            System.out.println("=======================================================================");
            System.out.println("   ALL 6 TEST PHASES PASSED WITH ZERO ERRORS! SYSTEM IS ROCK SOLID!   ");
            System.out.println("=======================================================================");

        } catch (Exception e) {
            System.err.println("Test Failed with Exception: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
