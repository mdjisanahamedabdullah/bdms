package com.bdms.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.*;

/**
 * Model representing a comprehensive clinical Serology Blood Report.
 * Captures ABO/Rh, RBC Antigens, Serum Antibodies, Coombs (DAT/IAT), and TTI screening.
 * Essential for pre-transfusion cross-matching and alloantibody risk prevention.
 */
public class SerologyReport implements Serializable {

    public enum SubjectType {
        RECIPIENT("Patient / Recipient"),
        DONOR("Blood Donor");

        private final String label;
        SubjectType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    private SubjectType subjectType;
    private String subjectName;
    private String subjectId;
    private int age;
    private String gender;
    private String phone;
    private String hospitalOrLab;
    private LocalDate reportDate;

    // Core Hematology / Immunohematology
    private String bloodGroup; // e.g. "A+", "B-", "O+", "AB+"
    private String abo;        // "A", "B", "AB", "O"
    private String rhFactor;   // "Positive (+)", "Negative (-)"

    // Antigens present on Red Blood Cells (e.g. A, B, D, C, c, E, e, K, k, Fya, Fyb, Jka, Jkb, M, N, S, s)
    private final Set<String> antigens = new LinkedHashSet<>();

    // Antibodies identified in Plasma / Serum (e.g. Anti-A, Anti-B, Anti-D, Anti-K, Anti-E, Anti-c, Anti-Fya, Anti-Jka)
    private final Set<String> antibodies = new LinkedHashSet<>();

    // Antiglobulin (Coombs) Testing
    private String coombsDat = "Negative"; // Direct Antiglobulin Test (Negative, 1+, 2+, 3+, 4+)
    private String coombsIat = "Negative"; // Indirect Antiglobulin Test / Antibody Screen (Negative, Positive)

    // Transfusion-Transmissible Infections (TTI) Screening
    private boolean ttiSafe = true;
    private String hbsAg = "Non-Reactive";
    private String hcv = "Non-Reactive";
    private String hiv = "Non-Reactive";
    private String syphilis = "Non-Reactive";
    private String malaria = "Negative";

    // Clinical Context
    private String clinicalDiagnosis = "General Pre-Transfusion Evaluation";
    private String rawExtractedText;
    private String sourceFileName;

    public SerologyReport() {
        this.reportDate = LocalDate.now();
        this.subjectType = SubjectType.RECIPIENT;
    }

    public SerologyReport(SubjectType subjectType, String subjectName, String bloodGroup) {
        this();
        this.subjectType = subjectType;
        this.subjectName = subjectName;
        setBloodGroup(bloodGroup);
    }

    // --- Helper Methods ---

    public void setBloodGroup(String group) {
        if (group == null || group.trim().isEmpty()) return;
        this.bloodGroup = group.trim().toUpperCase();
        if (this.bloodGroup.contains("AB")) {
            this.abo = "AB";
        } else if (this.bloodGroup.startsWith("A")) {
            this.abo = "A";
        } else if (this.bloodGroup.startsWith("B")) {
            this.abo = "B";
        } else if (this.bloodGroup.startsWith("O")) {
            this.abo = "O";
        }

        if (this.bloodGroup.contains("+") || this.bloodGroup.contains("POS")) {
            this.rhFactor = "Positive (+)";
            this.antigens.add("D");
        } else if (this.bloodGroup.contains("-") || this.bloodGroup.contains("NEG")) {
            this.rhFactor = "Negative (-)";
            this.antigens.remove("D");
        }

        // Add base ABO antigens
        if ("A".equals(this.abo)) {
            this.antigens.add("A");
            this.antigens.remove("B");
            if (this.subjectType == SubjectType.DONOR || this.antibodies.isEmpty()) {
                this.antibodies.add("Anti-B");
            }
        } else if ("B".equals(this.abo)) {
            this.antigens.add("B");
            this.antigens.remove("A");
            if (this.subjectType == SubjectType.DONOR || this.antibodies.isEmpty()) {
                this.antibodies.add("Anti-A");
            }
        } else if ("AB".equals(this.abo)) {
            this.antigens.add("A");
            this.antigens.add("B");
            this.antibodies.remove("Anti-A");
            this.antibodies.remove("Anti-B");
        } else if ("O".equals(this.abo)) {
            this.antigens.remove("A");
            this.antigens.remove("B");
            if (this.subjectType == SubjectType.DONOR || this.antibodies.isEmpty()) {
                this.antibodies.add("Anti-A");
                this.antibodies.add("Anti-B");
            }
        }
    }

    public void addAntigen(String antigen) {
        if (antigen != null && !antigen.trim().isEmpty()) {
            antigens.add(normalizeAntigen(antigen.trim()));
        }
    }

    public void removeAntigen(String antigen) {
        if (antigen != null) {
            antigens.remove(normalizeAntigen(antigen.trim()));
        }
    }

    public boolean hasAntigen(String antigen) {
        if (antigen == null) return false;
        return antigens.contains(normalizeAntigen(antigen.trim()));
    }

    public void addAntibody(String antibody) {
        if (antibody != null && !antibody.trim().isEmpty()) {
            antibodies.add(normalizeAntibody(antibody.trim()));
        }
    }

    public void removeAntibody(String antibody) {
        if (antibody != null) {
            antibodies.remove(normalizeAntibody(antibody.trim()));
        }
    }

    public boolean hasAntibody(String antibody) {
        if (antibody == null) return false;
        return antibodies.contains(normalizeAntibody(antibody.trim()));
    }

    public static String normalizeAntigen(String ag) {
        String s = ag.trim();
        if (s.equalsIgnoreCase("kell") || s.equals("K")) return "K";
        if (s.equalsIgnoreCase("cellano") || s.equalsIgnoreCase("k-cellano") || s.equals("k")) return "k";
        if (s.equalsIgnoreCase("fya") || s.equalsIgnoreCase("fy-a")) return "Fya";
        if (s.equalsIgnoreCase("fyb") || s.equalsIgnoreCase("fy-b")) return "Fyb";
        if (s.equalsIgnoreCase("jka") || s.equalsIgnoreCase("jk-a")) return "Jka";
        if (s.equalsIgnoreCase("jkb") || s.equalsIgnoreCase("jk-b")) return "Jkb";
        if (s.equalsIgnoreCase("d")) return "D";
        if (s.equals("C")) return "C";
        if (s.equals("c")) return "c";
        if (s.equals("E")) return "E";
        if (s.equals("e")) return "e";
        return s;
    }

    public static String normalizeAntibody(String ab) {
        String s = ab.trim();
        if (!s.toLowerCase().startsWith("anti-")) {
            s = "Anti-" + s;
        }
        String target = s.substring(5).trim();
        if (target.equalsIgnoreCase("kell") || target.equals("K")) return "Anti-K";
        if (target.equalsIgnoreCase("cellano") || target.equals("k")) return "Anti-k";
        if (target.equalsIgnoreCase("fya") || target.equalsIgnoreCase("fy-a")) return "Anti-Fya";
        if (target.equalsIgnoreCase("fyb") || target.equalsIgnoreCase("fy-b")) return "Anti-Fyb";
        if (target.equalsIgnoreCase("jka") || target.equalsIgnoreCase("jk-a")) return "Anti-Jka";
        if (target.equalsIgnoreCase("jkb") || target.equalsIgnoreCase("jk-b")) return "Anti-Jkb";
        if (target.equalsIgnoreCase("d")) return "Anti-D";
        if (target.equals("C")) return "Anti-C";
        if (target.equals("c") || target.equalsIgnoreCase("small-c") || target.equalsIgnoreCase("c_lower")) return "Anti-c";
        if (target.equals("E")) return "Anti-E";
        if (target.equals("e") || target.equalsIgnoreCase("small-e") || target.equalsIgnoreCase("e_lower")) return "Anti-e";
        if (target.equalsIgnoreCase("a")) return "Anti-A";
        if (target.equalsIgnoreCase("b")) return "Anti-B";
        return s;
    }

    public String getFormattedAntigens() {
        if (antigens.isEmpty()) return "None Detected";
        return String.join(", ", antigens);
    }

    public String getFormattedAntibodies() {
        if (antibodies.isEmpty()) return "None Detected (Screen Negative)";
        return String.join(", ", antibodies);
    }

    public boolean isTtiScreenSafe() {
        boolean safe = true;
        if (hbsAg != null && isReactiveValue(hbsAg)) safe = false;
        if (hcv != null && isReactiveValue(hcv)) safe = false;
        if (hiv != null && isReactiveValue(hiv)) safe = false;
        if (syphilis != null && isReactiveValue(syphilis)) safe = false;
        if (malaria != null && isReactiveValue(malaria)) safe = false;
        this.ttiSafe = safe;
        return safe;
    }

    private static boolean isReactiveValue(String val) {
        if (val == null) return false;
        String s = val.trim().toLowerCase();
        if (s.contains("non-reactive") || s.contains("non reactive") || s.contains("negative") || s.contains("not detected")) {
            return false;
        }
        return s.contains("reactive") || s.contains("positive") || s.contains("found") || s.contains("detected");
    }

    // --- Getters & Setters ---

    public SubjectType getSubjectType() { return subjectType; }
    public void setSubjectType(SubjectType subjectType) { this.subjectType = subjectType; }

    public String getSubjectName() { return subjectName != null ? subjectName : "Unknown Subject"; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

    public String getSubjectId() { return subjectId != null ? subjectId : "N/A"; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public String getGender() { return gender != null ? gender : "Unspecified"; }
    public void setGender(String gender) { this.gender = gender; }

    public String getPhone() { return phone != null ? phone : "N/A"; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getHospitalOrLab() { return hospitalOrLab != null ? hospitalOrLab : "Diagnostic Laboratory"; }
    public void setHospitalOrLab(String hospitalOrLab) { this.hospitalOrLab = hospitalOrLab; }

    public LocalDate getReportDate() { return reportDate; }
    public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }

    public String getBloodGroup() { return bloodGroup != null ? bloodGroup : "Unknown"; }
    public String getAbo() { return abo; }
    public String getRhFactor() { return rhFactor; }

    public Set<String> getAntigens() { return Collections.unmodifiableSet(antigens); }
    public Set<String> getAntibodies() { return Collections.unmodifiableSet(antibodies); }

    public String getCoombsDat() { return coombsDat != null ? coombsDat : "Negative"; }
    public void setCoombsDat(String coombsDat) { this.coombsDat = coombsDat; }

    public String getCoombsIat() { return coombsIat != null ? coombsIat : "Negative"; }
    public void setCoombsIat(String coombsIat) { this.coombsIat = coombsIat; }

    public boolean isTtiSafe() { return isTtiScreenSafe(); }
    public void setTtiSafe(boolean ttiSafe) { this.ttiSafe = ttiSafe; }

    public String getHbsAg() { return hbsAg; }
    public void setHbsAg(String hbsAg) { this.hbsAg = hbsAg; isTtiScreenSafe(); }

    public String getHcv() { return hcv; }
    public void setHcv(String hcv) { this.hcv = hcv; isTtiScreenSafe(); }

    public String getHiv() { return hiv; }
    public void setHiv(String hiv) { this.hiv = hiv; isTtiScreenSafe(); }

    public String getSyphilis() { return syphilis; }
    public void setSyphilis(String syphilis) { this.syphilis = syphilis; isTtiScreenSafe(); }

    public String getMalaria() { return malaria; }
    public void setMalaria(String malaria) { this.malaria = malaria; isTtiScreenSafe(); }

    public String getClinicalDiagnosis() { return clinicalDiagnosis; }
    public void setClinicalDiagnosis(String clinicalDiagnosis) { this.clinicalDiagnosis = clinicalDiagnosis; }

    public String getRawExtractedText() { return rawExtractedText; }
    public void setRawExtractedText(String rawExtractedText) { this.rawExtractedText = rawExtractedText; }

    public String getSourceFileName() { return sourceFileName; }
    public void setSourceFileName(String sourceFileName) { this.sourceFileName = sourceFileName; }
}
