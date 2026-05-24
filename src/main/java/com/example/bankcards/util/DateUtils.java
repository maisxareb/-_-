package com.example.bankcards.util;

import lombok.experimental.UtilityClass;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@UtilityClass
public class DateUtils {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter HUMAN_READABLE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public boolean isExpired(LocalDate date) {
        return date != null && date.isBefore(LocalDate.now());
    }

    public boolean isValid(LocalDate date) {
        return date != null && !date.isBefore(LocalDate.now());
    }

    public long daysUntilExpiry(LocalDate expiryDate) {
        if (expiryDate == null) return 0;
        return ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }

    public String format(LocalDate date) {
        return date != null ? date.format(DATE_FORMATTER) : null;
    }

    public String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATE_TIME_FORMATTER) : null;
    }

    public String formatHumanReadable(LocalDate date) {
        return date != null ? date.format(HUMAN_READABLE_FORMATTER) : null;
    }

    public LocalDate parse(String dateStr) {
        try {
            return dateStr != null ? LocalDate.parse(dateStr, DATE_FORMATTER) : null;
        } catch (Exception e) {
            return null;
        }
    }

    public boolean isToday(LocalDate date) {
        return date != null && date.equals(LocalDate.now());
    }

    public LocalDate generateDefaultExpiryDate() {
        return LocalDate.now().plusYears(3);
    }
}