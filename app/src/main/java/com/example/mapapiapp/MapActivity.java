package com.example.mapapiapp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Filter;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.mapapiapp.data.MeteoRepository;
import com.example.mapapiapp.map.MapClusterer;
import com.example.mapapiapp.map.MarkerIconFactory;
import com.example.mapapiapp.model.Place;
import com.example.mapapiapp.ui.ForecastBottomSheetController;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

import org.osmdroid.events.DelayedMapListener;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Main authenticated map screen displaying meteo.lt places with filtering, clustering, and forecasts.
 */
public class MapActivity extends AppCompatActivity {

    private static final GeoPoint LITHUANIA_CENTER = new GeoPoint(55.1694, 23.8813);
    private static final double DEFAULT_ZOOM = 7.5;
    private static final long SEARCH_DEBOUNCE_MS = 180L;
    private static final BoundingBox DEFAULT_LITHUANIA_BOUNDS =
            new BoundingBox(56.50, 26.90, 53.85, 20.90);

    private FirebaseAuth firebaseAuth;
    private final FirebaseAuth.AuthStateListener authStateListener = auth -> {
        if (auth.getCurrentUser() == null && !isFinishing() && !isDestroyed()) {
            redirectToLogin();
        }
    };
    private boolean isRedirectingToLogin = false;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearchRunnable;
    private MeteoRepository repository;
    private MarkerIconFactory iconFactory;
    private ForecastBottomSheetController forecastController;

    private View mapRoot;
    private MapView mapView;
    private TextView tvPlacesStatus;
    private MaterialButton btnRefreshPlaces;
    private MaterialButton btnLogout;
    private TextInputEditText etSearch;
    private AutoCompleteTextView dropdownMunicipality;
    private LinearProgressIndicator progressMap;
    private View errorOverlayCard;
    private TextView tvMapError;
    private MaterialButton btnRetryPlaces;

    private final List<Place> allPlaces = new ArrayList<>();
    private final List<Place> filteredPlaces = new ArrayList<>();
    private final List<String> municipalityOptions = new ArrayList<>();
    private String selectedMunicipality = "";
    private String searchQueryNormalized = "";
    private boolean lastLoadFromCache = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();
        if (firebaseAuth.getCurrentUser() == null) {
            redirectToLogin();
            return;
        }

        MapApiApplication.ensureOsmDroidConfigured(this);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_map);

        repository = new MeteoRepository(this);
        iconFactory = new MarkerIconFactory(this);
        forecastController = new ForecastBottomSheetController(
                this,
                repository,
                this::redirectToLogin
        );

        bindViews();
        applyWindowInsets();
        configureMap();
        configureFilters();

        loadPlaces(false);
    }

    @Override
    protected void onStart() {
        super.onStart();
        firebaseAuth.addAuthStateListener(authStateListener);
        if (firebaseAuth.getCurrentUser() == null) {
            redirectToLogin();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (firebaseAuth != null) {
            firebaseAuth.removeAuthStateListener(authStateListener);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        searchHandler.removeCallbacksAndMessages(null);
        if (forecastController != null) {
            forecastController.dismiss();
        }
        if (repository != null) {
            repository.shutdown();
        }
        if (mapView != null) {
            mapView.onDetach();
        }
    }

    private void bindViews() {
        mapRoot = findViewById(R.id.mapRoot);
        mapView = findViewById(R.id.mapView);
        tvPlacesStatus = findViewById(R.id.tvPlacesStatus);
        btnRefreshPlaces = findViewById(R.id.btnRefreshPlaces);
        btnLogout = findViewById(R.id.btnLogout);
        etSearch = findViewById(R.id.etSearch);
        dropdownMunicipality = findViewById(R.id.dropdownMunicipality);
        progressMap = findViewById(R.id.progressMap);
        errorOverlayCard = findViewById(R.id.errorOverlayCard);
        tvMapError = findViewById(R.id.tvMapError);
        btnRetryPlaces = findViewById(R.id.btnRetryPlaces);

        btnRefreshPlaces.setOnClickListener(v -> {
            if (mapView != null) {
                mapView.getTileProvider().clearTileCache();
                mapView.invalidate();
            }
            loadPlaces(true);
        });
        btnRetryPlaces.setOnClickListener(v -> loadPlaces(true));
        btnLogout.setOnClickListener(v -> performLogout());
    }

    private void applyWindowInsets() {
        View topContainer = findViewById(R.id.topControlsContainer);
        final int topBaseLeft = topContainer.getPaddingLeft();
        final int topBaseTop = topContainer.getPaddingTop();
        final int topBaseRight = topContainer.getPaddingRight();
        final int topBaseBottom = topContainer.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(topContainer, (v, insets) -> {
            Insets safeInsets = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(
                    topBaseLeft + safeInsets.left,
                    topBaseTop + safeInsets.top,
                    topBaseRight + safeInsets.right,
                    topBaseBottom
            );
            return insets;
        });

        final ViewGroup.MarginLayoutParams errorLp =
                (ViewGroup.MarginLayoutParams) errorOverlayCard.getLayoutParams();
        final int errBaseLeft = errorLp.leftMargin;
        final int errBaseRight = errorLp.rightMargin;
        final int errBaseBottom = errorLp.bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(errorOverlayCard, (v, insets) -> {
            Insets navBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.leftMargin = errBaseLeft + navBars.left;
            lp.rightMargin = errBaseRight + navBars.right;
            lp.bottomMargin = errBaseBottom + navBars.bottom;
            v.setLayoutParams(lp);
            return insets;
        });
    }

    private void configureMap() {
        mapView.setTileSource(createEsriWorldStreetMapTileSource());
        mapView.setTilesScaledToDpi(true);
        mapView.getTileProvider().clearTileCache();
        mapView.setMultiTouchControls(true);
        mapView.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT);
        mapView.setMinZoomLevel(4.0);
        mapView.setMaxZoomLevel(18.0);
        mapView.getController().setZoom(DEFAULT_ZOOM);
        mapView.getController().setCenter(LITHUANIA_CENTER);

        mapView.addMapListener(new DelayedMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                renderMarkers();
                return false;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                renderMarkers();
                return false;
            }
        }, 150L));
    }

    private static OnlineTileSourceBase createEsriWorldStreetMapTileSource() {
        return new OnlineTileSourceBase(
                "EsriWorldStreetMap",
                0,
                18,
                256,
                "",
                new String[]{
                        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
                }
        ) {
            @Override
            public String getTileURLString(long pMapTileIndex) {
                return getBaseUrl()
                        + MapTileIndex.getZoom(pMapTileIndex)
                        + "/"
                        + MapTileIndex.getY(pMapTileIndex)
                        + "/"
                        + MapTileIndex.getX(pMapTileIndex);
            }
        };
    }

    private void configureFilters() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                final String rawQuery = s != null ? s.toString() : "";
                if (pendingSearchRunnable != null) {
                    searchHandler.removeCallbacks(pendingSearchRunnable);
                }
                pendingSearchRunnable = () -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    searchQueryNormalized = Place.normalizeForSearch(rawQuery);
                    applyFilters(false);
                };
                searchHandler.postDelayed(pendingSearchRunnable, SEARCH_DEBOUNCE_MS);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        dropdownMunicipality.setOnItemClickListener((parent, view, position, id) -> {
            if (position == 0) {
                selectedMunicipality = "";
            } else if (position > 0 && position < municipalityOptions.size()) {
                selectedMunicipality = municipalityOptions.get(position);
            }
            applyFilters(true);
        });
    }

    private void loadPlaces(boolean forceRefresh) {
        if (firebaseAuth.getCurrentUser() == null) {
            redirectToLogin();
            return;
        }
        progressMap.setVisibility(View.VISIBLE);
        errorOverlayCard.setVisibility(View.GONE);
        btnRefreshPlaces.setEnabled(false);

        repository.loadPlaces(forceRefresh, new MeteoRepository.PlacesCallback() {
            @Override
            public void onSuccess(List<Place> places, boolean fromCache, String warningMessage) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                progressMap.setVisibility(View.GONE);
                btnRefreshPlaces.setEnabled(true);
                errorOverlayCard.setVisibility(View.GONE);

                lastLoadFromCache = fromCache;
                allPlaces.clear();
                allPlaces.addAll(places);

                populateMunicipalityDropdown();
                applyFilters(false);

                if (warningMessage != null && !warningMessage.isEmpty()) {
                    Snackbar.make(
                                    mapRoot,
                                    getString(R.string.warning_offline_cache, warningMessage),
                                    Snackbar.LENGTH_LONG
                            )
                            .setAction(R.string.action_retry, v -> loadPlaces(true))
                            .show();
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                progressMap.setVisibility(View.GONE);
                btnRefreshPlaces.setEnabled(true);
                tvPlacesStatus.setText(R.string.status_places_unavailable);
                tvMapError.setText(getString(R.string.error_places_load, errorMessage));
                errorOverlayCard.setVisibility(View.VISIBLE);
            }

            @Override
            public void onAuthRequired() {
                redirectToLogin();
            }
        });
    }

    private void populateMunicipalityDropdown() {
        Set<String> divisions = new HashSet<>();
        for (Place place : allPlaces) {
            if (!place.getAdministrativeDivision().isEmpty()) {
                divisions.add(place.getAdministrativeDivision());
            }
        }
        List<String> sortedDivisions = new ArrayList<>(divisions);
        Collator collator = Collator.getInstance(Locale.getDefault());
        collator.setStrength(Collator.PRIMARY);
        Collections.sort(sortedDivisions, collator);

        municipalityOptions.clear();
        String allLabel = getString(R.string.filter_all_municipalities);
        municipalityOptions.add(allLabel);
        municipalityOptions.addAll(sortedDivisions);

        ArrayAdapter<String> adapter = new NonFilteringArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                municipalityOptions
        );
        dropdownMunicipality.setAdapter(adapter);

        if (selectedMunicipality.isEmpty() || !divisions.contains(selectedMunicipality)) {
            selectedMunicipality = "";
            dropdownMunicipality.setText(allLabel, false);
        } else {
            dropdownMunicipality.setText(selectedMunicipality, false);
        }
    }

    private void applyFilters(boolean zoomToResults) {
        filteredPlaces.clear();
        for (Place place : allPlaces) {
            if (!selectedMunicipality.isEmpty()
                    && !selectedMunicipality.equals(place.getAdministrativeDivision())) {
                continue;
            }
            if (!searchQueryNormalized.isEmpty()) {
                if (!place.getNormalizedName().contains(searchQueryNormalized)) {
                    continue;
                }
            }
            filteredPlaces.add(place);
        }

        updateStatusLabel();

        if (zoomToResults && !filteredPlaces.isEmpty()) {
            zoomToPlaces(filteredPlaces);
        } else if (!searchQueryNormalized.isEmpty()
                && !filteredPlaces.isEmpty()
                && filteredPlaces.size() <= 15) {
            zoomToPlaces(filteredPlaces);
        } else {
            renderMarkers();
        }
    }

    private void updateStatusLabel() {
        int count = filteredPlaces.size();
        if (lastLoadFromCache) {
            tvPlacesStatus.setText(getString(R.string.status_places_count_cached, count));
        } else {
            tvPlacesStatus.setText(getString(R.string.status_places_count, count));
        }
    }

    private void zoomToPlaces(List<Place> places) {
        if (places.size() == 1) {
            Place p = places.get(0);
            mapView.getController().animateTo(new GeoPoint(p.getLatitude(), p.getLongitude()), 12.0, 400L);
            renderMarkers();
            return;
        }
        double north = -90.0;
        double south = 90.0;
        double east = -180.0;
        double west = 180.0;
        for (Place p : places) {
            north = Math.max(north, p.getLatitude());
            south = Math.min(south, p.getLatitude());
            east = Math.max(east, p.getLongitude());
            west = Math.min(west, p.getLongitude());
        }
        if (north - south < 0.02 && east - west < 0.02) {
            GeoPoint center = new GeoPoint((north + south) / 2.0, (east + west) / 2.0);
            mapView.getController().animateTo(center, 12.0, 400L);
        } else {
            BoundingBox box = new BoundingBox(north, east, south, west);
            mapView.post(() -> {
                if (mapView.getWidth() > 0 && mapView.getHeight() > 0) {
                    mapView.zoomToBoundingBox(box, true, 120);
                }
                renderMarkers();
            });
        }
    }

    private void renderMarkers() {
        if (mapView == null) {
            return;
        }
        BoundingBox visibleBounds = mapView.getWidth() > 0 && mapView.getHeight() > 0
                ? mapView.getBoundingBox()
                : DEFAULT_LITHUANIA_BOUNDS;
        double zoomLevel = mapView.getZoomLevelDouble();

        List<MapClusterer.ClusterItem> items = MapClusterer.buildItems(
                filteredPlaces,
                visibleBounds,
                zoomLevel
        );

        mapView.getOverlays().clear();
        for (MapClusterer.ClusterItem item : items) {
            Marker marker = new Marker(mapView);
            marker.setPosition(item.getPosition());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            marker.setInfoWindow(null);

            if (item.isCluster()) {
                marker.setIcon(iconFactory.getClusterDrawable(item.getCount()));
                marker.setOnMarkerClickListener((m, mv) -> {
                    zoomIntoCluster(item);
                    return true;
                });
            } else {
                Place place = item.getSinglePlace();
                marker.setTitle(place.getName());
                marker.setIcon(iconFactory.getSinglePinDrawable());
                marker.setOnMarkerClickListener((m, mv) -> {
                    forecastController.show(place);
                    return true;
                });
            }
            mapView.getOverlays().add(marker);
        }
        mapView.invalidate();
    }

    private void zoomIntoCluster(MapClusterer.ClusterItem cluster) {
        BoundingBox bounds = cluster.getClusterBounds();
        if (bounds != null
                && (bounds.getLatNorth() - bounds.getLatSouth() > 0.01
                || bounds.getLonEast() - bounds.getLonWest() > 0.01)
                && mapView.getWidth() > 0) {
            mapView.zoomToBoundingBox(bounds, true, 140);
        } else {
            double nextZoom = Math.min(15.0, mapView.getZoomLevelDouble() + 2.5);
            mapView.getController().animateTo(cluster.getPosition(), nextZoom, 350L);
        }
    }

    private void performLogout() {
        if (forecastController != null) {
            forecastController.dismiss();
        }
        firebaseAuth.signOut();
        redirectToLogin();
    }

    private void redirectToLogin() {
        if (isRedirectingToLogin) {
            return;
        }
        isRedirectingToLogin = true;
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * ArrayAdapter without prefix filtering so all municipalities remain selectable.
     */
    private static class NonFilteringArrayAdapter extends ArrayAdapter<String> {
        private final List<String> items;
        private final Filter noOpFilter = new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                results.values = items;
                results.count = items.size();
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                notifyDataSetChanged();
            }
        };

        NonFilteringArrayAdapter(AppCompatActivity context, int resource, List<String> items) {
            super(context, resource, items);
            this.items = items;
        }

        @NonNull
        @Override
        public Filter getFilter() {
            return noOpFilter;
        }
    }
}
