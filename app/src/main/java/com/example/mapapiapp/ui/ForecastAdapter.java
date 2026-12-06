package com.example.mapapiapp.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mapapiapp.R;
import com.example.mapapiapp.model.ForecastEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter displaying hourly weather forecast entries.
 */
public class ForecastAdapter extends RecyclerView.Adapter<ForecastAdapter.ViewHolder> {

    private final List<ForecastEntry> entries = new ArrayList<>();

    public void submitList(List<ForecastEntry> newEntries) {
        entries.clear();
        if (newEntries != null) {
            entries.addAll(newEntries);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_forecast_entry, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ForecastEntry entry = entries.get(position);
        holder.tvTime.setText(ForecastUiHelper.formatLocalShort(entry.getForecastTimeUtc()));
        holder.tvCondition.setText(
                ForecastUiHelper.formatCondition(holder.itemView.getContext(), entry.getConditionCode()));
        holder.tvTemp.setText(String.format(Locale.getDefault(), "%.1f °C", entry.getAirTemperature()));
        holder.tvDetails.setText(holder.itemView.getContext().getString(
                R.string.forecast_row_details,
                entry.getWindSpeed(),
                entry.getTotalPrecipitation(),
                entry.getRelativeHumidity()
        ));
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTime;
        final TextView tvCondition;
        final TextView tvTemp;
        final TextView tvDetails;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvEntryTime);
            tvCondition = itemView.findViewById(R.id.tvEntryCondition);
            tvTemp = itemView.findViewById(R.id.tvEntryTemp);
            tvDetails = itemView.findViewById(R.id.tvEntryDetails);
        }
    }
}
