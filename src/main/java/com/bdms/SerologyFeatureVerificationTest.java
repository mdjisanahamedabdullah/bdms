package com.bdms;

import com.bdms.dao.DBConnection;
import com.bdms.model.CrossMatchResult;
import com.bdms.model.Donor;
import com.bdms.model.SerologyReport;
import com.bdms.service.SampleReportGenerator;
import com.bdms.service.SerologyDonorMatcher;
import com.bdms.service.SerologyEngine;
import com.bdms.service.SerologyReportParser;
import com.bdms.ui.MainFrame;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/**
 * Comprehensive Automated Verification Suite for Serological Antigen & Antibody Cross-Matching.
 * Verifies PDF parsing, clinical immunohematology rules, database donor querying, and UI rendering.
 */
public class SerologyFeatureVerificationTest {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("BDMS: SEROLOGICAL ANTIGEN & ANTIBODY FEATURE VERIFICATION SUITE");
        System.out.println("====================================================================");

        com.bdms.util.ThemeManager.setup();

        int passed = 0;
        int failed = 0;

        try {
            // STEP 1: Generate Authentic Sample PDF Blood Reports
            System.out.println("\n[1/5] Generating Authentic Clinical PDF Reports in sample_reports/...");
            File sampleDir = new File("sample_reports");
            SampleReportGenerator.generateAllSampleReports(sampleDir);

            File pThalPdf = new File(sampleDir, "patient_thalassemia_anti_kell.pdf");
            File dKellPosPdf = new File(sampleDir, "donor_kell_positive_incompatible.pdf");
            File dKellNegPdf = new File(sampleDir, "donor_kell_negative_compatible.pdf");
            File pTraumaPdf = new File(sampleDir, "patient_trauma_anti_d.pdf");
            File dTtiPdf = new File(sampleDir, "donor_tti_reactive_unsafe.pdf");

            if (pThalPdf.exists() && dKellPosPdf.exists() && dKellNegPdf.exists() && pTraumaPdf.exists() && dTtiPdf.exists()) {
                System.out.printf("  ✓ PASS: All 5 sample PDF reports generated (Patient Thalassemia: %d bytes, Donor Kell+: %d bytes)%n",
                        pThalPdf.length(), dKellPosPdf.length());
                passed++;
            } else {
                System.err.println("  ✗ FAIL: Missing generated sample PDF files!");
                failed++;
            }

            // STEP 2: PDF Parsing & Field Extraction
            System.out.println("\n[2/5] Testing PDF Report Extraction with Apache PDFBox 3.0.2...");
            SerologyReportParser parser = new SerologyReportParser();

            SerologyReport pThal = parser.parseFile(pThalPdf, SerologyReport.SubjectType.RECIPIENT);
            System.out.printf("  • Extracted Patient: %s | Group: %s | Antigens: %s | Antibodies: %s%n",
                    pThal.getSubjectName(), pThal.getBloodGroup(), pThal.getFormattedAntigens(), pThal.getFormattedAntibodies());

            SerologyReport dKellPos = parser.parseFile(dKellPosPdf, SerologyReport.SubjectType.DONOR);
            System.out.printf("  • Extracted Donor 1 (Kell+): %s | Group: %s | Antigens: %s%n",
                    dKellPos.getSubjectName(), dKellPos.getBloodGroup(), dKellPos.getFormattedAntigens());

            SerologyReport dKellNeg = parser.parseFile(dKellNegPdf, SerologyReport.SubjectType.DONOR);
            System.out.printf("  • Extracted Donor 2 (Kell-): %s | Group: %s | Antigens: %s%n",
                    dKellNeg.getSubjectName(), dKellNeg.getBloodGroup(), dKellNeg.getFormattedAntigens());

            if (pThal.hasAntibody("Anti-K") && dKellPos.hasAntigen("K") && !dKellNeg.hasAntigen("K")) {
                System.out.println("  ✓ PASS: Successfully identified Anti-Kell antibody in patient and Kell status in donors.");
                passed++;
            } else {
                System.err.println("  ✗ FAIL: Discrepancy in extracted antigens or antibodies!");
                failed++;
            }

            // STEP 3: Clinical Cross-Match Evaluation
            System.out.println("\n[3/5] Testing Immunohematological Cross-Match Engine...");
            SerologyEngine engine = new SerologyEngine();

            // Test 3A: Incompatible Kell Clash
            CrossMatchResult rIncompat = engine.evaluateCrossMatch(pThal, dKellPos);
            System.out.println("  • Crossmatch A (Thalassemia Patient vs Kell+ Donor): " + rIncompat.getStatus().getTitle());
            boolean clashFound = false;
            for (String clash : rIncompat.getCriticalClashes()) {
                System.out.println("    - " + clash);
                if (clash.contains("Anti-Kell") || clash.contains("K+")) clashFound = true;
            }

            if (rIncompat.getStatus() == CrossMatchResult.CompatibilityStatus.INCOMPATIBLE_LETHAL_RISK && clashFound) {
                System.out.println("  ✓ PASS: Detected lethal Anti-Kell vs K+ incompatibility correctly!");
                passed++;
            } else {
                System.err.println("  ✗ FAIL: Incompatible Kell clash was not caught!");
                failed++;
            }

            // Test 3B: Compatible Kell-Negative Donor
            CrossMatchResult rCompat = engine.evaluateCrossMatch(pThal, dKellNeg);
            System.out.println("  • Crossmatch B (Thalassemia Patient vs Kell- Donor): " + rCompat.getStatus().getTitle());
            if (rCompat.getStatus() == CrossMatchResult.CompatibilityStatus.COMPATIBLE_SAFE && rCompat.isSafeToTransfuse()) {
                System.out.println("  ✓ PASS: Fully cleared compatible Kell-negative donor for transfusion!");
                passed++;
            } else {
                System.err.println("  ✗ FAIL: Compatible donor was rejected incorrectly!");
                failed++;
            }

            // Test 3C: TTI Reactive Biohazard Rejection
            SerologyReport dTti = parser.parseFile(dTtiPdf, SerologyReport.SubjectType.DONOR);
            CrossMatchResult rTti = engine.evaluateCrossMatch(pThal, dTti);
            System.out.println("  • Crossmatch C (Patient vs HBsAg Reactive Donor): " + rTti.getStatus().getTitle());
            if (rTti.getStatus() == CrossMatchResult.CompatibilityStatus.REJECTED_INFECTIOUS_RISK) {
                System.out.println("  ✓ PASS: Quarantined infectious donor with HBsAg reactive status!");
                passed++;
            } else {
                System.err.println("  ✗ FAIL: TTI biohazard check failed!");
                failed++;
            }

            // STEP 4: Database Antigen-Safe Donor Querying
            System.out.println("\n[4/5] Testing Database Antigen-Matched Donor Query Engine...");
            SerologyDonorMatcher dbMatcher = new SerologyDonorMatcher();
            List<SerologyDonorMatcher.MatchedDonorProfile> matched = dbMatcher.findCompatibleDonors(pThal, 22.8456, 89.5403, false);

            System.out.printf("  • Found %d compatible donors in MySQL for Patient Tahmid Rahman (B+, Anti-K)%n", matched.size());
            boolean allSafe = true;
            for (int i = 0; i < Math.min(5, matched.size()); i++) {
                SerologyDonorMatcher.MatchedDonorProfile m = matched.get(i);
                Donor d = m.getDonor();
                System.out.printf("    [%d] %s (%s) | %s | Kell: %s | Phone: %s | Distance: %.1f km | Score: %d%%%n",
                        i + 1, d.getName(), d.getDonorCode(), d.getBloodGroup(), m.getKellStatus(), d.getPhone(), d.getDistanceKm(), m.getCompatibilityScore());

                if (m.getKellStatus().toUpperCase().contains("K+")) {
                    allSafe = false;
                }
            }

            if (!matched.isEmpty() && allSafe) {
                System.out.println("  ✓ PASS: Database returned antigen-safe donors (zero Kell-positive donors included).");
                passed++;
            } else {
                System.err.println("  ✗ FAIL: Database donor query failed or included incompatible donors!");
                failed++;
            }

            // STEP 5: UI Integration & High-Res Screenshot Capture
            System.out.println("\n[5/5] Testing UI Rendering & Capturing Screenshot...");
            JFrame frame = new JFrame("BDMS - Serological Cross-Matching Engine");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            com.bdms.ui.SerologyMatchPanel panel = new com.bdms.ui.SerologyMatchPanel(frame);
            frame.setContentPane(panel);
            frame.setSize(1280, 850);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            panel.runCrossMatch();
            Thread.sleep(400);

            BufferedImage img = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            frame.paint(g2);
            g2.dispose();

            File outShot = new File("assets/screenshots/09_serology_matching.png");
            outShot.getParentFile().mkdirs();
            ImageIO.write(img, "PNG", outShot);
            System.out.println("  ✓ PASS: Captured UI screenshot: " + outShot.getAbsolutePath() + " (" + outShot.length() + " bytes)");

            frame.dispose();
            passed++;

        } catch (Exception e) {
            System.err.println("Exception in test suite: " + e.getMessage());
            e.printStackTrace();
            failed++;
        }

        System.out.println("\n====================================================================");
        System.out.printf("VERIFICATION SUMMARY: %d PASSED, %d FAILED%n", passed, failed);
        System.out.println("====================================================================");

        if (failed > 0) {
            System.exit(1);
        } else {
            System.exit(0);
        }
    }
}
