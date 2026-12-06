package com.example.mapapiapp.data;

import com.example.mapapiapp.model.ForecastEntry;
import com.example.mapapiapp.model.Place;
import com.example.mapapiapp.model.PlaceForecast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses JSON payloads returned by the meteo.lt API and cached forecast JSON arrays.
 */
public final class MeteoJsonParser {

    private MeteoJsonParser() {
    }

    /**
     * Parsed forecast response paired with the raw timestamps JSON array for SQLite caching.
     */
    public static final class ParsedForecastPayload {
        public final PlaceForecast forecast;
        public final String timestampsJson;

        public ParsedForecastPayload(PlaceForecast forecast, String timestampsJson) {
            this.forecast = forecast;
            this.timestampsJson = timestampsJson;
        }
    }

    /**
     * Parses the JSON array returned by GET /v1/places.
     */
    public static List<Place> parsePlaces(String json) throws JSONException {
        JSONArray array = new JSONArray(json);
        List<Place> places = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.optJSONObject(i);
            if (obj == null) {
                continue;
            }
            String code = obj.optString("code", "").trim();
            String name = obj.optString("name", "").trim();
            if (code.isEmpty() || name.isEmpty()) {
                continue;
            }
            JSONObject coords = obj.optJSONObject("coordinates");
            if (coords == null || coords.isNull("latitude") || coords.isNull("longitude")) {
                continue;
            }
            double latitude = coords.optDouble("latitude", Double.NaN);
            double longitude = coords.optDouble("longitude", Double.NaN);
            if (Double.isNaN(latitude) || Double.isNaN(longitude)) {
                continue;
            }
            String adminDivision = obj.isNull("administrativeDivision")
                    ? ""
                    : obj.optString("administrativeDivision", "").trim();
            String countryCode = obj.isNull("countryCode")
                    ? ""
                    : obj.optString("countryCode", "").trim();

            places.add(new Place(code, name, adminDivision, countryCode, latitude, longitude));
        }
        return places;
    }

    /**
     * Parses the JSON object returned by GET /v1/places/{code}/forecasts/long-term.
     */
    public static ParsedForecastPayload parseForecastResponse(
            String placeCode,
            String json,
            long fetchedAtMillis
    ) throws JSONException {
        JSONObject root = new JSONObject(json);
        String creationTime = root.optString("forecastCreationTimeUtc", "");
        JSONArray timestampsArray = root.optJSONArray("forecastTimestamps");
        String timestampsJson = timestampsArray != null ? timestampsArray.toString() : "[]";
        List<ForecastEntry> entries = parseForecastTimestamps(timestampsArray);
        PlaceForecast forecast = new PlaceForecast(
                placeCode,
                creationTime,
                fetchedAtMillis,
                false,
                entries
        );
        return new ParsedForecastPayload(forecast, timestampsJson);
    }

    /**
     * Parses a JSON array string of forecast timestamp objects from cache.
     */
    public static List<ForecastEntry> parseForecastTimestamps(String timestampsJson) throws JSONException {
        if (timestampsJson == null || timestampsJson.trim().isEmpty()) {
            return new ArrayList<>();
        }
        return parseForecastTimestamps(new JSONArray(timestampsJson));
    }

    private static List<ForecastEntry> parseForecastTimestamps(JSONArray array) {
        if (array == null) {
            return new ArrayList<>();
        }
        List<ForecastEntry> entries = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) {
                continue;
            }
            String timeUtc = item.optString("forecastTimeUtc", "");
            if (timeUtc.isEmpty()) {
                continue;
            }
            double airTemp = item.optDouble("airTemperature", 0.0);
            double feelsLike = item.optDouble("feelsLikeTemperature", airTemp);
            double windSpeed = item.optDouble("windSpeed", 0.0);
            double windGust = item.optDouble("windGust", windSpeed);
            int windDir = item.optInt("windDirection", 0);
            int cloudCover = item.optInt("cloudCover", 0);
            int pressure = item.optInt("seaLevelPressure", 0);
            int humidity = item.optInt("relativeHumidity", 0);
            double precipitation = item.optDouble("totalPrecipitation", 0.0);
            String conditionCode = item.isNull("conditionCode")
                    ? "null"
                    : item.optString("conditionCode", "null");

            entries.add(new ForecastEntry(
                    timeUtc,
                    airTemp,
                    feelsLike,
                    windSpeed,
                    windGust,
                    windDir,
                    cloudCover,
                    pressure,
                    humidity,
                    precipitation,
                    conditionCode
            ));
        }
        return entries;
    }
}
