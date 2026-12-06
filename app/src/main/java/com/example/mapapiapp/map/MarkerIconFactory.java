package com.example.mapapiapp.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

import com.google.android.material.color.MaterialColors;

/**
 * Creates and caches crisp marker and cluster drawables for OSMDroid.
 */
public class MarkerIconFactory {

    private final Context context;
    private final float density;
    private final int pinColor;
    private final int clusterColor;
    private final Drawable singlePinDrawable;
    private final LruCache<String, Drawable> clusterDrawableCache;

    public MarkerIconFactory(Context context) {
        this.context = context;
        this.density = context.getResources().getDisplayMetrics().density;
        this.pinColor = MaterialColors.getColor(
                context, androidx.appcompat.R.attr.colorPrimary, Color.parseColor("#1976D2"));
        this.clusterColor = MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorTertiary, Color.parseColor("#0D47A1"));
        this.singlePinDrawable = createSinglePinDrawable();
        this.clusterDrawableCache = new LruCache<>(64);
    }

    public Drawable getSinglePinDrawable() {
        return singlePinDrawable;
    }

    public Drawable getClusterDrawable(int count) {
        String label = count > 999 ? "999+" : String.valueOf(count);
        Drawable cached = clusterDrawableCache.get(label);
        if (cached != null) {
            return cached;
        }
        Drawable created = createClusterDrawable(label, count);
        clusterDrawableCache.put(label, created);
        return created;
    }

    private Drawable createSinglePinDrawable() {
        int sizePx = Math.round(24 * density);
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float cx = sizePx / 2f;
        float cy = sizePx / 2f;
        float radius = sizePx / 2f - 2 * density;

        Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadowPaint.setColor(0x33000000);
        canvas.drawCircle(cx, cy + density, radius, shadowPaint);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(pinColor);
        canvas.drawCircle(cx, cy, radius, fillPaint);

        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2.5f * density);
        strokePaint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, radius - density, strokePaint);

        return new BitmapDrawable(context.getResources(), bitmap);
    }

    private Drawable createClusterDrawable(String label, int count) {
        int dpSize = count >= 100 ? 44 : 38;
        int sizePx = Math.round(dpSize * density);
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float cx = sizePx / 2f;
        float cy = sizePx / 2f;
        float radius = sizePx / 2f - 2 * density;

        Paint outerHalo = new Paint(Paint.ANTI_ALIAS_FLAG);
        outerHalo.setColor(0x44000000);
        canvas.drawCircle(cx, cy + density, radius, outerHalo);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(clusterColor);
        canvas.drawCircle(cx, cy, radius, fillPaint);

        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2.5f * density);
        strokePaint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, radius - density, strokePaint);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextSize((count >= 100 ? 12f : 13f) * density);

        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = cy - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(label, cx, textY, textPaint);

        return new BitmapDrawable(context.getResources(), bitmap);
    }
}
