package com.bdms.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Generates authentic diagnostic laboratory blood reports in PDF format.
 * Includes Thalassemia patient reports with Anti-Kell antibodies, sensitized Rh-negative patients,
 * Kell-positive/negative donors, and infectious hazard donors.
 */
public class SampleReportGenerator {

    public static void generateAllSampleReports(File outputDir) throws IOException {
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        // 1. Patient: Thalassemia Major with Anti-Kell Alloantibody (B+)
        generateReportPdf(
                new File(outputDir, "patient_thalassemia_anti_kell.pdf"),
                "DIAGNOSTIC IMMUNOHEMATOLOGY LABORATORY REPORT",
                "Khulna Medical College Hospital (KMCH) - Transfusion Medicine Department",
                "PATIENT BLOOD GROUPING & SEROLOGICAL CROSS-MATCH PROFILE",
                new String[]{
                        "Patient Name: Tahmid Rahman",
                        "Patient ID: PT-THAL-901",
                        "Age: 11 Years | Gender: Male",
                        "Hospital: Khulna Medical College Hospital",
                        "Contact Phone: 01711998877",
                        "Clinical Diagnosis: Beta-Thalassemia Major (Transfusion Dependent - Frequency: 21 days)",
                        "Date of Collection: " + LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                },
                new String[]{
                        "ABO Blood Group: B Rh(D) Positive",
                        "Rh Phenotype: CcDe (C+, c+, D+, E-, e+)",
                        "Kell Antigen Profile: Kell Negative (K-, Cellano k+)",
                        "Duffy Antigen Profile: Fya+, Fyb-",
                        "Kidd Antigen Profile: Jka+, Jkb-",
                        "Serum Antibody Screen: Anti-A (Normal), Anti-Kell (Anti-K Alloantibody Detected!)",
                        "Alloantibody Titer: Anti-K Titer 1:64 (High Clinical Significance)",
                        "Direct Antiglobulin Test (DAT): Negative",
                        "Indirect Antiglobulin Test (IAT): Positive (Anti-K Identified)",
                        "TTI Infectious Markers (HIV/HBV/HCV/Syphilis/Malaria): All Non-Reactive (Safe)"
                },
                "CLINICAL ALERT: Patient has developed severe Anti-Kell (Anti-K) alloantibody from repeated transfusions. MUST RECEIVE KELL-NEGATIVE (K-) MATCHED BLOOD ONLY!"
        );

        // 2. Donor: Kell-Positive Incompatible Donor (B+)
        generateReportPdf(
                new File(outputDir, "donor_kell_positive_incompatible.pdf"),
                "VOLUNTARY BLOOD DONOR SCREENING CERTIFICATE",
                "Bangladesh Red Crescent Society - Blood Transfusion Centre",
                "DONOR SEROLOGICAL & PHENOTYPIC LABORATORY CERTIFICATE",
                new String[]{
                        "Donor Name: Tanvir Hasan",
                        "Donor ID: BD-1001",
                        "Age: 24 Years | Gender: Male",
                        "Blood Bank: Red Crescent Khulna Center",
                        "Contact Phone: 01711223344",
                        "Category: Voluntary Non-Remunerated Blood Donor",
                        "Screening Date: " + LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                },
                new String[]{
                        "ABO Blood Group: B Rh(D) Positive",
                        "Rh Phenotype: CcDe (C+, c+, D+, E-, e+)",
                        "Kell Antigen Profile: Kell Positive (K+ Detected!)",
                        "Duffy Antigen Profile: Fya+, Fyb+",
                        "Kidd Antigen Profile: Jka+, Jkb+",
                        "Plasma Isohemagglutinins: Anti-A",
                        "Atypical Antibody Screen: Negative",
                        "Direct Antiglobulin Test (DAT): Negative",
                        "TTI Viral Screening: HBsAg Non-Reactive, Anti-HCV Non-Reactive, Anti-HIV 1/2 Non-Reactive",
                        "TTI Parasitic / Bacterial: Syphilis Non-Reactive, Malarial Parasite Negative"
                },
                "CROSSMATCH WARNING: Donor is Kell Antigen Positive (K+). Strictly INCOMPATIBLE with Anti-Kell sensitized patients (Lethal Acute Hemolytic Transfusion Risk)."
        );

        // 3. Donor: Kell-Negative Compatible Donor (B+)
        generateReportPdf(
                new File(outputDir, "donor_kell_negative_compatible.pdf"),
                "VOLUNTARY BLOOD DONOR SCREENING CERTIFICATE",
                "National Blood Donor Network - Khulna Blood Centre",
                "DONOR SEROLOGICAL & PHENOTYPIC LABORATORY CERTIFICATE",
                new String[]{
                        "Donor Name: Arif Hossain",
                        "Donor ID: BD-1002",
                        "Age: 26 Years | Gender: Male",
                        "Blood Bank: Khulna Voluntary Blood Network",
                        "Contact Phone: 01715667788",
                        "Category: Regular Voluntary Donor",
                        "Screening Date: " + LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                },
                new String[]{
                        "ABO Blood Group: B Rh(D) Positive",
                        "Rh Phenotype: CcDe (C+, c+, D+, E-, e+)",
                        "Kell Antigen Profile: Kell Negative (K-, Cellano k+ Safe!)",
                        "Duffy Antigen Profile: Fya+, Fyb+",
                        "Kidd Antigen Profile: Jka+, Jkb+",
                        "Plasma Isohemagglutinins: Anti-A",
                        "Atypical Antibody Screen: Negative (Safe)",
                        "Direct Antiglobulin Test (DAT): Negative",
                        "TTI Viral Screening: HBsAg Non-Reactive, Anti-HCV Non-Reactive, Anti-HIV Non-Reactive",
                        "TTI Parasitic / Bacterial: Syphilis Non-Reactive, Malaria Negative"
                },
                "CROSSMATCH STATUS: Donor is Kell Antigen Negative (K-). 100% COMPATIBLE and SAFE for Anti-Kell sensitized recipients!"
        );

        // 4. Patient: Sensitized Rh-Negative Trauma Patient with Anti-D (O-)
        generateReportPdf(
                new File(outputDir, "patient_trauma_anti_d.pdf"),
                "EMERGENCY HOSPITAL SEROLOGY & CROSS-MATCH REPORT",
                "Square Hospital Limited - Department of Transfusion Medicine",
                "EMERGENCY TRANSFUSION PREPARATION PROFILE",
                new String[]{
                        "Patient Name: Shirin Akter",
                        "Patient ID: PT-TRAUMA-404",
                        "Age: 28 Years | Gender: Female",
                        "Hospital: Square Hospital Dhaka",
                        "Contact Phone: 01819554433",
                        "Clinical Diagnosis: Severe Post-Partum Hemorrhage (Hb: 5.2 g/dL - Emergency Resuscitation)",
                        "Date of Collection: " + LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                },
                new String[]{
                        "ABO Blood Group: O Rh(D) Negative",
                        "Rh Phenotype: rr (ce/ce, D-Negative)",
                        "Kell Antigen Profile: Kell Negative (K-)",
                        "Plasma Antibodies: Anti-A, Anti-B, Anti-D (High Titer Alloantibody 1:128)",
                        "Alloantibody Etiology: Prior Rh(D) Fetomaternal Hemorrhage Sensitization",
                        "Direct Antiglobulin Test (DAT): Negative",
                        "Indirect Antiglobulin Test (IAT): Positive (High-Titer Anti-D)",
                        "TTI Screening: All Non-Reactive"
                },
                "CRITICAL WARNING: Patient is O Rh-Negative with circulating Anti-D alloantibodies. Transfusion of any Rh-positive (D+) blood will trigger immediate intravascular hemolysis!"
        );

        // 5. Donor: TTI-Reactive Unsafe Donor (HBsAg Positive)
        generateReportPdf(
                new File(outputDir, "donor_tti_reactive_unsafe.pdf"),
                "BLOOD DONOR SAFETY & INFECTIOUS DISEASE SCREENING REPORT",
                "Metropolitan Clinical Diagnostic Centre",
                "TRANSFUSION TRANSMISSIBLE INFECTION (TTI) SAFETY AUDIT",
                new String[]{
                        "Donor Name: Unsafe Volunteer",
                        "Donor ID: DN-TTI-REACTIVE",
                        "Age: 23 Years | Gender: Male",
                        "Center: Khulna City Diagnostic",
                        "Contact Phone: 01799001122",
                        "Category: First-time Blood Donor Screening",
                        "Date: " + LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                },
                new String[]{
                        "ABO Blood Group: B Rh(D) Positive",
                        "Rh Phenotype: CcDe (D-Positive)",
                        "Hepatitis B Surface Antigen (HBsAg): REACTIVE (POSITIVE - Cut-off Index 14.8)",
                        "Hepatitis C Antibody (Anti-HCV): Non-Reactive",
                        "HIV-1/2 Antibody/Antigen: Non-Reactive",
                        "Syphilis (VDRL/TPHA): Non-Reactive",
                        "Malarial Parasite (MP): Negative"
                },
                "BIOHAZARD REJECTION: Donor blood is HBsAg REACTIVE (Hepatitis B). Unit quarantined for medical destruction. STRICTLY BANNED from blood transfusion!"
        );
    }

    private static void generateReportPdf(File file, String title, String subtitle, String headerBox,
                                          String[] demographics, String[] serologyData, String bottomAlert) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 15);
                cs.setLeading(18f);
                cs.newLineAtOffset(50, 780);

                // Title
                cs.showText(title);
                cs.newLine();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                cs.showText(subtitle);
                cs.newLine();
                cs.newLine();

                // Section 1: Demographics
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 12);
                cs.showText("1. SUBJECT INFORMATION & CLINICAL CONTEXT");
                cs.newLine();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                for (String demo : demographics) {
                    cs.showText("  - " + demo);
                    cs.newLine();
                }
                cs.newLine();

                // Section 2: Immunohematology & Serology Profile
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 12);
                cs.showText("2. IMMUNOHEMATOLOGY, ANTIGEN & ANTIBODY PROFILE");
                cs.newLine();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                for (String sero : serologyData) {
                    cs.showText("  - " + sero);
                    cs.newLine();
                }
                cs.newLine();

                // Section 3: Clinical Warning Box
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 11);
                cs.showText("3. CLINICAL SUMMARY & TRANSFUSION SAFETY DIRECTIVE");
                cs.newLine();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 9);
                cs.showText("  " + bottomAlert);
                cs.newLine();
                cs.newLine();

                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE), 8);
                cs.showText("Standardized per WHO Safe Blood Guidelines & AABB Technical Manual. Verified by BDMS.");
                cs.endText();
            }

            doc.save(file);
        }
    }
}
