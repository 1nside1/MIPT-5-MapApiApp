package com.example.mapapiapp;

import com.example.mapapiapp.model.ForecastEntry;
import com.example.mapapiapp.ui.ForecastUiHelper;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ForecastUiHelperTest {

    @Test
    public void parseUtcMillis_validTimestamp_parsesPositiveMillis() {
        long millis = ForecastUiHelper.parseUtcMillis("2026-12-06 13:00:00");
        assertTrue(millis > 0L);
    }

    @Test
    public void selectUpcomingEntries_skipsPastAndCapsAt48() {
        long base = ForecastUiHelper.parseUtcMillis("2026-12-06 10:00:00");
        List<ForecastEntry> all = new ArrayList<>();
        for (int h = 0; h < 60; h++) {
            String time = String.format(java.util.Locale.US, "2026-12-%02d %02d:00:00",
                    6 + (10 + h) / 24, (10 + h) % 24);
            all.add(new ForecastEntry(time, 1.0, 0.0, 3.0, 5.0, 180, 50, 1015, 80, 0.0, "cloudy"));
        }

        // Now is 13:00 UTC -> 10:00, 11:00, 12:00 skipped; starts at 13:00 (index 3)
        long nowMillis = base + 3L * 60L * 60L * 1000L;
        List<ForecastEntry> upcoming = ForecastUiHelper.selectUpcomingEntries(all, nowMillis);

        assertEquals(48, upcoming.size());
        assertEquals("2026-12-06 13:00:00", upcoming.get(0).getForecastTimeUtc());
    }
}
