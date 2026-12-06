package com.example.mapapiapp.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.mapapiapp.model.ForecastEntry;
import com.example.mapapiapp.model.Place;
import com.example.mapapiapp.model.PlaceForecast;

import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * Local SQLite cache for meteo.lt places and long-term forecasts.
 */
public class MeteoDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "meteo_cache.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_PLACES = "places";
    private static final String COL_PLACE_CODE = "code";
    private static final String COL_PLACE_NAME = "name";
    private static final String COL_ADMIN_DIVISION = "administrative_division";
    private static final String COL_COUNTRY_CODE = "country_code";
    private static final String COL_LATITUDE = "latitude";
    private static final String COL_LONGITUDE = "longitude";
    private static final String COL_UPDATED_AT = "updated_at";

    private static final String TABLE_FORECASTS = "forecasts";
    private static final String COL_FORECAST_PLACE_CODE = "place_code";
    private static final String COL_FORECAST_CREATION_TIME = "forecast_creation_time";
    private static final String COL_TIMESTAMPS_JSON = "timestamps_json";
    private static final String COL_FETCHED_AT = "fetched_at";

    public MeteoDbHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_PLACES + " ("
                + COL_PLACE_CODE + " TEXT PRIMARY KEY, "
                + COL_PLACE_NAME + " TEXT NOT NULL, "
                + COL_ADMIN_DIVISION + " TEXT NOT NULL, "
                + COL_COUNTRY_CODE + " TEXT, "
                + COL_LATITUDE + " REAL NOT NULL, "
                + COL_LONGITUDE + " REAL NOT NULL, "
                + COL_UPDATED_AT + " INTEGER NOT NULL)");

        db.execSQL("CREATE INDEX idx_places_admin ON " + TABLE_PLACES
                + "(" + COL_ADMIN_DIVISION + ")");

        db.execSQL("CREATE TABLE " + TABLE_FORECASTS + " ("
                + COL_FORECAST_PLACE_CODE + " TEXT PRIMARY KEY, "
                + COL_FORECAST_CREATION_TIME + " TEXT, "
                + COL_TIMESTAMPS_JSON + " TEXT NOT NULL, "
                + COL_FETCHED_AT + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PLACES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FORECASTS);
        onCreate(db);
    }

    /**
     * Replaces all cached places atomically in a single transaction.
     */
    public synchronized void replacePlaces(List<Place> places, long updatedAtMillis) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_PLACES, null, null);
            ContentValues cv = new ContentValues();
            for (Place place : places) {
                cv.clear();
                cv.put(COL_PLACE_CODE, place.getCode());
                cv.put(COL_PLACE_NAME, place.getName());
                cv.put(COL_ADMIN_DIVISION, place.getAdministrativeDivision());
                cv.put(COL_COUNTRY_CODE, place.getCountryCode());
                cv.put(COL_LATITUDE, place.getLatitude());
                cv.put(COL_LONGITUDE, place.getLongitude());
                cv.put(COL_UPDATED_AT, updatedAtMillis);
                db.insertWithOnConflict(TABLE_PLACES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Returns all cached places ordered alphabetically by name.
     */
    public synchronized List<Place> getAllPlaces() {
        List<Place> places = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String[] columns = {
                COL_PLACE_CODE,
                COL_PLACE_NAME,
                COL_ADMIN_DIVISION,
                COL_COUNTRY_CODE,
                COL_LATITUDE,
                COL_LONGITUDE
        };
        try (Cursor cursor = db.query(
                TABLE_PLACES,
                columns,
                null,
                null,
                null,
                null,
                COL_PLACE_NAME + " COLLATE NOCASE ASC"
        )) {
            while (cursor.moveToNext()) {
                places.add(new Place(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getDouble(4),
                        cursor.getDouble(5)
                ));
            }
        }
        return places;
    }

    /**
     * Returns the timestamp (epoch millis) when places were last updated, or 0 if empty.
     */
    public synchronized long getPlacesUpdatedAt() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT MAX(" + COL_UPDATED_AT + ") FROM " + TABLE_PLACES, null)) {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getLong(0);
            }
        }
        return 0L;
    }

    /**
     * Saves or updates a cached forecast payload for a place.
     */
    public synchronized void saveForecast(
            String placeCode,
            String forecastCreationTimeUtc,
            String timestampsJson,
            long fetchedAtMillis
    ) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_FORECAST_PLACE_CODE, placeCode);
        cv.put(COL_FORECAST_CREATION_TIME, forecastCreationTimeUtc);
        cv.put(COL_TIMESTAMPS_JSON, timestampsJson);
        cv.put(COL_FETCHED_AT, fetchedAtMillis);
        db.insertWithOnConflict(TABLE_FORECASTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /**
     * Loads a cached forecast for the given place code, or null if none is stored.
     */
    public synchronized PlaceForecast getForecast(String placeCode) {
        SQLiteDatabase db = getReadableDatabase();
        String[] columns = {
                COL_FORECAST_CREATION_TIME,
                COL_TIMESTAMPS_JSON,
                COL_FETCHED_AT
        };
        try (Cursor cursor = db.query(
                TABLE_FORECASTS,
                columns,
                COL_FORECAST_PLACE_CODE + " = ?",
                new String[]{placeCode},
                null,
                null,
                null
        )) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            String creationTime = cursor.getString(0);
            String timestampsJson = cursor.getString(1);
            long fetchedAt = cursor.getLong(2);
            try {
                List<ForecastEntry> entries = MeteoJsonParser.parseForecastTimestamps(timestampsJson);
                return new PlaceForecast(placeCode, creationTime, fetchedAt, true, entries);
            } catch (JSONException e) {
                return null;
            }
        }
    }
}
