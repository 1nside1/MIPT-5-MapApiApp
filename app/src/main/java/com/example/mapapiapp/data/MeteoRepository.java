package com.example.mapapiapp.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.mapapiapp.model.Place;
import com.example.mapapiapp.model.PlaceForecast;
import com.google.firebase.auth.FirebaseAuth;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Coordinates asynchronous meteo.lt API requests and local SQLite caching.
 */
public class MeteoRepository {

    private static final long PLACES_TTL_MS = 24L * 60L * 60L * 1000L;
    private static final long FORECAST_TTL_MS = 60L * 60L * 1000L;

    public interface PlacesCallback {
        void onSuccess(List<Place> places, boolean fromCache, String warningMessage);
        void onError(String errorMessage);
        void onAuthRequired();
    }

    public interface ForecastCallback {
        void onSuccess(PlaceForecast forecast, String warningMessage);
        void onError(String errorMessage);
        void onAuthRequired();
    }

    private final MeteoDbHelper dbHelper;
    private final MeteoApiClient apiClient;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private final AtomicBoolean released = new AtomicBoolean(false);

    public MeteoRepository(Context context) {
        this.dbHelper = new MeteoDbHelper(context);
        this.apiClient = new MeteoApiClient();
        this.executor = Executors.newFixedThreadPool(2);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Loads places from SQLite if fresh, otherwise fetches from the API with cache fallback on error.
     */
    public void loadPlaces(boolean forceRefresh, PlacesCallback callback) {
        if (released.get()) {
            return;
        }
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            post(() -> callback.onAuthRequired());
            return;
        }

        executor.execute(() -> {
            List<Place> cached = dbHelper.getAllPlaces();
            long updatedAt = dbHelper.getPlacesUpdatedAt();
            long now = System.currentTimeMillis();
            boolean cacheFresh = !cached.isEmpty() && (now - updatedAt) < PLACES_TTL_MS;

            if (!forceRefresh && cacheFresh) {
                post(() -> callback.onSuccess(cached, true, null));
                return;
            }

            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                post(callback::onAuthRequired);
                return;
            }

            try {
                List<Place> fresh = apiClient.fetchPlaces();
                long fetchedAt = System.currentTimeMillis();
                dbHelper.replacePlaces(fresh, fetchedAt);
                List<Place> stored = dbHelper.getAllPlaces();
                post(() -> callback.onSuccess(stored, false, null));
            } catch (MeteoApiClient.UnauthenticatedException authEx) {
                post(callback::onAuthRequired);
            } catch (Exception ex) {
                String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                if (!cached.isEmpty()) {
                    post(() -> callback.onSuccess(cached, true, message));
                } else {
                    post(() -> callback.onError(message));
                }
            }
        });
    }

    /**
     * Loads a place's long-term forecast from SQLite if fresh, otherwise fetches from API with cache fallback.
     */
    public void loadForecast(String placeCode, boolean forceRefresh, ForecastCallback callback) {
        if (released.get()) {
            return;
        }
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            post(callback::onAuthRequired);
            return;
        }

        executor.execute(() -> {
            PlaceForecast cached = dbHelper.getForecast(placeCode);
            long now = System.currentTimeMillis();
            boolean cacheFresh = cached != null
                    && !cached.getEntries().isEmpty()
                    && (now - cached.getFetchedAtMillis()) < FORECAST_TTL_MS;

            if (!forceRefresh && cacheFresh) {
                post(() -> callback.onSuccess(cached, null));
                return;
            }

            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                post(callback::onAuthRequired);
                return;
            }

            try {
                MeteoJsonParser.ParsedForecastPayload payload = apiClient.fetchLongTermForecast(placeCode);
                dbHelper.saveForecast(
                        placeCode,
                        payload.forecast.getForecastCreationTimeUtc(),
                        payload.timestampsJson,
                        payload.forecast.getFetchedAtMillis()
                );
                post(() -> callback.onSuccess(payload.forecast, null));
            } catch (MeteoApiClient.UnauthenticatedException authEx) {
                post(callback::onAuthRequired);
            } catch (Exception ex) {
                String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                if (cached != null && !cached.getEntries().isEmpty()) {
                    post(() -> callback.onSuccess(cached, message));
                } else {
                    post(() -> callback.onError(message));
                }
            }
        });
    }

    public void shutdown() {
        if (released.compareAndSet(false, true)) {
            executor.shutdownNow();
            mainHandler.removeCallbacksAndMessages(null);
        }
    }

    private void post(Runnable runnable) {
        if (!released.get()) {
            mainHandler.post(() -> {
                if (!released.get()) {
                    runnable.run();
                }
            });
        }
    }
}
