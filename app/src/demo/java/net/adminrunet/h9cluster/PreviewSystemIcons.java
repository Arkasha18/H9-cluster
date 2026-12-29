package net.adminrunet.h9cluster;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import net.adminrunet.h9cluster.skins.SkinRegistry;

/** Demo-only factory: the production source sets provide a no-op implementation. */
final class PreviewSystemIcons {
    private PreviewSystemIcons() { }

    static View create(Context context, String skinId) {
        if (SkinRegistry.AXIAL.equals(skinId) || SkinRegistry.AXIAL_GRAPHITE.equals(skinId)
                || SkinRegistry.AERODYNAMICS.equals(skinId)) {
            TitaniumDemoSystemView overlay = new TitaniumDemoSystemView(context);
            ImageView map = new ImageView(context);
            map.setImageResource(SkinRegistry.AERODYNAMICS.equals(skinId)
                    ? R.drawable.aero_demo_map : R.drawable.axial_demo_map);
            map.setScaleType(ImageView.ScaleType.FIT_CENTER);
            overlay.addView(map, 0, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            return overlay;
        }
        if (SkinRegistry.APEX_SPORT.equals(skinId)) {
            return new ApexSportDemoSystemView(context);
        }
        if (SkinRegistry.SCULPTED_TITANIUM.equals(skinId)
                || SkinRegistry.CHRISTMAS_NIGHT.equals(skinId)) {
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
