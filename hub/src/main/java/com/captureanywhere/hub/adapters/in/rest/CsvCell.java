package com.captureanywhere.hub.adapters.in.rest;

import java.util.regex.Pattern;

/**
 * Writes one value as a CSV cell: neutralises formulas first, then quotes as in RFC 4180 (CA-40).
 */
final class CsvCell {

    /** A cell that starts with one of these characters can run as a formula in a spreadsheet (OWASP). */
    private static final String FORMULA_STARTS = "=+-@\t\r\n";

    private static final Pattern PHONE_NUMBER = Pattern.compile("\\+?[0-9][0-9 ().-]*");

    private CsvCell() {
    }

    static String text(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return quote(neutralise(value));
    }

    /** A real phone number keeps its leading "+". Anything else is treated as text. */
    static String phone(String value) {
        if (value != null && PHONE_NUMBER.matcher(value).matches()) {
            return value;
        }
        return text(value);
    }

    private static String neutralise(String value) {
        boolean startsLikeAFormula = FORMULA_STARTS.indexOf(value.charAt(0)) >= 0;
        return startsLikeAFormula ? "'" + value : value;
    }

    private static String quote(String value) {
        boolean needsQuotes = value.contains(",") || value.contains(";") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
