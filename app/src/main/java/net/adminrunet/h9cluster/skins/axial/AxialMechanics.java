package net.adminrunet.h9cluster.skins.axial;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;

import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.axial.AxialDrive.Axis;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;

/**
 * Fixed viewpoint. Each gearbox samples its own depth-tested mesh pose,
 * then the cylinder normals and bearing reflections follow the unquantised
 * shaft angle. The stationary glass markings are drawn over this layer.
 */
final class AxialMechanics {
    private static final float RAD = (float) (2 * Math.PI / AxialDrive.CYCLE);
    private final Bitmap sheet;
    private final Part[] parts;
    private final EnumSet<Readout> visible;
    private final boolean wheelBank;
    private final int frames, columns, width, height;
    private final Rect src = new Rect();
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint metal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader ice = new RadialGradient(0, 0, 1,
            new int[]{0xfff0ffff, 0x997bb6d7, 0x323d617c, 0x00213852},
            new float[]{0, .22f, .52f, 1}, Shader.TileMode.CLAMP);
    private final Shader amber = new RadialGradient(0, 0, 1,
            new int[]{0xfffff5c5, 0xdcff9a42, 0x65fa470d, 0x00ed4400},
            new float[]{0, .19f, .46f, 1}, Shader.TileMode.CLAMP);
    private final Shader bronze = new LinearGradient(0, -6.5f, 0, 6.5f,
            new int[]{0xff361916, 0xffffb052, 0xffffe8be, 0xffc85920, 0xff602112,
                    0xffed8831, 0xff3f2019}, null, Shader.TileMode.CLAMP);

    private static final class Part {
        final Axis axis;
        final Rect dst;
        final int left, top, direction;

        Part(JSONArray row) throws JSONException {
            axis = Axis.valueOf(row.getString(0));
            int x = row.getInt(1), y = row.getInt(2);
            dst = new Rect(x, y, x + row.getInt(3), y + row.getInt(4));
            left = row.getInt(5);
            top = row.getInt(6);
            direction = row.getInt(7);
        }
    }

    AxialMechanics(AssetManager assets, EnumSet<Readout> visible) {
        this.visible = visible;
        wheelBank = visible.contains(Readout.PRESSURE) || visible.contains(Readout.WHEELS);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                assets.open(AxialClusterView.ART + "mechanics.json"), StandardCharsets.UTF_8))) {
            JSONObject layout = new JSONObject(reader.readLine());
            frames = layout.getInt("frames");
            columns = layout.getInt("cols");
            width = layout.getInt("cellWidth");
            height = layout.getInt("cellHeight");
            JSONArray list = layout.getJSONArray("parts");
            ArrayList<Part> enabled = new ArrayList<>();
            for (int i = 0; i < list.length(); i++) {
                Part part = new Part(list.getJSONArray(i));
                if (shows(part.axis, part.dst.left)) enabled.add(part);
            }
            parts = enabled.toArray(new Part[0]);
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("Invalid Axial mechanical layout", e);
        }
        sheet = AxialClusterView.load(assets, "mechanics.png",
                columns * width, height * (frames / columns));
    }

    // Both clock pinions share a shaft, but the left one belongs to the date/Wi-Fi sleeve.
    private boolean shows(Axis axis, int x) {
        switch (axis) {
            case FUEL:
            case RANGE: return visible.contains(Readout.FUEL);
            case COOLANT: return visible.contains(Readout.COOLANT);
            case OIL: return visible.contains(Readout.ATF);
            case AMBIENT: return visible.contains(Readout.OUTSIDE);
            case CLOCK: return x < 960
                    ? visible.contains(Readout.DATE) || visible.contains(Readout.WIFI)
                    : visible.contains(Readout.CLOCK);
            case GEAR: return true;
            case INSTANT: return visible.contains(Readout.INSTANT);
            case AVERAGE: return visible.contains(Readout.AVERAGE);
            case ODO:
            case DAY:
            case TRIP: return visible.contains(Readout.ODOMETER);
            case VOLTAGE: return visible.contains(Readout.VOLTAGE);
            case STEERING: return visible.contains(Readout.STEERING);
            case TORQUE: return visible.contains(Readout.TORQUE);
            default: return wheelBank;
        }
    }

    void draw(Canvas c, AxialDrive drive) {
        for (Part p : parts) {
            int pitch = Math.round(drive.phase(p.axis) * frames) % frames;
            int n = p.direction < 0 && pitch != 0 ? frames - pitch : pitch;
            int x = p.left + n % columns * width, y = p.top + n / columns * height;
            src.set(x, y, x + p.dst.width(), y + p.dst.height());
            c.drawBitmap(sheet, src, p.dst, image);
        }

        // left, right, y, barrel radius, bearing centre x, axial slope
        drum(c, drive, Axis.FUEL, 18, 158, 46, 46, 166, .355f);
        drum(c, drive, Axis.RANGE, 177, 337, 46, 46, 349, .355f);
        drum(c, drive, Axis.COOLANT, 1589, 1678, 46, 45, 1579, -.328f);
        drum(c, drive, Axis.OIL, 1690, 1792, 46, 45, 1684, -.328f);
        drum(c, drive, Axis.AMBIENT, 1802, 1910, 46, 45, 1798, -.328f);
        drum(c, drive, Axis.CLOCK, 670, 892, 39, 39, 659, .019f);
        drum(c, drive, Axis.GEAR, 907, 1060, 39, 39, 899, .019f);
        drum(c, drive, Axis.CLOCK, 1072, 1216, 39, 39, 1226, .019f);
        drum(c, drive, Axis.INSTANT, 75, 204, 526, 35, 68, .12f);
        drum(c, drive, Axis.AVERAGE, 73, 208, 602, 38, 218, .297f);
        drum(c, drive, Axis.ODO, 16, 160, 682, 37, 1, .286f);
        drum(c, drive, Axis.DAY, 178, 335, 682, 37, 167, .286f);
        drum(c, drive, Axis.TRIP, 352, 509, 682, 37, 522, .286f);
        drum(c, drive, Axis.VOLTAGE, 1383, 1533, 682, 37, 1377, -.073f);
        drum(c, drive, Axis.STEERING, 1553, 1689, 682, 37, 1544, -.073f);
        drum(c, drive, Axis.TORQUE, 1705, 1905, 682, 37, 1697, -.073f);

        if (!wheelBank) return;
        drum(c, drive, Axis.THRUST, 1398, 1441, 565, 77, 1390, -.125f);
        for (int i = 0; i < 4; i++) {
            int x = 1497 + i * 91;
            drum(c, drive, AxialDrive.WHEELS[i], x - 39, x + 39, 565, 77, x + 45, -.125f);
            float bar = drive.shoe(i);
            if (visible.contains(Readout.PRESSURE) && Float.isFinite(bar)) shoe(c, x, bar);
        }
    }

    private void drum(Canvas c, AxialDrive d, Axis axis, int l, int r, int y, int radius,
            int bearing, float slope) {
        if (!shows(axis, l)) return;
        // A pair of opposite polished facets. Only the one in front of the
        // barrel is visible. Its height contracts towards the silhouette.
        float theta = d.phase(axis) * RAD + axis.ordinal() * 1.42f;
        float z = (float) Math.cos(theta), v = (float) Math.sin(theta);
        float normal = Math.abs(z);
        if (z < 0) v = -v;
        float dx = radius * (1f - normal) * slope;
        float h = radius * (.055f + normal * .21f);
        light(c, z < 0 ? amber : ice, (r + l) * .5f + dx, y + radius * .787f * v,
                (r - l) * .49f, h, (int) (normal * 36));
        // The narrow race projects onto an ellipse offset from the drum
        // centre. Its highlight must move around the lip, not through the text.
        float x = bearing + dx;
        float py = y + radius * .94f * v;
        light(c, amber, x, py, radius > 60 ? 10 : 7, h, (int) (normal * 192));
        light(c, ice, x + 1, py - 1, 2.2f, h * .33f, (int) (normal * 231));
    }

    private void light(Canvas c, Shader shader, float x, float y, float w, float h, int alpha) {
        if (alpha <= 0) return;
        int saved = c.save();
        c.translate(x, y);
        c.scale(w, h);
        metal.setShader(shader);
        metal.setAlpha(alpha);
        c.drawRect(-1, -1, 1, 1, metal);
        c.restoreToCount(saved);
    }

    private void shoe(Canvas c, int center, float bar) {
        // Mechanical travel is limited by the slot. The numeric TPMS
        // readout above the slot always uses the unmodified measurement.
        float x = center + Math.max(-29, Math.min(29, (bar - 2.4f) * 25));
        int saved = c.save();
        c.translate(x, 577);
        light(c, amber, 0, 0, 18, 11, 126);
        metal.setShader(null);
        metal.setColor(0x9b040a0d);
        c.drawRoundRect(-6, -6, 7, 7, 2, 2, metal);
        metal.setShader(bronze);
        metal.setAlpha(255);
        c.drawRoundRect(-5, -6, 5, 6, 1.7f, 1.7f, metal);
        metal.setShader(null);
        metal.setColor(0xff3a1c12);
        c.drawRect(-1.6f, -5, 1.6f, 5, metal);
        metal.setColor(0xffffd990);
        c.drawRect(-.72f, -4.7f, .72f, 4.7f, metal);
        c.restoreToCount(saved);
    }
}
