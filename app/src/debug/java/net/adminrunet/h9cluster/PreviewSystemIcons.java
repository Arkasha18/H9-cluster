package net.adminrunet.h9cluster;

import android.content.Context;
import android.view.View;

/** Diagnostic vehicle builds also leave system icons to the vehicle. */
final class PreviewSystemIcons {
    private PreviewSystemIcons() { }
    static View withMap(View renderer, String skinId) { return renderer; }
    static View create(Context context, String skinId) { return null; }
    static void update(View view, ClusterState state) { }
}
