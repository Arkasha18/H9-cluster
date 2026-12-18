package net.adminrunet.h9cluster.skins;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.ClusterRenderer;
import net.adminrunet.h9cluster.skins.apexsport.ApexSportClusterView;
import net.adminrunet.h9cluster.skins.axial.AxialClusterView;
import net.adminrunet.h9cluster.skins.christmasnight.ChristmasNightClusterView;
import net.adminrunet.h9cluster.skins.porcelainfluid.PorcelainFluidClusterView;
import net.adminrunet.h9cluster.skins.classic.ClassicClusterView;
import net.adminrunet.h9cluster.skins.horizon.HorizonClusterView;
import net.adminrunet.h9cluster.skins.horizon.HorizonSettingsProvider;
import net.adminrunet.h9cluster.skins.ionaurora.IonAuroraClusterView;
import net.adminrunet.h9cluster.skins.simple.SimpleClusterView;
import net.adminrunet.h9cluster.skins.simple.SimpleSettingsProvider;
import net.adminrunet.h9cluster.skins.sport.SportClusterView;
import net.adminrunet.h9cluster.skins.sculptedtitanium.SculptedTitaniumClusterView;

import android.content.Context;
import android.view.View;

/**
 * The single inclusion point for selectable skins.
 *
 * <p>Each renderer and all of its design assets live in its own {@code skins/<id>}
 * folder. Adding or removing a skin requires changing this registry only; telemetry
 * collection and the other renderers remain independent.</p>
 */
public final class SkinRegistry {
    public static final String CLASSIC = "classic";
    public static final String HORIZON = "horizon";
    public static final String ION_AURORA = "ionaurora";
    public static final String SIMPLE = "simple";
    public static final String SPORT = "sport";
    public static final String STOCK = "stock";
    public static final String SCULPTED_TITANIUM = "sculptedtitanium";
    public static final String APEX_SPORT = "apexsport";
    public static final String PORCELAIN_FLUID = "porcelainfluid";
    public static final String CHRISTMAS_NIGHT = "christmasnight";
    public static final String AXIAL = "axial";

    private interface RendererFactory {
        View create(
                Context context,
                SkinSettings settings,
                SpeedDisplayMode speedDisplayMode);
    }

    public static final class Definition {
        public final String id;
        public final int titleRes;
        public final int descriptionRes;
        private final RendererFactory factory;
        private final SkinSettingsProvider settingsProvider;

        private Definition(
                String id,
                int titleRes,
                int descriptionRes,
                RendererFactory factory,
                SkinSettingsProvider settingsProvider) {
            this.id = id;
            this.titleRes = titleRes;
            this.descriptionRes = descriptionRes;
            this.factory = factory;
            this.settingsProvider = settingsProvider;
        }

        public boolean hasSettings() {
            return settingsProvider != null;
        }

        /** The stock option draws nothing, so no cluster window is opened. */
        public boolean hasRenderer() {
            return factory != null;
        }

        public SkinSettings getDefaultSettings() {
            if (settingsProvider == null) {
                return SkinSettings.empty();
            }
            return safeSettings(settingsProvider.getDefaultSettings());
        }

        public SkinSettings normalizeSettings(SkinSettings settings) {
            if (settingsProvider == null) {
                return SkinSettings.empty();
            }
            SkinSettings candidate = settings == null
                    ? getDefaultSettings()
                    : settings;
            SkinSettings normalized = settingsProvider.normalize(candidate);
            return normalized == null ? getDefaultSettings() : normalized;
        }

        public View createSettingsEditor(
                Context context,
                SkinSettings settings,
                SkinSettingsProvider.Listener listener) {
            if (settingsProvider == null) {
                throw new IllegalStateException(
                        "Skin has no settings provider: " + id);
            }
            View editor = settingsProvider.createEditor(
                    context,
                    normalizeSettings(settings),
                    listener);
            if (editor == null) {
                throw new IllegalStateException(
                        "Skin settings provider returned no editor: " + id);
            }
            return editor;
        }

        private View createRenderer(
                Context context,
                SkinSettings settings,
                SpeedDisplayMode speedDisplayMode) {
            if (factory == null) {
                throw new IllegalStateException(
                        "Skin draws nothing and has no renderer: " + id);
            }
            return factory.create(
                    context,
                    normalizeSettings(settings),
                    speedDisplayMode == null
                            ? SpeedDisplayMode.REAL
                            : speedDisplayMode);
        }
    }

    private static final Definition[] DEFINITIONS = {
        new Definition(
                ION_AURORA,
                R.string.skin_ion_aurora_title,
                R.string.skin_ion_aurora_description,
                new RendererFactory() {
                    @Override
                    public View create(
                            Context context,
                            SkinSettings settings,
                            SpeedDisplayMode speedDisplayMode) {
                        return new IonAuroraClusterView(
                                context,
                                speedDisplayMode);
                    }
                },
                null),
        new Definition(
                CLASSIC,
                R.string.skin_classic_title,
                R.string.skin_classic_description,
                new RendererFactory() {
                    @Override
                    public View create(
                            Context context,
                            SkinSettings settings,
                            SpeedDisplayMode speedDisplayMode) {
                        return new ClassicClusterView(context, speedDisplayMode);
                    }
                },
                null),
        new Definition(
                SPORT,
                R.string.skin_sport_title,
                R.string.skin_sport_description,
                new RendererFactory() {
                    @Override
                    public View create(
                            Context context,
                            SkinSettings settings,
                            SpeedDisplayMode speedDisplayMode) {
                        return new SportClusterView(context, speedDisplayMode);
                    }
                },
                null),
        new Definition(
                SIMPLE,
                R.string.skin_simple_title,
                R.string.skin_simple_description,
                new RendererFactory() {
                    @Override
                    public View create(
                            Context context,
                            SkinSettings settings,
                            SpeedDisplayMode speedDisplayMode) {
                        return new SimpleClusterView(
                                context,
                                SimpleSettingsProvider.scaleColor(
                                        settings),
                                speedDisplayMode);
                    }
                },
                new SimpleSettingsProvider()),
        new Definition(
                HORIZON,
                R.string.skin_horizon_title,
                R.string.skin_horizon_description,
                new RendererFactory() {
                    @Override
                    public View create(
                            Context context,
                            SkinSettings settings,
                            SpeedDisplayMode speedDisplayMode) {
                        return new HorizonClusterView(
                                context,
                                settings,
                                speedDisplayMode);
                    }
                },
                new HorizonSettingsProvider()),
        new Definition(
                SCULPTED_TITANIUM,
                R.string.skin_sculpted_titanium_title,
                R.string.skin_sculpted_titanium_description,
                new RendererFactory() {
                    @Override
                    public View create(Context context, SkinSettings settings,
                            SpeedDisplayMode speedDisplayMode) {
                        return new SculptedTitaniumClusterView(context, speedDisplayMode);
                    }
                },
                null),
        new Definition(
                APEX_SPORT,
                R.string.skin_apex_sport_title,
                R.string.skin_apex_sport_description,
                new RendererFactory() {
                    @Override
                    public View create(Context context, SkinSettings settings,
                            SpeedDisplayMode speedDisplayMode) {
                        return new ApexSportClusterView(context, speedDisplayMode);
                    }
                },
                null),
        new Definition(
                PORCELAIN_FLUID,
                R.string.skin_porcelain_fluid_title,
                R.string.skin_porcelain_fluid_description,
                new RendererFactory() {
                    @Override
                    public View create(Context context, SkinSettings settings,
                            SpeedDisplayMode speedDisplayMode) {
                        return new PorcelainFluidClusterView(context, speedDisplayMode);
                    }
                },
                null),
        new Definition(
                CHRISTMAS_NIGHT,
                R.string.skin_christmas_night_title,
                R.string.skin_christmas_night_description,
                (context, settings, mode) -> new ChristmasNightClusterView(context, mode),
                null),
        new Definition(
                AXIAL,
                R.string.skin_axial_title,
                R.string.skin_axial_description,
                (context, settings, mode) -> new AxialClusterView(context, mode),
                null),
        new Definition(
                STOCK,
                R.string.skin_stock_title,
                R.string.skin_stock_description,
                null,
                null)
    };

    private SkinRegistry() {
    }

    public static Definition[] getDefinitions() {
        return DEFINITIONS.clone();
    }

    public static String getDefaultId() {
        return CLASSIC;
    }

    public static boolean isSupported(String id) {
        for (Definition definition : DEFINITIONS) {
            if (definition.id.equals(id)) {
                return true;
            }
        }
        return false;
    }

    public static String normalize(String id) {
        return isSupported(id) ? id : getDefaultId();
    }

    public static Definition getDefinition(String id) {
        String normalizedId = normalize(id);
        for (Definition definition : DEFINITIONS) {
            if (definition.id.equals(normalizedId)) {
                return definition;
            }
        }
        throw new IllegalStateException("Default skin is not registered");
    }

    public static SkinSettings normalizeSettings(
            String id,
            SkinSettings settings) {
        return getDefinition(id).normalizeSettings(settings);
    }

    public static boolean hasRenderer(String id) {
        return getDefinition(id).hasRenderer();
    }

    public static View createRenderer(Context context, String id) {
        return createRenderer(context, id, SkinSettings.empty());
    }

    public static View createRenderer(
            Context context,
            String id,
            SkinSettings settings) {
        return createRenderer(
                context,
                id,
                settings,
                SpeedDisplayMode.REAL);
    }

    public static View createRenderer(
            Context context,
            String id,
            SkinSettings settings,
            SpeedDisplayMode speedDisplayMode) {
        Definition definition = getDefinition(id);
        View view = definition.createRenderer(
                context,
                settings,
                speedDisplayMode);
        if (!(view instanceof ClusterRenderer)) {
            throw new IllegalStateException(
                    "Skin renderer must implement ClusterRenderer: " + definition.id);
        }
        return view;
    }

    private static SkinSettings safeSettings(SkinSettings settings) {
        return settings == null ? SkinSettings.empty() : settings;
    }
}
