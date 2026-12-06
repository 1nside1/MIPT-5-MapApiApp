package com.example.mapapiapp.data;

import android.net.Uri;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.example.mapapiapp.model.Place;

/**
 * HTTP client for the meteo.lt API using HttpURLConnection.
 * Verifies an authenticated Firebase user before every external request.
 */
public class MeteoApiClient {

    private static final String BASE_URL = "https://api.meteo.lt/v1";
    private static final int CONNECT_TIMEOUT_MS = 12_000;
    private static final int READ_TIMEOUT_MS = 15_000;
    private static final long AUTH_TOKEN_TIMEOUT_SECONDS = 10L;

    /**
     * Thrown when an external API call is attempted without a signed-in Firebase user.
     */
    public static class UnauthenticatedException extends IOException {
        public UnauthenticatedException() {
            super("Firebase user is not authenticated.");
        }
    }

    /**
     * Fetches all available places from GET /v1/places.
     */
    public List<Place> fetchPlaces() throws IOException, JSONException {
        requireAuthenticatedUser();
        String json = executeGet(BASE_URL + "/places");
        return MeteoJsonParser.parsePlaces(json);
    }

    /**
     * Fetches the long-term forecast for the specified place code.
     */
    public MeteoJsonParser.ParsedForecastPayload fetchLongTermForecast(String placeCode)
            throws IOException, JSONException {
        requireAuthenticatedUser();
        String encodedCode = Uri.encode(placeCode);
        String url = BASE_URL + "/places/" + encodedCode + "/forecasts/long-term";
        String json = executeGet(url);
        return MeteoJsonParser.parseForecastResponse(placeCode, json, System.currentTimeMillis());
    }

    /**
     * Verifies that a Firebase user is signed in and has a valid, non-revoked ID token.
     */
    private void requireAuthenticatedUser() throws IOException {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            throw new UnauthenticatedException();
        }
        try {
            GetTokenResult result = Tasks.await(
                    user.getIdToken(false),
                    AUTH_TOKEN_TIMEOUT_SECONDS,
                    TimeUnit.SECONDS
            );
            if (result == null || result.getToken() == null || result.getToken().isEmpty()) {
                throw new UnauthenticatedException();
            }
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof FirebaseAuthException) {
                throw new UnauthenticatedException();
            }
            if (cause instanceof FirebaseNetworkException || cause instanceof IOException) {
                throw new IOException("Network error while verifying Firebase session.", cause);
            }
            throw new UnauthenticatedException();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while verifying Firebase session.", e);
        } catch (TimeoutException e) {
            throw new IOException("Timed out while verifying Firebase session.", e);
        }
    }

    private String executeGet(String urlString) throws IOException {
        requireAuthenticatedUser();
        HttpURLConnection connection = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "MapApiApp/1.0 (Android)");

            int responseCode = connection.getResponseCode();
            if (responseCode < 200 || responseCode >= 300) {
                throw new IOException("HTTP " + responseCode);
            }

            try (InputStream is = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(
                         new InputStreamReader(is, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                char[] buffer = new char[8192];
                int read;
                while ((read = reader.read(buffer)) != -1) {
                    sb.append(buffer, 0, read);
                }
                return sb.toString();
            }
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
