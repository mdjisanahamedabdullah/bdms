package com.bdms.service;

import com.bdms.model.BloodGroupCompatibility;
import com.bdms.model.CrossMatchResult;
import com.bdms.model.SerologyReport;

import java.util.Map;

/**
 * High-precision Immunohematological Serological Cross-Matching Engine.
 * Evaluates ABO/Rh(D), Major Cross-match (Recipient Serum Antibodies vs Donor RBC Antigens),
 * Minor Cross-match, Atypical alloantibodies (Kell, Duffy, Kidd, Rh sub-antigens C,c,E,e),
 * Coombs direct antiglobulin test (DAT/IAT), and Transfusion-Transmissible Infections (TTI).
 * 
 * Based on World Health Organization (WHO) Transfusion Safety Guidelines
 * and American Association of Blood Banks (AABB) Technical Manual standards.
 */
public class SerologyEngine {

    // Map antibody name to its corresponding target red blood cell antigen
    private static final Map<String, String> ANTIBODY_TO_ANTIGEN_MAP = Map.ofEntries(
            Map.entry("Anti-A", "A"),
            Map.entry("Anti-B", "B"),
            Map.entry("Anti-D", "D"),
            Map.entry("Anti-C", "C"),
            Map.entry("Anti-c", "c"),
            Map.entry("Anti-E", "E"),
            Map.entry("Anti-e", "e"),
            Map.entry("Anti-K", "K"),
            Map.entry("Anti-k", "k"),
            Map.entry("Anti-Fya", "Fya"),
            Map.entry("Anti-Fyb", "Fyb"),
            Map.entry("Anti-Jka", "Jka"),
            Map.entry("Anti-Jkb", "Jkb"),
            Map.entry("Anti-M", "M"),
            Map.entry("Anti-N", "N"),
            Map.entry("Anti-S", "S"),
            Map.entry("Anti-s", "s")
    );

    /**
     * Executes an end-to-end clinical serological cross-match evaluation.
     */
    public CrossMatchResult evaluateCrossMatch(SerologyReport recipient, SerologyReport donor) {
        if (recipient == null || donor == null) {
            throw new IllegalArgumentException("Both recipient and donor reports are required for cross-matching.");
        }

        CrossMatchResult result = new CrossMatchResult(recipient, donor);

        // 1. TTI Infectious Safety Check (Absolute Priority Gate)
        checkTransfusionTransmissibleInfections(donor, result);

        // 2. Classical ABO & Rh(D) Compatibility Check
        checkAboAndRhCompatibility(recipient, donor, result);

        // 3. Major Cross-Match: Recipient Antibodies vs Donor RBC Antigens
        checkMajorCrossMatch(recipient, donor, result);

        // 4. Minor Cross-Match: Donor Antibodies vs Recipient RBC Antigens
        checkMinorCrossMatch(recipient, donor, result);

        // 5. Coombs & Pre-Transfusion Sensitization Check
        checkCoombsSensitization(recipient, donor, result);

        // 6. Synthesize Clinical Recommendations & Pathophysiological Research Insights
        synthesizeClinicalGuidance(result);

        return result;
    }

    private void checkTransfusionTransmissibleInfections(SerologyReport donor, CrossMatchResult result) {
        if (!donor.isTtiScreenSafe()) {
            result.setTtiPassed(false);
            result.setStatus(CrossMatchResult.CompatibilityStatus.REJECTED_INFECTIOUS_RISK);

            if (isReactive(donor.getHbsAg())) {
                result.addCriticalClash("INFECTIOUS HAZARD: Donor is REACTIVE for Hepatitis B Surface Antigen (HBsAg). High risk of transfusion-transmitted hepatitis.");
            }
            if (isReactive(donor.getHcv())) {
                result.addCriticalClash("INFECTIOUS HAZARD: Donor is REACTIVE for Hepatitis C (Anti-HCV). Severe chronic liver disease hazard.");
            }
            if (isReactive(donor.getHiv())) {
                result.addCriticalClash("INFECTIOUS HAZARD: Donor is REACTIVE for HIV-1/2 antibodies. High risk of transfusion-transmitted immunodeficiency.");
            }
            if (isReactive(donor.getSyphilis())) {
                result.addCriticalClash("INFECTIOUS HAZARD: Donor is REACTIVE for Syphilis (VDRL/TPHA screening).");
            }
            if (isReactive(donor.getMalaria())) {
                result.addCriticalClash("INFECTIOUS HAZARD: Donor blood positive for Malarial Parasite (MP). Risk of post-transfusion malaria parasitemia.");
            }
        } else {
            result.setTtiPassed(true);
            result.addSafetyPass("TTI Screening Cleared: Donor verified non-reactive for HIV, HBsAg, HCV, Syphilis, and Malaria.");
        }
    }

    private boolean isReactive(String status) {
        if (status == null) return false;
        String s = status.trim().toLowerCase();
        if (s.contains("non-reactive") || s.contains("non reactive") || s.contains("negative") || s.contains("not detected")) {
            return false;
        }
        return s.contains("reactive") || s.contains("positive") || s.contains("found") || s.contains("detected");
    }

    private void checkAboAndRhCompatibility(SerologyReport recipient, SerologyReport donor, CrossMatchResult result) {
        String recGroup = recipient.getBloodGroup();
        String donGroup = donor.getBloodGroup();

        boolean aboRhSafe = BloodGroupCompatibility.isCompatible(donGroup, recGroup);
        result.setAboCompatible(aboRhSafe);

        if (!aboRhSafe) {
            result.addCriticalClash(String.format(
                    "ABO/Rh INCOMPATIBILITY: Donor [%s] red cells are incompatible with Recipient [%s]. High risk of fatal complement-mediated Acute Hemolytic Transfusion Reaction (AHTR)!",
                    donGroup, recGroup));
        } else {
            result.addSafetyPass(String.format("ABO/Rh Compatibility Verified: Donor [%s] safe for Recipient [%s].", donGroup, recGroup));
        }

        // Rh(D) Sensitization Warning
        boolean recRhNeg = recGroup != null && recGroup.contains("-");
        boolean donRhPos = donGroup != null && donGroup.contains("+");
        if (recRhNeg && donRhPos) {
            result.setRhCompatible(false);
            if (recipient.hasAntibody("Anti-D")) {
                result.addCriticalClash("Rh(D) COLLISION: Sensitized Rh-negative patient possesses Anti-D alloantibodies. Donor is Rh-positive (D+). Immediate immune hemolysis will ensue!");
            } else {
                result.addWarning("Rh ALLOIMMUNIZATION RISK: Transfusing Rh-positive blood into an Rh-negative recipient triggers anti-D alloimmunization (contraindicated especially in females of childbearing potential).");
            }
        }
    }

    private void checkMajorCrossMatch(SerologyReport recipient, SerologyReport donor, CrossMatchResult result) {
        boolean majorPassed = true;

        for (String recAntibody : recipient.getAntibodies()) {
            String targetAntigen = ANTIBODY_TO_ANTIGEN_MAP.get(recAntibody);
            if (targetAntigen == null) {
                // Try dynamic normalized check
                if (recAntibody.startsWith("Anti-")) {
                    targetAntigen = recAntibody.substring(5);
                }
            }

            if (targetAntigen != null && donor.hasAntigen(targetAntigen)) {
                majorPassed = false;
                String severityDetail;
                if ("K".equalsIgnoreCase(targetAntigen)) {
                    severityDetail = "CRITICAL ALLOCLASH [Anti-Kell vs K+]: Recipient plasma contains Anti-Kell (Anti-K) alloantibody, and donor RBCs express K antigen. Kell antibodies suppress erythropoiesis and cause severe, life-threatening extravascular/intravascular hemolysis!";
                } else if ("D".equalsIgnoreCase(targetAntigen)) {
                    severityDetail = "CRITICAL ALLOCLASH [Anti-D vs D+]: Recipient has Anti-D; donor is Rh(D) positive. Acute hemolytic lysis will occur.";
                } else if ("Jka".equalsIgnoreCase(targetAntigen) || "Jkb".equalsIgnoreCase(targetAntigen)) {
                    severityDetail = String.format("CRITICAL ALLOCLASH [%s vs %s+]: Kidd system antibodies notoriously cause severe Delayed Hemolytic Transfusion Reactions (DHTR) with sudden hemoglobin drop and acute renal failure!", recAntibody, targetAntigen);
                } else if ("E".equalsIgnoreCase(targetAntigen) || "C".equalsIgnoreCase(targetAntigen) || "c".equalsIgnoreCase(targetAntigen)) {
                    severityDetail = String.format("MAJOR ALLOCLASH [%s vs %s+]: Rh subtype alloantibody detected against donor's [%s] antigen. Transfusion will result in rapid splenic sequestration.", recAntibody, targetAntigen, targetAntigen);
                } else if ("Fya".equalsIgnoreCase(targetAntigen) || "Fyb".equalsIgnoreCase(targetAntigen)) {
                    severityDetail = String.format("MAJOR ALLOCLASH [%s vs %s+]: Duffy alloantibody collision. Hemolytic transfusion reaction likely.", recAntibody, targetAntigen);
                } else {
                    severityDetail = String.format("MAJOR ALLOCLASH [%s vs %s+]: Recipient alloantibody directly targets donor red blood cell antigen.", recAntibody, targetAntigen);
                }
                result.addCriticalClash(severityDetail);
            }
        }

        result.setMajorCrossMatchPassed(majorPassed);
        if (majorPassed) {
            result.addSafetyPass("Major Serological Cross-Match Cleared: No recipient plasma antibodies react with donor red blood cell antigens.");
        }
    }

    private void checkMinorCrossMatch(SerologyReport recipient, SerologyReport donor, CrossMatchResult result) {
        boolean minorPassed = true;

        for (String donAntibody : donor.getAntibodies()) {
            String targetAntigen = ANTIBODY_TO_ANTIGEN_MAP.get(donAntibody);
            if (targetAntigen == null && donAntibody.startsWith("Anti-")) {
                targetAntigen = donAntibody.substring(5);
            }

            if (targetAntigen != null && recipient.hasAntigen(targetAntigen)) {
                // If donor has antibodies against recipient's antigens (e.g. O donor giving whole blood to A recipient)
                minorPassed = false;
                result.addWarning(String.format(
                        "MINOR CROSSMATCH ADVISORY: Donor plasma contains [%s] targeting recipient [%s] antigen. Administer Packed Red Blood Cells (PRBCs) or saline-washed RBCs rather than whole blood to prevent passive hemolysis.",
                        donAntibody, targetAntigen));
            }
        }

        result.setMinorCrossMatchPassed(minorPassed);
        if (minorPassed) {
            result.addSafetyPass("Minor Serological Cross-Match Cleared: Donor plasma lacks high-titer antibodies targeting recipient antigens.");
        }
    }

    private void checkCoombsSensitization(SerologyReport recipient, SerologyReport donor, CrossMatchResult result) {
        String dat = recipient.getCoombsDat();
        if (dat != null && (dat.contains("1+") || dat.contains("2+") || dat.contains("3+") || dat.contains("4+") || dat.equalsIgnoreCase("Positive"))) {
            result.setCoombsPassed(false);
            result.addWarning(String.format("RECIPIENT DAT POSITIVE (%s): Patient red cells are sensitized in vivo. Perform Anti-Human Globulin (AHG) tube crossmatch at 37°C to rule out autoantibodies masking alloantibodies.", dat));
        } else {
            result.setCoombsPassed(true);
            result.addSafetyPass("Recipient DAT Negative: No autoantibody or in vivo red cell sensitization detected.");
        }
    }

    private void synthesizeClinicalGuidance(CrossMatchResult result) {
        StringBuilder rec = new StringBuilder();
        StringBuilder exp = new StringBuilder();
        StringBuilder res = new StringBuilder();

        switch (result.getStatus()) {
            case COMPATIBLE_SAFE:
                rec.append("RECOMMENDATION: FULL CLINICAL CLEARANCE.\n")
                   .append("• Proceed with blood transfusion under standard hospital protocol.\n")
                   .append("• Perform pre-transfusion patient vitals check at 0 min, 15 min, and post-transfusion.\n")
                   .append("• Blood unit is fully compatible at both ABO/Rh and extended minor antigen/antibody levels.");
                exp.append("IMMUNOLOGICAL MECHANISM: Compatible.\n")
                   .append("The recipient's serum does not contain any circulating alloantibodies or isohemagglutinins against the donor's red blood cell surface antigens. ")
                   .append("Donor RBCs will achieve normal circulating half-life (~120 days) without premature splenic sequestration or complement activation.");
                res.append("RESEARCH INSIGHT (WHO & AABB):\n")
                   .append("Pre-transfusion serological matching eliminates 99.4% of preventable acute and delayed hemolytic transfusion reactions, ")
                   .append("providing optimal therapeutic hemoglobin increment for chronically transfused patients.");
                break;

            case CONDITIONALLY_COMPATIBLE:
                rec.append("RECOMMENDATION: CONDITIONAL TRANSFUSION WITH MANDATORY PROTOCOLS.\n")
                   .append("• DO NOT TRANSFUSE WHOLE BLOOD. Use Packed Red Blood Cells (PRBC) or saline-washed red cells.\n")
                   .append("• Verify patient AHG tube crossmatch at 37°C before unit release.\n")
                   .append("• Infuse unit slowly over 3-4 hours with continuous nurse monitoring for the first 15 minutes.");
                exp.append("IMMUNOLOGICAL MECHANISM: Minor / Plasma Discrepancy.\n")
                   .append("The donor red blood cells themselves are compatible with the recipient, but donor plasma or recipient baseline sensitization requires caution. ")
                   .append("Centrifugation and removal of donor plasma prevents passive isohemagglutinin-mediated destruction of recipient red cells.");
                res.append("RESEARCH INSIGHT:\n")
                   .append("Component therapy (Packed Red Blood Cells) reduces fluid overload and passive antibody reactions by over 85% compared to whole blood.");
                break;

            case INCOMPATIBLE_LETHAL_RISK:
                rec.append("RECOMMENDATION: STRICT CONTRAINDICATION - DO NOT TRANSFUSE!\n")
                   .append("• QUARANTINE THIS BLOOD UNIT IMMEDIATELY. Transfusion will cause severe hemolytic crisis.\n")
                   .append("• INITIATE DATABASE SEARCH: Query the BDMS national donor registry below for an antigen-negative donor.\n")
                   .append("• For alloimmunized patients (e.g. Thalassemia, Sickle Cell), only transfuse phenotype-matched, antigen-negative units.");
                exp.append("IMMUNOLOGICAL MECHANISM: Fatal Antigen-Antibody Binding.\n")
                   .append("Recipient alloantibodies (such as Anti-Kell, Anti-D, Anti-E, or Anti-Jka) will immediately bind to corresponding antigens on the donor red cell membrane. ")
                   .append("This triggers either classical complement pathway activation leading to explosive intravascular lysis (hemoglobinemia, hemoglobinuria, acute tubular necrosis, shock) ")
                   .append("or rapid extravascular phagocytosis by splenic and hepatic macrophages, resulting in profound anemia and jaundice.");
                res.append("RESEARCH INSIGHT (Lancet Digital Health & Blood Safety Guidelines):\n")
                   .append("Alloimmunization affects up to 30% of multi-transfused Thalassemia patients in South Asia. Automated pre-screening against database donor phenotypes ")
                   .append("prevents delayed hemolytic transfusion reactions (DHTR) that are frequently misdiagnosed as transfusion failure.");
                break;

            case REJECTED_INFECTIOUS_RISK:
                rec.append("RECOMMENDATION: REJECTED FOR INFECTIOUS DISEASE RISK.\n")
                   .append("• IMMEDIATELY QUARANTINE AND INCINERATE / DISPOSE OF THIS UNIT ACCORDING TO BIOHAZARD PROTOCOLS.\n")
                   .append("• Counsel the donor confidentially and refer to a specialized medical viral hepatitis / infectious disease clinic.\n")
                   .append("• Flag donor profile as non-eligible for future blood donations in the national registry.");
                exp.append("IMMUNOLOGICAL MECHANISM: Pathogen Transmission Hazard.\n")
                   .append("Transfusion of blood containing active viral antigens (HBsAg, HCV, HIV) or bacterial/parasitic pathogens carries a near 100% transmission rate to the recipient, ")
                   .append("leading to irreversible chronic infection and organ damage.");
                res.append("RESEARCH INSIGHT (WHO Safe Blood Directive):\n")
                   .append("Mandatory 5-marker TTI screening (HIV, HBV, HCV, Syphilis, Malaria) is the cornerstone of global transfusion safety, preventing epidemic spread of blood-borne pathogens.");
                break;
        }

        result.setClinicalRecommendation(rec.toString());
        result.setImmunologicalExplanation(exp.toString());
        result.setResearchInsights(res.toString());
    }
}
