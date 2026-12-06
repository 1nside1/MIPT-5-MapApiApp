package com.example.mapapiapp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.mapapiapp.model.Place;

import org.junit.Test;

public class PlaceTest {

    @Test
    public void normalizeForSearch_stripsDiacriticsAndLowercases() {
        assertEquals("siauliai", Place.normalizeForSearch("Šiauliai"));
        assertEquals("azoulaukis", Place.normalizeForSearch("Ąžoulaukis"));
        assertEquals("kaunas", Place.normalizeForSearch("  KAUNAS  "));
        assertEquals("", Place.normalizeForSearch(null));
    }

    @Test
    public void getNormalizedName_cachesNormalizedPlaceName() {
        Place siauliai = new Place(
                "siauliai",
                "Šiauliai",
                "Šiaulių m. sav.",
                "LT",
                55.9349,
                23.3137
        );

        assertEquals("siauliai", siauliai.getNormalizedName());
        assertTrue(siauliai.getNormalizedName().contains(Place.normalizeForSearch("ŠIAUL")));
        assertFalse(siauliai.getNormalizedName().contains(Place.normalizeForSearch("vilnius")));
    }
}
