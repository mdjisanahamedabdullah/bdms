package com.bdms.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Result of a comprehensive Immunohematological Serological Cross-Match evaluation.
 * Evaluates Major Cross-match (Recipient serum vs Donor RBCs), Minor Cross-match,
 * Atypical alloantibody collisions (Kell, Duffy, Kidd, Rh sub-antigens), Coombs status, and TTI gating.
 */
public class CrossMatchResult implements Serializable {

    public enum CompatibilityStatus {
        COMPATIBLE_SAFE("COMPATIBLE - SAFE FOR TRANSFUSION", "Safe", "#2e7d32"),
        CONDITIONALLY_COMPATIBLE("CONDITIONALLY COMPATIBLE (CAUTION REQUIRED)", "Conditional", "#f57c00"),
        INCOMPATIBLE_LETHAL_RISK("LETHAL INCOMPATIBILITY DETECTED (STRICT REJECTION)", "Incompatible", "#c62828"),
        REJECTED_INFECTIOUS_RISK("REJECTED - INFECTIOUS RISK DETECTED (TTI REACTIVE)", "Infectious Hazard", "#b71c1c");

        private final String title;
        private final String shortLabel;
        private final String hexColor;

        CompatibilityStatus(String title, String shortLabel, String hexColor) {
            this.title = title;
            this.shortLabel = shortLabel;
            this.hexColor = hexColor;
        }

        public String getTitle() { return title; }
        public String getShortLabel() { return shortLabel; }
        public String getHexColor() { return hexColor; }
    }

    private CompatibilityStatus status;
    private SerologyReport recipientReport;
    private SerologyReport donorReport;

    private boolean aboCompatible = true;
    private boolean rhCompatible = true;
    private boolean majorCrossMatchPassed = true;
    private boolean minorCrossMatchPassed = true;
    private boolean ttiPassed = true;
    private boolean coombsPassed = true;

    private final List<String> criticalClashes = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();
    private final List<String> safetyPasses = new ArrayList<>();

    private String clinicalRecommendation;
    private String immunologicalExplanation;
    private String researchInsights;

    public CrossMatchResult(SerologyReport recipient, SerologyReport donor) {
        this.recipientReport = recipient;
        this.donorReport = donor;
        this.status = CompatibilityStatus.COMPATIBLE_SAFE;
    }

    public void addCriticalClash(String clash) {
        criticalClashes.add(clash);
        if (status != CompatibilityStatus.REJECTED_INFECTIOUS_RISK) {
            status = CompatibilityStatus.INCOMPATIBLE_LETHAL_RISK;
        }
    }

    public void addWarning(String warning) {
        warnings.add(warning);
        if (status == CompatibilityStatus.COMPATIBLE_SAFE) {
            status = CompatibilityStatus.CONDITIONALLY_COMPATIBLE;
        }
    }

    public void addSafetyPass(String pass) {
        safetyPasses.add(pass);
    }

    public boolean isSafeToTransfuse() {
        return status == CompatibilityStatus.COMPATIBLE_SAFE || status == CompatibilityStatus.CONDITIONALLY_COMPATIBLE;
    }

    // --- Getters & Setters ---

    public CompatibilityStatus getStatus() { return status; }
    public void setStatus(CompatibilityStatus status) { this.status = status; }

    public SerologyReport getRecipientReport() { return recipientReport; }
    public SerologyReport getDonorReport() { return donorReport; }

    public boolean isAboCompatible() { return aboCompatible; }
    public void setAboCompatible(boolean aboCompatible) { this.aboCompatible = aboCompatible; }

    public boolean isRhCompatible() { return rhCompatible; }
    public void setRhCompatible(boolean rhCompatible) { this.rhCompatible = rhCompatible; }

    public boolean isMajorCrossMatchPassed() { return majorCrossMatchPassed; }
    public void setMajorCrossMatchPassed(boolean majorCrossMatchPassed) { this.majorCrossMatchPassed = majorCrossMatchPassed; }

    public boolean isMinorCrossMatchPassed() { return minorCrossMatchPassed; }
    public void setMinorCrossMatchPassed(boolean minorCrossMatchPassed) { this.minorCrossMatchPassed = minorCrossMatchPassed; }

    public boolean isTtiPassed() { return ttiPassed; }
    public void setTtiPassed(boolean ttiPassed) { this.ttiPassed = ttiPassed; }

    public boolean isCoombsPassed() { return coombsPassed; }
    public void setCoombsPassed(boolean coombsPassed) { this.coombsPassed = coombsPassed; }

    public List<String> getCriticalClashes() { return criticalClashes; }
    public List<String> getWarnings() { return warnings; }
    public List<String> getSafetyPasses() { return safetyPasses; }

    public String getClinicalRecommendation() { return clinicalRecommendation; }
    public void setClinicalRecommendation(String clinicalRecommendation) { this.clinicalRecommendation = clinicalRecommendation; }

    public String getImmunologicalExplanation() { return immunologicalExplanation; }
    public void setImmunologicalExplanation(String immunologicalExplanation) { this.immunologicalExplanation = immunologicalExplanation; }

    public String getResearchInsights() { return researchInsights; }
    public void setResearchInsights(String researchInsights) { this.researchInsights = researchInsights; }
}
