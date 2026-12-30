package net.adminrunet.h9cluster.skins.aerodynamics;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** One atlas of independent fixtures. None contains a measurement, digit or unit. */
final class AeroArt {
    private static final String DIR = "dashboard/skins/aerodynamics/";
    private final Bitmap map, housing, atlas;
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Map<String, Part> parts = new HashMap<>();
    final AeroRail speed, rpm, fuel, heat;

    private static final class Part {
        final Rect src, dst;

        Part(JSONArray a) throws JSONException {
            int x = a.getInt(0), y = a.getInt(1), w = a.getInt(2), h = a.getInt(3);
            int left = a.getInt(4), top = a.getInt(5);
            src = new Rect(x, y, x + w, y + h);
            dst = new Rect(left, top, left + w, top + h);
        }
    }

    AeroArt(AssetManager assets, boolean includeMap) {
        try {
            map = includeMap ? load(assets, "map_black_gradient.png") : null;
            housing = load(assets, "housing.png");
            atlas = load(assets, "instruments.png");
            JSONObject layout;
            try (InputStream input = assets.open(DIR + "layout.json")) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) > 0) bytes.write(buffer, 0, count);
                layout = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            }
            JSONObject regions = layout.getJSONObject("parts");
            Iterator<String> names = regions.keys();
            while (names.hasNext()) {
                String key = names.next();
                parts.put(key, new Part(regions.getJSONArray(key)));
            }
            JSONArray rails = layout.getJSONArray("rails");
            speed = new AeroRail(rails.getJSONObject(0), "speed", null, false);
            rpm = new AeroRail(rails.getJSONObject(1), "rpm", null, true);
            fuel = new AeroRail(rails.getJSONObject(2), "fuel1", "fuel0", false);
            heat = new AeroRail(rails.getJSONObject(3), "heat1", "heat0", true);
        } catch (IOException | JSONException ex) {
            throw new IllegalStateException("Invalid Aerodynamics III materials", ex);
        }
    }

    private static Bitmap load(AssetManager assets, String name) throws IOException {
        try (InputStream source = assets.open(DIR + name)) {
            Bitmap result = BitmapFactory.decodeStream(source);
            if (result == null) throw new IOException(name);
            result.setDensity(Bitmap.DENSITY_NONE);
            return result;
        }
    }

    void base(Canvas c) {
        if (map != null) c.drawBitmap(map, 0, 0, image);
        c.drawBitmap(housing, 0, 0, image);
    }

    void part(Canvas c, String id) {
        Part tile = parts.get(id);
        if (tile == null) throw new IllegalArgumentException(id);
        c.drawBitmap(atlas, tile.src, tile.dst, image);
    }
}
