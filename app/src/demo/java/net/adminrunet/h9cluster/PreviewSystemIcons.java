package net.adminrunet.h9cluster;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import net.adminrunet.h9cluster.skins.SkinRegistry;

/** Demo-only factory: the production source sets provide a no-op implementation. */
final class PreviewSystemIcons {
    private PreviewSystemIcons() { }

    /** The vehicle supplies navigation below the transparent cluster. Keep the same
     * stacking order in Demo and let the renderer alone determine map visibility. */
    static View withMap(View renderer, String skinId) {
        if (!SkinRegistry.AERODYNAMICS.equals(skinId) && !SkinRegistry.TOURBILLON.equals(skinId)
                && !SkinRegistry.GRAN_TURISMO.equals(skinId)) {
            return renderer;
        }
        Context context = renderer.getContext();
        FrameLayout scene = new FrameLayout(context) {
            @Override protected boolean drawChild(Canvas canvas, View child, long time) {
                if (child != renderer || canvas.isHardwareAccelerated()) {
                    return super.drawChild(canvas, child, time);
                }
                // A bitmap Canvas has no hardware layer. Isolate the renderer's
                // CLEAR operation so screenshots retain the navigation below.
                int save = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
                try {
                    return super.drawChild(canvas, child, time);
                } finally {
                    canvas.restoreToCount(save);
                }
            }
        };
        ImageView map = new ImageView(context);
        map.setImageResource(R.drawable.aero_demo_map);
        map.setScaleType(ImageView.ScaleType.FIT_CENTER);
        map.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        scene.addView(map, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        scene.addView(renderer, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        return scene;
    }

    static View create(Context context, String skinId) {
        if (SkinRegistry.AXIAL.equals(skinId) || SkinRegistry.AXIAL_GRAPHITE.equals(skinId)) {
            TitaniumDemoSystemView overlay = new TitaniumDemoSystemView(context);
            ImageView map = new ImageView(context);
            map.setImageResource(R.drawable.axial_demo_map);
            map.setScaleType(ImageView.ScaleType.FIT_CENTER);
            overlay.addView(map, 0, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            return overlay;
        }
        if (SkinRegistry.APEX_SPORT.equals(skinId)) {
            return new ApexSportDemoSystemView(context);
        }
        if (SkinRegistry.SCULPTED_TITANIUM.equals(skinId)
                || SkinRegistry.CHRISTMAS_NIGHT.equals(skinId)
                || SkinRegistry.AERODYNAMICS.equals(skinId)
                || SkinRegistry.GRAN_TURISMO.equals(skinId)
                || SkinRegistry.TOURBILLON.equals(skinId)) {
            return new TitaniumDemoSystemView(context);
        }
        return SkinRegistry.ION_AURORA.equals(skinId)
                ? new DemoSystemIconsView(context) : null;
    }

    static void update(View view, ClusterState state) {
        if (view instanceof ClusterRenderer) {
            ((ClusterRenderer) view).setClusterState(state);
        }
    }
}
