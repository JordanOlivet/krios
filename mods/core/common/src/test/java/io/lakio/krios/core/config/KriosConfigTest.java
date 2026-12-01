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
