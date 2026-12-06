package com.example.mapapiapp.model;

/**
 * Single timestamp entry from a meteo.lt long-term weather forecast.
 */
public class ForecastEntry {
    private final String forecastTimeUtc;
    private final double airTemperature;
    private final double feelsLikeTemperature;
    private final double windSpeed;
    private final double windGust;
    private final int windDirection;
    private final int cloudCover;
    private final int seaLevelPressure;
    private final int relativeHumidity;
    private final double totalPrecipitation;
    private final String conditionCode;

    public ForecastEntry(
            String forecastTimeUtc,
            double airTemperature,
            double feelsLikeTemperature,
            double windSpeed,
            double windGust,
            int windDirection,
            int cloudCover,
            int seaLevelPressure,
            int relativeHumidity,
            double totalPrecipitation,
            String conditionCode
    ) {
        this.forecastTimeUtc = forecastTimeUtc;
        this.airTemperature = airTemperature;
        this.feelsLikeTemperature = feelsLikeTemperature;
        this.windSpeed = windSpeed;
        this.windGust = windGust;
        this.windDirection = windDirection;
        this.cloudCover = cloudCover;
        this.seaLevelPressure = seaLevelPressure;
        this.relativeHumidity = relativeHumidity;
        this.totalPrecipitation = totalPrecipitation;
        this.conditionCode = conditionCode;
    }

    public String getForecastTimeUtc() {
        return forecastTimeUtc;
    }

    public double getAirTemperature() {
        return airTemperature;
    }

    public double getFeelsLikeTemperature() {
        return feelsLikeTemperature;
    }

    public double getWindSpeed() {
        return windSpeed;
    }

    public double getWindGust() {
        return windGust;
    }

    public int getWindDirection() {
        return windDirection;
    }

    public int getCloudCover() {
        return cloudCover;
    }

    public int getSeaLevelPressure() {
        return seaLevelPressure;
    }

    public int getRelativeHumidity() {
        return relativeHumidity;
    }

    public double getTotalPrecipitation() {
        return totalPrecipitation;
    }

    public String getConditionCode() {
        return conditionCode;
    }
}
