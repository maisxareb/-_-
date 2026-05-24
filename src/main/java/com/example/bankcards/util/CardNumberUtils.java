package com.example.bankcards.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class CardNumberUtils {

    private static final int CARD_NUMBER_LENGTH = 16;
    private static final int MASKED_LENGTH = 4;
    private static final String MASK_CHARACTER = "*";
    private static final String MASK_GROUP = "****";
    private static final String SPACE = " ";

    public String mask(String cardNumber) {
        if (cardNumber == null || cardNumber.isEmpty()) {
            return "**** **** **** ****";
        }

        String cleaned = cardNumber.replaceAll("\\s+", "");

        if (cleaned.length() < CARD_NUMBER_LENGTH) {
            return "**** **** **** ****";
        }

        String last4 = cleaned.substring(cleaned.length() - MASKED_LENGTH);
        return String.format("%s %s %s %s", MASK_GROUP, MASK_GROUP, MASK_GROUP, last4);
    }

    public boolean isValidLuhn(String cardNumber) {
        if (cardNumber == null) return false;

        String cleaned = cardNumber.replaceAll("\\s+", "");
        if (!cleaned.matches("\\d+")) return false;

        int sum = 0;
        boolean alternate = false;

        for (int i = cleaned.length() - 1; i >= 0; i--) {
            int n = Integer.parseInt(cleaned.substring(i, i + 1));
            if (alternate) {
                n *= 2;
                if (n > 9) {
                    n = (n % 10) + 1;
                }
            }
            sum += n;
            alternate = !alternate;
        }

        return (sum % 10 == 0);
    }

    public String detectCardType(String cardNumber) {
        if (cardNumber == null || cardNumber.isEmpty()) return "UNKNOWN";

        String cleaned = cardNumber.replaceAll("\\s+", "");

        if (cleaned.matches("^4[0-9]{12}(?:[0-9]{3})?$")) {
            return "VISA";
        } else if (cleaned.matches("^5[1-5][0-9]{14}$")) {
            return "MASTERCARD";
        } else if (cleaned.matches("^3[47][0-9]{13}$")) {
            return "AMERICAN_EXPRESS";
        } else if (cleaned.matches("^6(?:011|5[0-9]{2})[0-9]{12}$")) {
            return "DISCOVER";
        } else if (cleaned.matches("^(?:2131|1800|35\\d{3})\\d{11}$")) {
            return "JCB";
        } else if (cleaned.matches("^3(?:0[0-5]|[68][0-9])[0-9]{11}$")) {
            return "DINERS_CLUB";
        } else if (cleaned.matches("^(220[0-4])\\d+$")) {
            return "MIR";
        }

        return "UNKNOWN";
    }

    public String formatWithSpaces(String cardNumber) {
        if (cardNumber == null) return "";

        String cleaned = cardNumber.replaceAll("\\s+", "");
        if (cleaned.length() != CARD_NUMBER_LENGTH) return cardNumber;

        return String.format("%s %s %s %s",
                cleaned.substring(0, 4),
                cleaned.substring(4, 8),
                cleaned.substring(8, 12),
                cleaned.substring(12, 16));
    }
}