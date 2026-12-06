package com.example.mapapiapp.model;

import java.util.Collections;
import java.util.List;

/**
 * Forecast payload for a specific place, including cache metadata.
 */
public class PlaceForecast {
    private final String placeCode;
    private final String forecastCreationTimeUtc;
    private final long fetchedAtMillis;
    private final boolean fromCache;
    private final List<ForecastEntry> entries;

    public PlaceForecast(
            String placeCode,
            String forecastCreationTimeUtc,
            long fetchedAtMillis,
            boolean fromCache,
            List<ForecastEntry> entries
    ) {
        this.placeCode = placeCode;
        this.forecastCreationTimeUtc = forecastCreationTimeUtc;
        this.fetchedAtMillis = fetchedAtMillis;
        this.fromCache = fromCache;
        this.entries = entries == null ? Collections.emptyList() : Collections.unmodifiableList(entries);
    }

    public String getPlaceCode() {
        return placeCode;
    }

    public String getForecastCreationTimeUtc() {
        return forecastCreationTimeUtc;
    }

    public long getFetchedAtMillis() {
        return fetchedAtMillis;
    }

    public boolean isFromCache() {
        return fromCache;
    }

    public List<ForecastEntry> getEntries() {
        return entries;
    }
}
