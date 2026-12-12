package io.lakio.krios.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class KriosConfigTest {

    @Test
    void scalingIsBaseTimesPermille() {
        assertEquals(200, KriosConfig.scale(200, 1000));
        assertEquals(300, KriosConfig.scale(200, 1500));
        assertEquals(0, KriosConfig.scale(200, 0));
        assertEquals(66, KriosConfig.scale(200, 333), "integer scaling rounds down");
    }

    @Test
    void scalingDoesNotOverflowOnLargeBases() {
        assertEquals(2_000_000_000, KriosConfig.scale(200_000_000, 10_000));
    }

    @Test
    void withNoServerEveryKeyAnswersItsDefault() {
        for (KriosConfig.Key key : KriosConfig.Key.values()) {
            assertEquals(KriosConfig.DEFAULT_PERMILLE, KriosConfig.permille(null, key), key.id());
        }
    }

    @Test
    void aListIsReadTrimmedLowerCasedWithoutBlanksOrRepeats() {
        assertEquals(java.util.List.of("create", "mekanism", "ae2"),
                KriosConfig.parseList(" Create, mekanism,, ae2 ,create,"));
        assertEquals(java.util.List.of(), KriosConfig.parseList(""));
        assertEquals(java.util.List.of(), KriosConfig.parseList(" , ,"));
    }

    @Test
    void theConversionRateStopsAtOneAndTheMultipliersAtTen() {
        assertEquals(1000, KriosConfig.clamp(KriosConfig.Key.ENERGY_CONVERSION, 2500), "above one, energy would multiply");
        assertEquals(500, KriosConfig.clamp(KriosConfig.Key.ENERGY_CONVERSION, 500));
        assertEquals(0, KriosConfig.clamp(KriosConfig.Key.ENERGY_CONVERSION, -5));
        assertEquals(2500, KriosConfig.clamp(KriosConfig.Key.XP_RATE, 2500));
        assertEquals(10_000, KriosConfig.clamp(KriosConfig.Key.ENERGY_COST, 25_000));
    }

    @Test
    void aFileWrittenBeforeASettingExistedDoesNotHoldEverySetting() {
        KriosConfig.IntSetting added = KriosConfig.registerInt("test_added_since", 1, 0, 2);
        java.util.Properties file = new java.util.Properties();
        for (KriosConfig.Key key : KriosConfig.Key.values()) {
            file.setProperty(key.id(), "1.0");
        }
        KriosConfig.intSettings().forEach(setting -> file.setProperty(setting.id(), "1"));
        KriosConfig.listSettings().forEach(setting -> file.setProperty(setting.id(), ""));
        org.junit.jupiter.api.Assertions.assertTrue(KriosConfig.holdsEverySetting(file));
        file.remove(KriosConfig.Key.ENERGY_CONVERSION.id());
        org.junit.jupiter.api.Assertions.assertFalse(KriosConfig.holdsEverySetting(file), "a rate added since");
        file.setProperty(KriosConfig.Key.ENERGY_CONVERSION.id(), "1.0");
        file.remove(added.id());
        org.junit.jupiter.api.Assertions.assertFalse(KriosConfig.holdsEverySetting(file), "a mod's setting added since");
    }

    @Test
    void declaredSettingsAnswerTheirDefaultWithNoServerAndTakeNoIdTwice() {
        KriosConfig.IntSetting size = KriosConfig.registerInt("test_size", 256, 16, 1024);
        KriosConfig.ListSetting mods = KriosConfig.registerList("test_mods");
        assertEquals(256, KriosConfig.get(null, size));
        assertEquals(java.util.List.of(), KriosConfig.get(null, mods));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> KriosConfig.registerList("test_size"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> KriosConfig.registerInt("energy_cost", 1, 0, 2));
    }
}
