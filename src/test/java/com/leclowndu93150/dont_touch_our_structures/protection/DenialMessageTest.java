package com.leclowndu93150.dont_touch_our_structures.protection;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DenialMessageTest {

    private static final ChunkPos CHUNK = new ChunkPos(3, -5);
    private static final List<String> MOD_NAMES =
            List.of("opac", "open parties", "ftb", "xaero", "dtos", "don't claim", "dont claim", "claims mod");

    @Test
    void defaultAutoMessageIsOneShortSentence() {
        String message = ProtectionResult.autoMessage(ProtectionResult.Type.PROTECTED_STRUCTURE, "village", "surface", CHUNK,
                true, true, false);
        assertEquals("Can't claim here: this chunk has a protected village.", message);
    }

    @Test
    void autoMessageVariants() {
        assertEquals("Can't claim here: too close to a protected village.",
                ProtectionResult.autoMessage(ProtectionResult.Type.PROTECTED_PADDING, "village", "surface", CHUNK, true, true, false));
        assertEquals("Can't claim here: this chunk has a protected surface structure.",
                ProtectionResult.autoMessage(ProtectionResult.Type.PROTECTED_STRUCTURE, "village", "surface", CHUNK, false, true, false));
        assertEquals("Can't claim here: this chunk has a protected structure.",
                ProtectionResult.autoMessage(ProtectionResult.Type.PROTECTED_STRUCTURE, "village", "surface", CHUNK, false, false, false));
        assertEquals("Can't claim here: too close to a protected structure.",
                ProtectionResult.autoMessage(ProtectionResult.Type.PROTECTED_PADDING, "village", "surface", CHUNK, false, true, false));
        assertEquals("Can't claim here: this chunk has a protected village (chunk 3, -5).",
                ProtectionResult.autoMessage(ProtectionResult.Type.PROTECTED_STRUCTURE, "village", "surface", CHUNK, true, true, true));
        assertEquals("Can't claim here: this chunk has a protected structure.",
                ProtectionResult.autoMessage(ProtectionResult.Type.PROTECTED_STRUCTURE, null, null, CHUNK, true, true, false));
    }

    @Test
    void customTemplateUsesTheFriendlyName() {
        String template = "Can't claim here: this chunk has a protected {structure_name}.";
        String villageName = StructureNames.fallback(ResourceLocation.parse("minecraft:village_plains"));
        assertEquals("Can't claim here: this chunk has a protected village.",
                ProtectionResult.fillCustom(template, villageName, "surface", CHUNK));
        assertEquals("structure unknown 3 -5",
                ProtectionResult.fillCustom("{structure_name} {structure_type} {chunk_x} {chunk_z}", null, null, CHUNK));
    }

    @Test
    void noModNamesInAnyAutoMessage() {
        for (ProtectionResult.Type type : ProtectionResult.Type.values()) {
            for (boolean flag : new boolean[]{true, false}) {
                String message = ProtectionResult.autoMessage(type, "village", "surface", CHUNK, flag, flag, flag)
                        .toLowerCase(Locale.ROOT);
                for (String mod : MOD_NAMES) {
                    assertFalse(message.contains(mod), type + " message mentions " + mod + ": " + message);
                }
                assertFalse(message.contains("\n"), "one line");
            }
        }
    }

    @Test
    void dedupeAllowsOneLinePerPlayerPerTick() {
        DenialDedupe dedupe = new DenialDedupe();
        UUID alice = new UUID(1, 1);
        UUID bob = new UUID(2, 2);

        assertTrue(dedupe.shouldSend(alice, 100), "first chunk of a drag");
        for (int chunk = 0; chunk < 50; chunk++) {
            assertFalse(dedupe.shouldSend(alice, 100), "later chunks of the same drag");
        }
        assertTrue(dedupe.shouldSend(bob, 100), "other players are independent");
        assertFalse(dedupe.shouldSend(bob, 100));

        assertTrue(dedupe.shouldSend(alice, 101), "next tick is a new claim attempt");
        assertTrue(dedupe.shouldSend(bob, 105));

        dedupe.clear();
        assertTrue(dedupe.shouldSend(bob, 105), "clear forgets everyone");
    }
}
