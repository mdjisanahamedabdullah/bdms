package com.bdms.model;

import java.util.*;

/**
 * Medical RBC (Red Blood Cell) compatibility rules.
 * Essential for the Emergency Donor Match Finder.
 */
public class BloodGroupCompatibility {

    public static final String[] BLOOD_GROUPS = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};

    // Recipient -> List of compatible Donors
    private static final Map<String, List<String>> CAN_RECEIVE_FROM = new HashMap<>();

    // Donor -> List of compatible Recipients
    private static final Map<String, List<String>> CAN_DONATE_TO = new HashMap<>();

    static {
        // Who can give to A+
        CAN_RECEIVE_FROM.put("A+", Arrays.asList("A+", "A-", "O+", "O-"));
        // Who can give to A-
        CAN_RECEIVE_FROM.put("A-", Arrays.asList("A-", "O-"));

        // Who can give to B+
        CAN_RECEIVE_FROM.put("B+", Arrays.asList("B+", "B-", "O+", "O-"));
        // Who can give to B-
        CAN_RECEIVE_FROM.put("B-", Arrays.asList("B-", "O-"));

        // Who can give to AB+ (Universal Recipient)
        CAN_RECEIVE_FROM.put("AB+", Arrays.asList("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"));
        // Who can give to AB-
        CAN_RECEIVE_FROM.put("AB-", Arrays.asList("AB-", "A-", "B-", "O-"));

        // Who can give to O+
        CAN_RECEIVE_FROM.put("O+", Arrays.asList("O+", "O-"));
        // Who can give to O- (Only O-)
        CAN_RECEIVE_FROM.put("O-", Collections.singletonList("O-"));

        // Build inverse CAN_DONATE_TO map
        for (String bg : BLOOD_GROUPS) {
            CAN_DONATE_TO.put(bg, new ArrayList<>());
        }
        for (Map.Entry<String, List<String>> entry : CAN_RECEIVE_FROM.entrySet()) {
            String recipient = entry.getKey();
            for (String donor : entry.getValue()) {
                CAN_DONATE_TO.get(donor).add(recipient);
            }
        }
    }

    /**
     * Checks if a donor with `donorGroup` can safely donate red blood cells to `recipientGroup`.
     */
    public static boolean isCompatible(String donorGroup, String recipientGroup) {
        if (donorGroup == null || recipientGroup == null) return false;
        List<String> compatibleDonors = CAN_RECEIVE_FROM.get(recipientGroup.trim().toUpperCase());
        return compatibleDonors != null && compatibleDonors.contains(donorGroup.trim().toUpperCase());
    }

    /**
     * Returns list of donor blood groups compatible with the given recipient group.
     */
    public static List<String> getCompatibleDonorsFor(String recipientGroup) {
        if (recipientGroup == null) return Collections.emptyList();
        List<String> list = CAN_RECEIVE_FROM.get(recipientGroup.trim().toUpperCase());
        return list != null ? Collections.unmodifiableList(list) : Collections.emptyList();
    }

    /**
     * Alias for getCompatibleDonorsFor.
     */
    public static List<String> getCompatibleDonorGroups(String recipientGroup) {
        return getCompatibleDonorsFor(recipientGroup);
    }

    /**
     * Returns list of recipient blood groups that this donor can give to.
     */
    public static List<String> getCompatibleRecipientsFor(String donorGroup) {
        if (donorGroup == null) return Collections.emptyList();
        List<String> list = CAN_DONATE_TO.get(donorGroup.trim().toUpperCase());
        return list != null ? Collections.unmodifiableList(list) : Collections.emptyList();
    }

    public static boolean isUniversalDonor(String group) {
        return "O-".equalsIgnoreCase(group);
    }

    public static boolean isUniversalRecipient(String group) {
        return "AB+".equalsIgnoreCase(group);
    }
}
