package com.bdms.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Utility functions for Date conversions and calculations.
 */
public class DateUtils {

    public static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public static String formatDisplay(LocalDate date) {
        if (date == null) return "Never Donated";
        return date.format(DISPLAY_FORMATTER);
    }

    public static String formatIso(LocalDate date) {
        if (date == null) return "";
        return date.format(ISO_FORMATTER);
    }

    public static LocalDate parseIso(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        try {
            return LocalDate.parse(text.trim(), ISO_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static String getRelativeDaysAgo(LocalDate date) {
        if (date == null) return "Never";
        long days = ChronoUnit.DAYS.between(date, LocalDate.now());
        if (days == 0) return "Today";
        if (days == 1) return "Yesterday";
        if (days < 30) return days + " days ago";
        if (days < 365) return (days / 30) + " months ago";
        return (days / 365) + " years ago";
    }
}
