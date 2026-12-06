package com.example.mapapiapp.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mapapiapp.R;
import com.example.mapapiapp.data.MeteoRepository;
import com.example.mapapiapp.model.ForecastEntry;
import com.example.mapapiapp.model.Place;
import com.example.mapapiapp.model.PlaceForecast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;
import java.util.Locale;

/**
 * Displays a place's long-term weather forecast inside a Material BottomSheetDialog.
 */
public class ForecastBottomSheetController {

    public interface AuthExpiredListener {
        void onAuthRequired();
    }

    private final Context context;
    private final MeteoRepository repository;
    private final AuthExpiredListener authExpiredListener;
    private BottomSheetDialog currentDialog;

    public ForecastBottomSheetController(
            Context context,
            MeteoRepository repository,
            AuthExpiredListener authExpiredListener
    ) {
        this.context = context;
        this.repository = repository;
        this.authExpiredListener = authExpiredListener;
    }

    public void show(Place place) {
        dismiss();

        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View sheetView = LayoutInflater.from(context)
                .inflate(R.layout.dialog_forecast_bottom_sheet, null);
        dialog.setContentView(sheetView);

        TextView tvPlaceName = sheetView.findViewById(R.id.tvPlaceName);
        TextView tvPlaceMeta = sheetView.findViewById(R.id.tvPlaceMeta);
        MaterialButton btnRefresh = sheetView.findViewById(R.id.btnRefreshForecast);
        LinearProgressIndicator progress = sheetView.findViewById(R.id.progressForecast);
        View layoutError = sheetView.findViewById(R.id.layoutForecastError);
        TextView tvError = sheetView.findViewById(R.id.tvForecastError);
        MaterialButton btnRetry = sheetView.findViewById(R.id.btnRetryForecast);
        View layoutContent = sheetView.findViewById(R.id.layoutForecastContent);
        TextView tvWarning = sheetView.findViewById(R.id.tvForecastWarning);
        TextView tvCurrentTemp = sheetView.findViewById(R.id.tvCurrentTemp);
        TextView tvCurrentCondition = sheetView.findViewById(R.id.tvCurrentCondition);
        TextView tvCurrentFeelsLike = sheetView.findViewById(R.id.tvCurrentFeelsLike);
        TextView tvCurrentMetrics = sheetView.findViewById(R.id.tvCurrentMetrics);
        TextView tvSource = sheetView.findViewById(R.id.tvForecastSource);
        RecyclerView rvEntries = sheetView.findViewById(R.id.rvForecastEntries);

        ForecastAdapter adapter = new ForecastAdapter();
        rvEntries.setLayoutManager(new LinearLayoutManager(context));
        rvEntries.setAdapter(adapter);

        tvPlaceName.setText(place.getName());
        String division = place.getAdministrativeDivision().isEmpty()
                ? place.getCountryCode()
                : place.getAdministrativeDivision();
        tvPlaceMeta.setText(String.format(
                Locale.getDefault(),
                "%s • %.4f, %.4f",
                division,
                place.getLatitude(),
                place.getLongitude()
        ));

        Runnable[] fetchAction = new Runnable[1];
        boolean[] forceNext = new boolean[]{false};

        fetchAction[0] = () -> {
            progress.setVisibility(View.VISIBLE);
            layoutError.setVisibility(View.GONE);
            btnRefresh.setEnabled(false);

            boolean forceRefresh = forceNext[0];
            forceNext[0] = false;

            repository.loadForecast(place.getCode(), forceRefresh, new MeteoRepository.ForecastCallback() {
                @Override
                public void onSuccess(PlaceForecast forecast, String warningMessage) {
                    if (!dialog.isShowing()) {
                        return;
                    }
                    progress.setVisibility(View.GONE);
                    btnRefresh.setEnabled(true);

                    List<ForecastEntry> upcoming = ForecastUiHelper.selectUpcomingEntries(
                            forecast.getEntries(),
                            System.currentTimeMillis()
                    );
                    if (upcoming.isEmpty()) {
                        layoutContent.setVisibility(View.GONE);
                        layoutError.setVisibility(View.VISIBLE);
                        tvError.setText(R.string.error_forecast_empty);
                        return;
                    }

                    layoutError.setVisibility(View.GONE);
                    layoutContent.setVisibility(View.VISIBLE);

                    if (warningMessage != null && !warningMessage.isEmpty()) {
                        tvWarning.setVisibility(View.VISIBLE);
                        tvWarning.setText(context.getString(R.string.warning_offline_cache, warningMessage));
                    } else {
                        tvWarning.setVisibility(View.GONE);
                    }

                    ForecastEntry current = upcoming.get(0);
                    tvCurrentTemp.setText(String.format(
                            Locale.getDefault(), "%.1f°C", current.getAirTemperature()));
                    tvCurrentCondition.setText(
                            ForecastUiHelper.formatCondition(context, current.getConditionCode()));
                    tvCurrentFeelsLike.setText(context.getString(
                            R.string.forecast_feels_like,
                            current.getFeelsLikeTemperature(),
                            ForecastUiHelper.formatLocalShort(current.getForecastTimeUtc())
                    ));
                    tvCurrentMetrics.setText(context.getString(
                            R.string.forecast_current_metrics,
                            current.getWindSpeed(),
                            current.getWindGust(),
                            current.getRelativeHumidity(),
                            current.getTotalPrecipitation(),
                            current.getSeaLevelPressure()
                    ));

                    String formattedTime = ForecastUiHelper.formatEpochLocal(forecast.getFetchedAtMillis());
                    tvSource.setText(context.getString(
                            forecast.isFromCache()
                                    ? R.string.forecast_source_cache
                                    : R.string.forecast_source_live,
                            formattedTime
                    ));

                    adapter.submitList(upcoming);
                }

                @Override
                public void onError(String errorMessage) {
                    if (!dialog.isShowing()) {
                        return;
                    }
                    progress.setVisibility(View.GONE);
                    btnRefresh.setEnabled(true);
                    layoutContent.setVisibility(View.GONE);
                    layoutError.setVisibility(View.VISIBLE);
                    tvError.setText(context.getString(R.string.error_forecast_load, errorMessage));
                }

                @Override
                public void onAuthRequired() {
                    dialog.dismiss();
                    authExpiredListener.onAuthRequired();
                }
            });
        };

        btnRefresh.setOnClickListener(v -> {
            forceNext[0] = true;
            fetchAction[0].run();
        });
        btnRetry.setOnClickListener(v -> {
            forceNext[0] = true;
            fetchAction[0].run();
        });

        currentDialog = dialog;
        dialog.show();
        fetchAction[0].run();
    }

    public void dismiss() {
        if (currentDialog != null && currentDialog.isShowing()) {
            currentDialog.dismiss();
        }
        currentDialog = null;
    }
}
