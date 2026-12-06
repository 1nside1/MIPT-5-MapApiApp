package com.example.mapapiapp.ui;

import android.content.Context;

import com.example.mapapiapp.R;
import com.example.mapapiapp.model.ForecastEntry;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Formats meteo.lt forecast timestamps, condition codes, and entry slices for UI display.
 */
public final class ForecastUiHelper {

    private static final int MAX_LIST_ENTRIES = 48;

    private ForecastUiHelper() {
    }

    /**
     * Parses a meteo.lt UTC timestamp string ("yyyy-MM-dd HH:mm:ss") into epoch milliseconds.
     */
    public static long parseUtcMillis(String utcString) {
        if (utcString == null || utcString.isEmpty()) {
            return -1L;
        }
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        parser.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            Date parsed = parser.parse(utcString);
            return parsed != null ? parsed.getTime() : -1L;
        } catch (ParseException e) {
            return -1L;
        }
    }

    /**
     * Formats a meteo.lt UTC timestamp string into local date/time ("MM-dd HH:mm").
     */
    public static String formatLocalShort(String utcString) {
        long millis = parseUtcMillis(utcString);
        if (millis <= 0L) {
            return utcString != null ? utcString : "";
        }
        SimpleDateFormat out = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());
        out.setTimeZone(TimeZone.getDefault());
        return out.format(new Date(millis));
    }

    /**
     * Formats an epoch timestamp into local date/time ("yyyy-MM-dd HH:mm").
     */
    public static String formatEpochLocal(long epochMillis) {
        SimpleDateFormat out = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        out.setTimeZone(TimeZone.getDefault());
        return out.format(new Date(epochMillis));
    }

    /**
     * Returns up to 48 upcoming entries starting from the entry nearest to the current time.
     */
    public static List<ForecastEntry> selectUpcomingEntries(List<ForecastEntry> allEntries, long nowMillis) {
        if (allEntries == null || allEntries.isEmpty()) {
            return new ArrayList<>();
        }
        int startIndex = 0;
        long thresholdMillis = nowMillis - (30L * 60L * 1000L);
        for (int i = 0; i < allEntries.size(); i++) {
            long entryMillis = parseUtcMillis(allEntries.get(i).getForecastTimeUtc());
            if (entryMillis >= thresholdMillis) {
                startIndex = i;
                break;
            }
        }
        int endIndex = Math.min(allEntries.size(), startIndex + MAX_LIST_ENTRIES);
        return new ArrayList<>(allEntries.subList(startIndex, endIndex));
    }

    /**
     * Maps a meteo.lt conditionCode to a localized string.
     */
    public static String formatCondition(Context context, String conditionCode) {
        if (conditionCode == null) {
            return context.getString(R.string.cond_unknown);
        }
        switch (conditionCode) {
            case "clear":
                return context.getString(R.string.cond_clear);
            case "partly-cloudy":
                return context.getString(R.string.cond_partly_cloudy);
            case "cloudy-with-sunny-intervals":
                return context.getString(R.string.cond_cloudy_sunny_intervals);
            case "cloudy":
                return context.getString(R.string.cond_cloudy);
            case "thunder":
                return context.getString(R.string.cond_thunder);
            case "isolated-thunderstorms":
                return context.getString(R.string.cond_isolated_thunderstorms);
            case "thunderstorms":
                return context.getString(R.string.cond_thunderstorms);
            case "heavy-rain-with-thunderstorms":
                return context.getString(R.string.cond_heavy_rain_thunderstorms);
            case "light-rain":
                return context.getString(R.string.cond_light_rain);
            case "rain":
                return context.getString(R.string.cond_rain);
            case "heavy-rain":
                return context.getString(R.string.cond_heavy_rain);
            case "light-sleet":
                return context.getString(R.string.cond_light_sleet);
            case "sleet":
                return context.getString(R.string.cond_sleet);
            case "freezing-rain":
                return context.getString(R.string.cond_freezing_rain);
            case "hail":
                return context.getString(R.string.cond_hail);
            case "light-snow":
                return context.getString(R.string.cond_light_snow);
            case "snow":
                return context.getString(R.string.cond_snow);
            case "heavy-snow":
                return context.getString(R.string.cond_heavy_snow);
            case "fog":
                return context.getString(R.string.cond_fog);
            default:
                return context.getString(R.string.cond_unknown);
        }
    }
}
