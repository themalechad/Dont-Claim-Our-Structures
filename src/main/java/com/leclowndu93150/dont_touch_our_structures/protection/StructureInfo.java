package com.leclowndu93150.dont_touch_our_structures.protection;

import com.leclowndu93150.dont_touch_our_structures.config.ModConfig;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;

public record StructureInfo(
        ResourceLocation structureId,
        TerrainAdjustment terrainAdaptation,
        String generationStep,
        ChunkPos chunkPos
) {
    public boolean isSurface() {
        return terrainAdaptation != TerrainAdjustment.NONE;
    }

    public String getTypeString() {
        return isSurface() ? "surface" : "underground";
    }

    /**
     * Short name for players ("village" for {@code minecraft:village_plains}): config override, then a translation loaded on
     * the server, then a cleaned name from the id. See {@link StructureNames}.
     */
    public String getDisplayName() {
        return StructureNames.resolve(structureId, ModConfig.structureDisplayNames, StructureInfo::translate);
    }

    /** Server-side translation (NeoForge loads every mod's en_us on the server); null when the key is missing. */
    private static String translate(String key) {
        Language language = Language.getInstance();
        return language.has(key) ? language.getOrDefault(key) : null;
    }

    public String getFullId() {
        return structureId.toString();
    }
}
