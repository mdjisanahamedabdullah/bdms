package com.bdms.service;

import com.bdms.model.SerologyReport;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Intelligent parser for Diagnostic Serology & Immunohematology Blood Reports.
 * Extracts ABO/Rh, Minor RBC Antigens, Plasma Atypical Alloantibodies,
 * Direct/Indirect Coombs tests, and TTI infection screening results from PDF, text, or CSV.
 */
public class SerologyReportParser {

    private static final Pattern BLOOD_PATTERN = Pattern.compile("(?i)\\b(A|B|AB|O)\\s*(Rh\\s*\\([D]\\)\\s*)?(\\+|\\-|POS|NEG|POSITIVE|NEGATIVE)\\b");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?880|0)?1[3-9]\\d{8}");
    private static final Pattern AGE_PATTERN = Pattern.compile("(?i)(?:age|years|yr|yrs)[:\\s]*(\\d{1,2})\\b");

    /**
     * Parses an uploaded report file (PDF or text) into a SerologyReport model.
     */
    public SerologyReport parseFile(File file, SerologyReport.SubjectType defaultType) throws IOException {
        if (file == null || !file.exists()) {
            throw new IllegalArgumentException("Report file does not exist.");
        }

        String fileName = file.getName().toLowerCase();
        String extractedText;

        if (fileName.endsWith(".pdf")) {
            try (PDDocument doc = Loader.loadPDF(file)) {
                PDFTextStripper stripper = new PDFTextStripper();
                extractedText = stripper.getText(doc);
            }
        } else {
            extractedText = Files.readString(file.toPath());
        }

        SerologyReport report = parseText(extractedText, defaultType);
        report.setSourceFileName(file.getName());
        return report;
    }

    /**
     * Parses plain text content of a laboratory blood report.
     */
    public SerologyReport parseText(String text, SerologyReport.SubjectType defaultType) {
        SerologyReport report = new SerologyReport();
        report.setSubjectType(defaultType != null ? defaultType : SerologyReport.SubjectType.RECIPIENT);
        report.setRawExtractedText(text);

        if (text == null || text.trim().isEmpty()) {
            return report;
        }

        String[] lines = text.split("\\r?\\n");

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            while (trimmed.startsWith("-") || trimmed.startsWith("•") || trimmed.startsWith("*")) {
                trimmed = trimmed.substring(1).trim();
            }
            String lower = trimmed.toLowerCase();

            // 1. Detect Subject Type if specified in report
            if (lower.contains("patient") || lower.contains("recipient")) {
                if (!lower.contains("donor")) {
                    report.setSubjectType(SerologyReport.SubjectType.RECIPIENT);
                }
            } else if (lower.contains("donor") && !lower.contains("recipient")) {
                report.setSubjectType(SerologyReport.SubjectType.DONOR);
            }

            // 2. Name Extraction
            if (lower.startsWith("patient name:") || lower.startsWith("name:") || lower.startsWith("donor name:")) {
                String val = extractValueAfterColon(trimmed);
                if (!val.isEmpty()) report.setSubjectName(val);
            }

            // 3. ID / Ref Number Extraction
            if (lower.contains("patient id:") || lower.contains("donor id:") || lower.contains("reg no:") || lower.contains("sample id:")) {
                String val = extractValueAfterColon(trimmed);
                if (!val.isEmpty()) report.setSubjectId(val);
            }

            // 4. Hospital / Lab Extraction
            if (lower.contains("hospital:") || lower.contains("clinic:") || lower.contains("laboratory:") || lower.contains("diagnostic:") || lower.contains("blood bank:")) {
                String val = extractValueAfterColon(trimmed);
                if (!val.isEmpty()) report.setHospitalOrLab(val);
            }

            // 5. Gender
            if (lower.contains("gender:") || lower.contains("sex:")) {
                if (lower.contains("female")) report.setGender("Female");
                else if (lower.contains("male")) report.setGender("Male");
            }

            // 6. Clinical Diagnosis
            if (lower.startsWith("clinical diagnosis:") || lower.startsWith("diagnosis:") || lower.startsWith("indication:")) {
                String val = extractValueAfterColon(trimmed);
                if (!val.isEmpty()) report.setClinicalDiagnosis(val);
            }

            // 7. Coombs Testing
            if (lower.contains("direct coombs") || lower.contains("dat:") || lower.contains("direct antiglobulin")) {
                if (lower.contains("positive") || lower.contains("1+") || lower.contains("2+") || lower.contains("3+") || lower.contains("4+")) {
                    report.setCoombsDat("Positive (" + extractGrade(lower) + ")");
                } else if (lower.contains("negative")) {
                    report.setCoombsDat("Negative");
                }
            }
            if (lower.contains("indirect coombs") || lower.contains("iat:") || lower.contains("antibody screen")) {
                if (lower.contains("positive") || lower.contains("detected")) {
                    report.setCoombsIat("Positive");
                } else if (lower.contains("negative") || lower.contains("not detected")) {
                    report.setCoombsIat("Negative");
                }
            }

            // 8. TTI Testing
            if (lower.contains("hbsag")) {
                report.setHbsAg(isStrictlyReactive(lower) ? "Reactive" : "Non-Reactive");
            }
            if (lower.contains("hcv") || lower.contains("anti-hcv")) {
                report.setHcv(isStrictlyReactive(lower) ? "Reactive" : "Non-Reactive");
            }
            if (lower.contains("hiv")) {
                report.setHiv(isStrictlyReactive(lower) ? "Reactive" : "Non-Reactive");
            }
            if (lower.contains("vdrl") || lower.contains("syphilis") || lower.contains("tpha")) {
                report.setSyphilis(isStrictlyReactive(lower) ? "Reactive" : "Non-Reactive");
            }
            if (lower.contains("malaria") || lower.contains("mp:")) {
                report.setMalaria(lower.contains("positive") || lower.contains("found") ? "Positive" : "Negative");
            }
        }

        // Blood Group Detection
        Matcher bgMatcher = BLOOD_PATTERN.matcher(text);
        if (bgMatcher.find()) {
            String bg = bgMatcher.group(1).toUpperCase();
            String rhRaw = bgMatcher.group(3).toUpperCase();
            String sign = (rhRaw.startsWith("+") || rhRaw.startsWith("POS")) ? "+" : "-";
            report.setBloodGroup(bg + sign);
        }

        // Phone & Age Detection
        Matcher phoneMatcher = PHONE_PATTERN.matcher(text);
        if (phoneMatcher.find()) {
            report.setPhone(phoneMatcher.group(0));
        }
        Matcher ageMatcher = AGE_PATTERN.matcher(text);
        if (ageMatcher.find()) {
            try {
                report.setAge(Integer.parseInt(ageMatcher.group(1)));
            } catch (Exception ignored) {}
        }

        // --- Deep Antigen Extraction ---
        extractAntigens(text, report);

        // --- Deep Antibody Extraction ---
        extractAntibodies(text, report);

        return report;
    }

    private void extractAntigens(String text, SerologyReport report) {
        String lower = text.toLowerCase();

        // Rh sub-antigens
        if (lower.contains("rh phenotype") || lower.contains("antigen profile") || lower.contains("antigens:")) {
            // Check specific antigen tokens
            if (matchesToken(lower, "c+", "c pos", "c positive", "big c positive")) report.addAntigen("C");
            if (matchesToken(lower, "c-", "c neg", "c negative", "big c negative")) report.removeAntigen("C");

            if (matchesToken(lower, "small c+", "c+", "c pos", "c positive", "little c pos")) report.addAntigen("c");
            if (matchesToken(lower, "e+", "e pos", "e positive", "big e positive")) report.addAntigen("E");
            if (matchesToken(lower, "e-", "e neg", "e negative", "big e negative")) report.removeAntigen("E");

            if (matchesToken(lower, "small e+", "e+", "e pos", "e positive", "little e pos")) report.addAntigen("e");
        }

        // Kell System
        if (lower.contains("kell negative") || lower.contains("kell: negative") || lower.contains("kell (-)") || lower.contains("kell(-)") || lower.contains("(k-") || lower.contains("k- safe") || lower.contains("k-,")) {
            report.removeAntigen("K");
            report.addAntigen("k"); // Cellano
        } else if (lower.contains("kell positive") || lower.contains("kell: positive") || lower.contains("kell (+)") || lower.contains("kell(+)") || lower.contains("k+ detected") || lower.contains("(k+")) {
            report.addAntigen("K");
        }

        // Duffy System
        if (lower.contains("fya") || lower.contains("duffy")) {
            if (matchesToken(lower, "fya+", "fya positive", "fya: pos")) report.addAntigen("Fya");
            if (matchesToken(lower, "fyb+", "fyb positive", "fyb: pos")) report.addAntigen("Fyb");
        }

        // Kidd System
        if (lower.contains("jka") || lower.contains("kidd")) {
            if (matchesToken(lower, "jka+", "jka positive", "jka: pos")) report.addAntigen("Jka");
            if (matchesToken(lower, "jkb+", "jkb positive", "jkb: pos")) report.addAntigen("Jkb");
        }
    }

    private void extractAntibodies(String text, SerologyReport report) {
        String lower = text.toLowerCase();

        // Atypical alloantibodies
        if (matchesToken(lower, "anti-kell", "anti-k", "anti kell")) report.addAntibody("Anti-K");
        if (matchesToken(lower, "anti-d", "anti d")) report.addAntibody("Anti-D");
        if (matchesToken(lower, "anti-e", "anti e", "anti-big e")) report.addAntibody("Anti-E");
        if (matchesToken(lower, "anti-c", "anti c", "anti-big c")) report.addAntibody("Anti-C");
        if (matchesToken(lower, "anti-little c", "anti-small c")) report.addAntibody("Anti-c");
        if (matchesToken(lower, "anti-fya", "anti fya")) report.addAntibody("Anti-Fya");
        if (matchesToken(lower, "anti-fyb", "anti fyb")) report.addAntibody("Anti-Fyb");
        if (matchesToken(lower, "anti-jka", "anti jka")) report.addAntibody("Anti-Jka");
        if (matchesToken(lower, "anti-jkb", "anti jkb")) report.addAntibody("Anti-Jkb");
        if (matchesToken(lower, "anti-m", "anti m")) report.addAntibody("Anti-M");
    }

    private boolean isStrictlyReactive(String text) {
        if (text.contains("non-reactive") || text.contains("non reactive") || text.contains("negative") || text.contains("not detected")) {
            return false;
        }
        return text.contains("reactive") || text.contains("positive") || text.contains("found") || text.contains("detected");
    }

    private boolean matchesToken(String text, String... candidates) {
        for (String c : candidates) {
            if (text.contains(c)) return true;
        }
        return false;
    }

    private String extractGrade(String text) {
        if (text.contains("4+")) return "4+";
        if (text.contains("3+")) return "3+";
        if (text.contains("2+")) return "2+";
        if (text.contains("1+")) return "1+";
        return "Weak Positive";
    }

    private String extractValueAfterColon(String line) {
        int idx = line.indexOf(':');
        if (idx >= 0 && idx < line.length() - 1) {
            return line.substring(idx + 1).trim();
        }
        return "";
    }

    // ====================================================================
    // CLINICAL SAMPLE PRESETS
    // ====================================================================

    /**
     * Pre-configured realistic patient clinical scenarios for quick testing and client demo.
     */
    public static List<SerologyReport> getPatientPresets() {
        List<SerologyReport> list = new ArrayList<>();

        // 1. Thalassemia Major with Anti-Kell Alloantibody (B+)
        SerologyReport p1 = new SerologyReport(SerologyReport.SubjectType.RECIPIENT, "Tahmid Rahman (Thalassemia Child)", "B+");
        p1.setSubjectId("PT-THAL-901");
        p1.setAge(11);
        p1.setGender("Male");
        p1.setHospitalOrLab("Khulna Medical College Hospital (KMCH)");
        p1.setPhone("01711998877");
        p1.setClinicalDiagnosis("Beta-Thalassemia Major (Transfusion Dependent - Frequency: every 21 days)");
        p1.addAntigen("B");
        p1.addAntigen("D");
        p1.addAntigen("C");
        p1.addAntigen("e");
        p1.addAntigen("k"); // Cellano
        p1.addAntigen("Jka");
        p1.addAntibody("Anti-A");
        p1.addAntibody("Anti-K"); // ALLOSENSITIZATION: Recipient has developed Anti-Kell!
        p1.setCoombsIat("Positive (Anti-K identified, Titer 1:64)");
        p1.setCoombsDat("Negative");
        list.add(p1);

        // 2. Sensitized Rh-Negative Trauma Patient with Anti-D (O-)
        SerologyReport p2 = new SerologyReport(SerologyReport.SubjectType.RECIPIENT, "Shirin Akter (Post-Partum Hemorrhage)", "O-");
        p2.setSubjectId("PT-TRAUMA-404");
        p2.setAge(28);
        p2.setGender("Female");
        p2.setHospitalOrLab("Square Hospital, Dhaka");
        p2.setPhone("01819554433");
        p2.setClinicalDiagnosis("Emergency Post-Partum Hemorrhage (Severe Anemia Hb: 5.2 g/dL)");
        p2.removeAntigen("D"); // Rh Negative
        p2.addAntigen("c");
        p2.addAntigen("e");
        p2.addAntigen("k");
        p2.addAntibody("Anti-A");
        p2.addAntibody("Anti-B");
        p2.addAntibody("Anti-D"); // HIGH TITER ANTI-D: Prior pregnancy sensitization
        p2.setCoombsIat("Positive (Anti-D Titer 1:128)");
        p2.setCoombsDat("Negative");
        list.add(p2);

        // 3. Chronic Aplastic Anemia with Multi-Alloantibodies (Anti-E & Anti-Jka) (A+)
        SerologyReport p3 = new SerologyReport(SerologyReport.SubjectType.RECIPIENT, "Kamrul Hassan (Aplastic Anemia)", "A+");
        p3.setSubjectId("PT-ANEMIA-712");
        p3.setAge(42);
        p3.setGender("Male");
        p3.setHospitalOrLab("Popular Diagnostic Centre, Khulna");
        p3.setPhone("01912445566");
        p3.setClinicalDiagnosis("Severe Aplastic Anemia (Multi-transfusion alloimmunization)");
        p3.addAntigen("A");
        p3.addAntigen("D");
        p3.addAntigen("C");
        p3.addAntigen("e");
        p3.addAntigen("k");
        p3.addAntibody("Anti-B");
        p3.addAntibody("Anti-E"); // Alloantibody 1
        p3.addAntibody("Anti-Jka"); // Alloantibody 2 (Kidd system)
        p3.setCoombsIat("Positive (Dual Alloantibodies Identified)");
        list.add(p3);

        // 4. Elective Orthopedic Surgery Patient (Standard Compatibility) (O+)
        SerologyReport p4 = new SerologyReport(SerologyReport.SubjectType.RECIPIENT, "Monirul Islam (Elective Surgery)", "O+");
        p4.setSubjectId("PT-SURG-102");
        p4.setAge(35);
        p4.setGender("Male");
        p4.setHospitalOrLab("Khulna City Medical Hospital");
        p4.setPhone("01742043500");
        p4.setClinicalDiagnosis("Pre-Operative Hip Replacement Elective Transfusion Reserve");
        p4.addAntigen("D");
        p4.addAntigen("C");
        p4.addAntigen("e");
        p4.addAntigen("k");
        p4.addAntibody("Anti-A");
        p4.addAntibody("Anti-B");
        p4.setCoombsIat("Negative (No atypical red cell antibodies detected)");
        list.add(p4);

        return list;
    }

    /**
     * Pre-configured realistic donor clinical scenarios for testing and demonstration.
     */
    public static List<SerologyReport> getDonorPresets() {
        List<SerologyReport> list = new ArrayList<>();

        // Donor 1: Kell-Positive Donor (B+) - Incompatible with Thalassemia Patient (Anti-K)
        SerologyReport d1 = new SerologyReport(SerologyReport.SubjectType.DONOR, "Tanvir Hasan (Kell Positive)", "B+");
        d1.setSubjectId("DN-KELL-POS");
        d1.setAge(24);
        d1.setGender("Male");
        d1.setHospitalOrLab("Bangladesh Red Crescent Society");
        d1.setPhone("01711223344");
        d1.addAntigen("B");
        d1.addAntigen("D");
        d1.addAntigen("C");
        d1.addAntigen("e");
        d1.addAntigen("K"); // KELL POSITIVE (K+) -> Incompatible with Anti-K recipient!
        d1.addAntigen("Jka");
        d1.addAntibody("Anti-A");
        d1.setTtiSafe(true);
        list.add(d1);

        // Donor 2: Kell-Negative Phenotype-Matched Safe Donor (B+) - 100% Safe Compatible Match
        SerologyReport d2 = new SerologyReport(SerologyReport.SubjectType.DONOR, "Arif Hossain (Kell Negative Safe)", "B+");
        d2.setSubjectId("DN-KELL-SAFE");
        d2.setAge(26);
        d2.setGender("Male");
        d2.setHospitalOrLab("Khulna Voluntary Blood Bank");
        d2.setPhone("01715667788");
        d2.addAntigen("B");
        d2.addAntigen("D");
        d2.addAntigen("C");
        d2.addAntigen("e");
        d2.removeAntigen("K"); // KELL NEGATIVE (K-) -> Safe for Anti-K recipient!
        d2.addAntigen("k");
        d2.addAntigen("Jka");
        d2.addAntibody("Anti-A");
        d2.setTtiSafe(true);
        list.add(d2);

        // Donor 3: Rh-Positive Donor (O+) - Clashes with Sensitized Rh-Negative Patient (Anti-D)
        SerologyReport d3 = new SerologyReport(SerologyReport.SubjectType.DONOR, "Sajib Barua (Rh-Positive Donor)", "O+");
        d3.setSubjectId("DN-RH-POS");
        d3.setAge(29);
        d3.setGender("Male");
        d3.setHospitalOrLab("Dhaka Medical Blood Centre");
        d3.setPhone("01819223311");
        d3.addAntigen("D"); // D positive -> Will clash with Anti-D patient!
        d3.addAntigen("c");
        d3.addAntigen("e");
        d3.addAntigen("k");
        d3.addAntibody("Anti-A");
        d3.addAntibody("Anti-B");
        d3.setTtiSafe(true);
        list.add(d3);

        // Donor 4: TTI-Reactive Donor (HBsAg Positive) - Infectious Hazard
        SerologyReport d4 = new SerologyReport(SerologyReport.SubjectType.DONOR, "Unsafe Donor (HBsAg Reactive)", "B+");
        d4.setSubjectId("DN-TTI-FAIL");
        d4.setAge(23);
        d4.setGender("Male");
        d4.setHospitalOrLab("Private Lab Clinic");
        d4.setPhone("01799001122");
        d4.addAntigen("B");
        d4.addAntigen("D");
        d4.setHbsAg("Reactive (Hepatitis B Surface Antigen Detected)");
        d4.setTtiSafe(false);
        list.add(d4);

        return list;
    }
}
