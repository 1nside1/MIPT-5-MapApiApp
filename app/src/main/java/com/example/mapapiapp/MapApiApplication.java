package com.example.mapapiapp;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;

import java.io.File;

/**
 * Application entry point configuring OSMDroid User-Agent and internal tile cache paths
 * before any MapView is inflated.
 */
public class MapApiApplication extends Application {

    private static final String OSM_PREFS_NAME = "osmdroid_prefs";
    private static final String KEY_CACHE_CLEARED_ESRI_V3 = "tile_cache_cleared_esri_v3";

    @Override
    public void onCreate() {
        super.onCreate();
        ensureOsmDroidConfigured(this);
    }

    /**
     * Loads OSMDroid configuration, sets the app-specific User-Agent, and removes any legacy
     * osmdroid tile cache directory (including cache.db) once after migrating tile sources.
     */
    public static void ensureOsmDroidConfigured(Context context) {
        Context appContext = context.getApplicationContext();
        SharedPreferences prefs = appContext.getSharedPreferences(OSM_PREFS_NAME, MODE_PRIVATE);

        IConfigurationProvider config = Configuration.getInstance();
        config.load(appContext, prefs);
        config.setUserAgentValue("MapApiApp/1.0 (" + appContext.getPackageName() + ")");

        File basePath = new File(appContext.getFilesDir(), "osmdroid");
        File cacheRoot = new File(appContext.getCacheDir(), "osmdroid");
        File tileCache = new File(cacheRoot, "tiles");

        if (!prefs.getBoolean(KEY_CACHE_CLEARED_ESRI_V3, false)) {
            deleteRecursively(config.getOsmdroidTileCache());
            deleteRecursively(config.getOsmdroidBasePath());
            deleteRecursively(cacheRoot);
            deleteRecursively(basePath);
            prefs.edit().putBoolean(KEY_CACHE_CLEARED_ESRI_V3, true).apply();
        }

        if (!basePath.exists()) {
            basePath.mkdirs();
        }
        if (!tileCache.exists()) {
            tileCache.mkdirs();
        }

        config.setOsmdroidBasePath(basePath);
        config.setOsmdroidTileCache(tileCache);
    }

    private static void deleteRecursively(File target) {
        if (target == null || !target.exists()) {
            return;
        }
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        target.delete();
    }
}
