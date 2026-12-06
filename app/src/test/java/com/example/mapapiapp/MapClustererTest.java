package com.example.mapapiapp;

import com.example.mapapiapp.map.MapClusterer;
import com.example.mapapiapp.model.Place;

import org.junit.Test;
import org.osmdroid.util.BoundingBox;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MapClustererTest {

    @Test
    public void smallList_returnsIndividualMarkers() {
        List<Place> places = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            places.add(new Place("p" + i, "Place " + i, "Vilnius", "LT", 54.68 + i * 0.01, 25.28));
        }

        BoundingBox bounds = new BoundingBox(56.5, 26.9, 53.8, 20.9);
        List<MapClusterer.ClusterItem> items = MapClusterer.buildItems(places, bounds, 7.5);

        assertEquals(10, items.size());
        for (MapClusterer.ClusterItem item : items) {
            assertFalse(item.isCluster());
        }
    }

    @Test
    public void largeListAtCountryZoom_clustersNearbyPlaces() {
        List<Place> places = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            double lat = 54.6 + (i % 10) * 0.002;
            double lon = 25.2 + (i / 10) * 0.002;
            places.add(new Place("p" + i, "Place " + i, "Vilnius", "LT", lat, lon));
        }

        BoundingBox bounds = new BoundingBox(56.5, 26.9, 53.8, 20.9);
        List<MapClusterer.ClusterItem> items = MapClusterer.buildItems(places, bounds, 7.5);

        assertTrue(items.size() < places.size());
        int totalCount = 0;
        boolean hasCluster = false;
        for (MapClusterer.ClusterItem item : items) {
            totalCount += item.getCount();
            if (item.isCluster()) {
                hasCluster = true;
            }
        }
        assertTrue(hasCluster);
        assertEquals(200, totalCount);
    }

    @Test
    public void outOfViewportPlaces_areFilteredOutWhenLargeList() {
        List<Place> places = new ArrayList<>();
        for (int i = 0; i < 120; i++) {
            places.add(new Place("lt" + i, "LT " + i, "Kaunas", "LT", 54.9 + (i * 0.001), 23.9));
        }
        places.add(new Place("far", "Tallinn", "Harju", "EE", 59.43, 24.75));

        BoundingBox lithuania = new BoundingBox(56.2, 26.5, 53.9, 21.0);
        List<MapClusterer.ClusterItem> items = MapClusterer.buildItems(places, lithuania, 8.0);

        int totalCount = 0;
        for (MapClusterer.ClusterItem item : items) {
            totalCount += item.getCount();
        }
        assertEquals(120, totalCount);
    }
}
