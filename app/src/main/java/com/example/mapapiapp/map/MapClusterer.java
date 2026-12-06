package com.example.mapapiapp.map;

import com.example.mapapiapp.model.Place;

import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Performs viewport filtering and lightweight grid-based marker clustering for OSMDroid.
 */
public final class MapClusterer {

    private static final int INDIVIDUAL_THRESHOLD = 80;
    private static final double FULL_DETAIL_ZOOM = 10.5;
    private static final int GRID_DIVISIONS = 7;
    private static final int MAX_VISIBLE_MARKERS = 250;

    private MapClusterer() {
    }

    /**
     * Represents either a single Place marker or a cluster of multiple Places.
     */
    public static final class ClusterItem {
        private final GeoPoint position;
        private final Place singlePlace;
        private final List<Place> clusteredPlaces;
        private final BoundingBox clusterBounds;

        private ClusterItem(
                GeoPoint position,
                Place singlePlace,
                List<Place> clusteredPlaces,
                BoundingBox clusterBounds
        ) {
            this.position = position;
            this.singlePlace = singlePlace;
            this.clusteredPlaces = clusteredPlaces;
            this.clusterBounds = clusterBounds;
        }

        public static ClusterItem single(Place place) {
            return new ClusterItem(
                    new GeoPoint(place.getLatitude(), place.getLongitude()),
                    place,
                    null,
                    null
            );
        }

        public static ClusterItem cluster(
                GeoPoint centroid,
                List<Place> places,
                BoundingBox bounds
        ) {
            return new ClusterItem(centroid, null, places, bounds);
        }

        public boolean isCluster() {
            return singlePlace == null;
        }

        public GeoPoint getPosition() {
            return position;
        }

        public Place getSinglePlace() {
            return singlePlace;
        }

        public int getCount() {
            return isCluster() ? clusteredPlaces.size() : 1;
        }

        public BoundingBox getClusterBounds() {
            return clusterBounds;
        }
    }

    /**
     * Computes markers/clusters for the given filtered places within the visible bounding box.
     */
    public static List<ClusterItem> buildItems(
            List<Place> filteredPlaces,
            BoundingBox visibleBounds,
            double zoomLevel
    ) {
        List<ClusterItem> result = new ArrayList<>();
        if (filteredPlaces == null || filteredPlaces.isEmpty()) {
            return result;
        }

        if (filteredPlaces.size() <= INDIVIDUAL_THRESHOLD) {
            for (Place place : filteredPlaces) {
                result.add(ClusterItem.single(place));
            }
            return result;
        }

        double minLat = visibleBounds.getLatSouth();
        double maxLat = visibleBounds.getLatNorth();
        double minLon = visibleBounds.getLonWest();
        double maxLon = visibleBounds.getLonEast();

        double latSpan = Math.max(0.05, maxLat - minLat);
        double lonSpan = Math.max(0.05, maxLon - minLon);

        // Pad viewport by 15% to reduce edge pop-in while panning.
        double padLat = latSpan * 0.15;
        double padLon = lonSpan * 0.15;
        double queryMinLat = minLat - padLat;
        double queryMaxLat = maxLat + padLat;
        double queryMinLon = minLon - padLon;
        double queryMaxLon = maxLon + padLon;

        List<Place> inViewport = new ArrayList<>();
        for (Place place : filteredPlaces) {
            double lat = place.getLatitude();
            double lon = place.getLongitude();
            if (lat >= queryMinLat && lat <= queryMaxLat
                    && lon >= queryMinLon && lon <= queryMaxLon) {
                inViewport.add(place);
            }
        }

        if (inViewport.isEmpty()) {
            return result;
        }

        if ((zoomLevel >= FULL_DETAIL_ZOOM && inViewport.size() <= MAX_VISIBLE_MARKERS)
                || inViewport.size() <= INDIVIDUAL_THRESHOLD) {
            for (Place place : inViewport) {
                result.add(ClusterItem.single(place));
            }
            return result;
        }

        double cellLat = Math.max(0.001, (queryMaxLat - queryMinLat) / GRID_DIVISIONS);
        double cellLon = Math.max(0.001, (queryMaxLon - queryMinLon) / GRID_DIVISIONS);

        Map<Long, List<Place>> buckets = new LinkedHashMap<>();
        for (Place place : inViewport) {
            int row = (int) Math.floor((place.getLatitude() - queryMinLat) / cellLat);
            int col = (int) Math.floor((place.getLongitude() - queryMinLon) / cellLon);
            long key = (((long) row) << 32) ^ (col & 0xffffffffL);
            List<Place> bucket = buckets.get(key);
            if (bucket == null) {
                bucket = new ArrayList<>();
                buckets.put(key, bucket);
            }
            bucket.add(place);
        }

        for (List<Place> bucket : buckets.values()) {
            if (bucket.size() == 1) {
                result.add(ClusterItem.single(bucket.get(0)));
            } else {
                double sumLat = 0.0;
                double sumLon = 0.0;
                double bNorth = -90.0;
                double bSouth = 90.0;
                double bEast = -180.0;
                double bWest = 180.0;
                for (Place p : bucket) {
                    sumLat += p.getLatitude();
                    sumLon += p.getLongitude();
                    bNorth = Math.max(bNorth, p.getLatitude());
                    bSouth = Math.min(bSouth, p.getLatitude());
                    bEast = Math.max(bEast, p.getLongitude());
                    bWest = Math.min(bWest, p.getLongitude());
                }
                GeoPoint centroid = new GeoPoint(sumLat / bucket.size(), sumLon / bucket.size());
                BoundingBox box = new BoundingBox(bNorth, bEast, bSouth, bWest);
                result.add(ClusterItem.cluster(centroid, bucket, box));
            }
        }
        return result;
    }
}
