package com.example.mapapiapp.model;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Represents a meteorological place returned by the meteo.lt places endpoint.
 */
public class Place {

    private static final Pattern DIACRITICS_PATTERN =
            Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private final String code;
    private final String name;
    private final String administrativeDivision;
    private final String countryCode;
    private final double latitude;
    private final double longitude;
    private String normalizedName;

    public Place(
            String code,
            String name,
            String administrativeDivision,
            String countryCode,
            double latitude,
            double longitude
    ) {
        this.code = code;
        this.name = name;
        this.administrativeDivision = administrativeDivision;
        this.countryCode = countryCode;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getAdministrativeDivision() {
        return administrativeDivision;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    /**
     * Returns the diacritic-stripped, lowercased place name cached for fast search filtering.
     */
    public String getNormalizedName() {
        if (normalizedName == null) {
            normalizedName = normalizeForSearch(name);
        }
        return normalizedName;
    }

    /**
     * Normalizes text for accent-insensitive, case-insensitive search matching.
     */
    public static String normalizeForSearch(String input) {
        if (input == null) {
            return "";
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        String decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT);
    }
}
