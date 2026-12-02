package com.leclowndu93150.dont_touch_our_structures.protection;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class StructureNamesTest {

    private static final Function<String, String> NO_TRANSLATIONS = key -> null;

    private static ResourceLocation id(String text) {
        return ResourceLocation.parse(text);
    }

    private static String name(String id) {
        return StructureNames.resolve(id(id), Map.of(), NO_TRANSLATIONS);
    }

    @Test
    void villagesShareOneName() {
        for (String variant : new String[]{"village_plains", "village_desert", "village_savanna", "village_snowy", "village_taiga"}) {
            assertEquals("village", name("minecraft:" + variant), variant);
        }
    }

    @Test
    void ruinedPortals() {
        assertEquals("ruined portal", name("minecraft:ruined_portal"));
        assertEquals("ruined portal", name("minecraft:ruined_portal_desert"));
        assertEquals("ruined portal", name("minecraft:ruined_portal_nether"));
        assertEquals("ruined portal", name("minecraft:ruined_portal_mountain"));
    }

    @Test
    void shipwrecks() {
        assertEquals("shipwreck", name("minecraft:shipwreck"));
        assertEquals("shipwreck", name("minecraft:shipwreck_beached"));
        assertEquals("shipwreck", name("somemod:shipwrecks"));
    }

    @Test
    void oceanRuins() {
        assertEquals("ocean ruin", name("minecraft:ocean_ruin_cold"));
        assertEquals("ocean ruin", name("minecraft:ocean_ruin_warm"));
    }

    @Test
    void trailRuinsAndOutposts() {
        assertEquals("trail ruins", name("minecraft:trail_ruins"));
        assertEquals("pillager outpost", name("minecraft:pillager_outpost"));
    }

    @Test
    void mineshafts() {
        assertEquals("mineshaft", name("minecraft:mineshaft"));
        assertEquals("mineshaft", name("minecraft:mineshaft_mesa"));
    }

    @Test
    void vanillaIdsWithOtherNames() {
        assertEquals("woodland mansion", name("minecraft:mansion"));
        assertEquals("ocean monument", name("minecraft:monument"));
        assertEquals("nether fortress", name("minecraft:fortress"));
        assertEquals("stronghold", name("minecraft:stronghold"));
        assertEquals("fortress", name("somemod:fortress"), "vanilla renames only apply to the minecraft namespace");
    }

    @Test
    void namespacedIdsLoseTheNamespace() {
        String name = name("iceandfire:fire_dragon_cave");
        assertEquals("fire dragon cave", name);
        assertFalse(name.contains(":") || name.contains("_"));
    }

    @Test
    void unknownIdsDropVariantSuffixesAndNumbers() {
        assertEquals("tower", name("somemod:tower_desert"));
        assertEquals("big tower", name("somemod:big_tower"));
        assertEquals("house", name("somemod:ruins/house_2"));
        assertEquals("structure", name("somemod:_"));
    }

    @Test
    void overrideWins() {
        Map<ResourceLocation, String> overrides = Map.of(id("minecraft:village_plains"), "plains village",
                id("iceandfire:fire_dragon_cave"), "dragon lair");
        Function<String, String> translations = key -> "Translated";
        assertEquals("plains village", StructureNames.resolve(id("minecraft:village_plains"), overrides, translations));
        assertEquals("dragon lair", StructureNames.resolve(id("iceandfire:fire_dragon_cave"), overrides, translations));
        assertEquals("Translated", StructureNames.resolve(id("minecraft:village_desert"), overrides, translations),
                "other ids are not affected by the override");
    }

    @Test
    void translationIsUsedWhenPresent() {
        Function<String, String> translations = key -> key.equals("structure.somemod.sky_castle") ? "Sky Castle" : null;
        assertEquals("Sky Castle", StructureNames.resolve(id("somemod:sky_castle"), Map.of(), translations));
    }

    @Test
    void missingTranslationNeverShowsTheRawKey() {
        Function<String, String> echoKey = key -> key;
        assertEquals("village", StructureNames.resolve(id("minecraft:village_plains"), Map.of(), echoKey));
        Function<String, String> blank = key -> " ";
        assertEquals("sky castle", StructureNames.resolve(id("somemod:sky_castle"), Map.of(), blank));
    }

    @Test
    void noOverrideAndUnknownId() {
        assertEquals("weird thing",
                StructureNames.resolve(id("othermod:weird_thing"), Map.of(id("othermod:else"), "x"), NO_TRANSLATIONS));
    }

    @Test
    void displayNameValidation() {
        assertTrue(StructureNames.isValidName("village"));
        assertFalse(StructureNames.isValidName(""));
        assertFalse(StructureNames.isValidName("   "));
        assertFalse(StructureNames.isValidName(null));
        assertFalse(StructureNames.isValidName("x".repeat(65)));
        assertFalse(StructureNames.isValidName((char) 0xA7 + "cred"));
        assertFalse(StructureNames.isValidName("two\nlines"));
    }
}
