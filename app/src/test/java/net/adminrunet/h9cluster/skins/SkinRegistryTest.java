package net.adminrunet.h9cluster.skins;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SkinRegistryTest {
    @Test
    public void builtInSkinsRemainRegisteredInStableOrder() {
        SkinRegistry.Definition[] definitions =
                SkinRegistry.getDefinitions();

        assertEquals(15, definitions.length);
        assertEquals(SkinRegistry.ION_AURORA, definitions[0].id);
        assertEquals(SkinRegistry.CLASSIC, definitions[1].id);
        assertEquals(SkinRegistry.SPORT, definitions[2].id);
        assertEquals(SkinRegistry.SIMPLE, definitions[3].id);
        assertEquals(SkinRegistry.HORIZON, definitions[4].id);
        assertEquals(SkinRegistry.SCULPTED_TITANIUM, definitions[5].id);
        assertEquals(SkinRegistry.APEX_SPORT, definitions[6].id);
        assertEquals(SkinRegistry.PORCELAIN_FLUID, definitions[7].id);
        assertEquals(SkinRegistry.CHRISTMAS_NIGHT, definitions[8].id);
        assertEquals(SkinRegistry.AXIAL, definitions[9].id);
        assertEquals(SkinRegistry.AXIAL_GRAPHITE, definitions[10].id);
        assertEquals(SkinRegistry.AERODYNAMICS, definitions[11].id);
        assertEquals(SkinRegistry.TOURBILLON, definitions[12].id);
        assertEquals(SkinRegistry.GRAN_TURISMO, definitions[13].id);
        assertEquals(SkinRegistry.STOCK, definitions[14].id);
    }

    @Test
    public void onlyTheStockOptionSkipsTheClusterWindow() {
        for (SkinRegistry.Definition definition
                : SkinRegistry.getDefinitions()) {
            assertEquals(
                    definition.id + " renderer availability",
                    !SkinRegistry.STOCK.equals(definition.id),
                    definition.hasRenderer());
        }
        assertFalse(SkinRegistry.hasRenderer(SkinRegistry.STOCK));
        assertTrue(SkinRegistry.hasRenderer(SkinRegistry.ION_AURORA));
        assertTrue(SkinRegistry.hasRenderer(SkinRegistry.CLASSIC));
    }

    @Test
    public void stockOptionHasNoSettingsOfItsOwn() {
        SkinRegistry.Definition definition =
                SkinRegistry.getDefinition(SkinRegistry.STOCK);

        assertFalse(definition.hasSettings());
        assertTrue(definition.getDefaultSettings().isEmpty());
    }

    @Test
    public void builtInSkinsDoNotExposeUnrelatedSettings() {
        SkinSettings foreign = SkinSettings.builder()
                .putBoolean("foreign.option", true)
                .build();
        for (SkinRegistry.Definition definition
                : SkinRegistry.getDefinitions()) {
            SkinSettings normalized = definition.normalizeSettings(foreign);
            assertFalse(
                    "no skin may carry another's key: " + definition.id,
                    normalized.contains("foreign.option"));
            if (definition.hasSettings()) {
                // A configurable skin answers with its own complete
                // configuration rather than with nothing.
                assertFalse(
                        definition.id + " must offer its defaults",
                        definition.getDefaultSettings().isEmpty());
                assertFalse(
                        definition.id + " must fill in what it needs",
                        normalized.isEmpty());
            } else {
                assertTrue(definition.getDefaultSettings().isEmpty());
                assertTrue(normalized.isEmpty());
            }
        }
    }

    @Test
    public void horizonExposesItsOwnSettings() {
        SkinRegistry.Definition definition =
                SkinRegistry.getDefinition(SkinRegistry.HORIZON);

        assertTrue(definition.hasSettings());
        assertFalse(definition.getDefaultSettings().getBoolean(
                "swap_primary_gauges",
                true));
    }

    @Test
    public void unknownSkinStillNormalizesToClassic() {
        assertEquals(
                SkinRegistry.CLASSIC,
                SkinRegistry.getDefinition("unknown").id);
    }

    @Test
    public void apexSportIsIndependentlySelectableWithoutChangingTheDefault() {
        SkinRegistry.Definition definition =
                SkinRegistry.getDefinition(SkinRegistry.APEX_SPORT);

        assertEquals("apexsport", definition.id);
        assertEquals(SkinRegistry.APEX_SPORT,
                SkinRegistry.normalize(SkinRegistry.APEX_SPORT));
        assertTrue(definition.hasRenderer());
        assertTrue(definition.hasSettings());
        assertTrue(definition.getDefaultSettings().getBoolean(Readout.CLOCK.key, false));
        assertEquals(SkinRegistry.CLASSIC, SkinRegistry.getDefaultId());
    }
}
