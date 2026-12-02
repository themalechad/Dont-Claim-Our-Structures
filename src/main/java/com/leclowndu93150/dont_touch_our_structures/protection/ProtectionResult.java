package com.leclowndu93150.dont_touch_our_structures.protection;

import com.leclowndu93150.dont_touch_our_structures.config.ModConfig;
import net.minecraft.world.level.ChunkPos;

import javax.annotation.Nullable;

public record ProtectionResult(
        Type type,
        @Nullable StructureInfo structureInfo,
        @Nullable ChunkPos paddingSourceChunk
) {
    public enum Type {
        ALLOWED(true, "Chunk is not protected"),
        PROTECTED_STRUCTURE(false, "Contains protected structure"),
        PROTECTED_PADDING(false, "Within protected structure padding"),
        DIMENSION_BLOCKED(false, "Dimension is not protected"),
        BIOME_BLOCKED(false, "Biome is not protected"),
        BYPASSED(true, "Player has bypass permission"),
        SINGLEPLAYER_ALLOWED(true, "Singleplayer mode - protection disabled");

        private final boolean allowed;
        private final String defaultMessage;

        Type(boolean allowed, String defaultMessage) {
            this.allowed = allowed;
            this.defaultMessage = defaultMessage;
        }

        public boolean isAllowed() {
            return allowed;
        }

        public String getDefaultMessage() {
            return defaultMessage;
        }
    }

    public static ProtectionResult allowed() {
        return new ProtectionResult(Type.ALLOWED, null, null);
    }

    public static ProtectionResult bypassed() {
        return new ProtectionResult(Type.BYPASSED, null, null);
    }

    public static ProtectionResult singleplayerAllowed() {
        return new ProtectionResult(Type.SINGLEPLAYER_ALLOWED, null, null);
    }

    public static ProtectionResult protectedStructure(StructureInfo info) {
        return new ProtectionResult(Type.PROTECTED_STRUCTURE, info, null);
    }

    public static ProtectionResult protectedPadding(StructureInfo info, ChunkPos paddingSourceChunk) {
        return new ProtectionResult(Type.PROTECTED_PADDING, info, paddingSourceChunk);
    }

    public static ProtectionResult dimensionBlocked() {
        return new ProtectionResult(Type.DIMENSION_BLOCKED, null, null);
    }

    public static ProtectionResult biomeBlocked() {
        return new ProtectionResult(Type.BIOME_BLOCKED, null, null);
    }

    public boolean isAllowed() {
        return type.isAllowed();
    }

    public boolean isProtected() {
        return !type.isAllowed();
    }

    public String getDenialMessage(ChunkPos targetChunk) {
        String structureName = structureInfo != null ? structureInfo.getDisplayName() : null;
        String structureType = structureInfo != null ? structureInfo.getTypeString() : null;
        if (!ModConfig.customDenialMessage.isEmpty()) {
            return fillCustom(ModConfig.customDenialMessage, structureName, structureType, targetChunk);
        }
        return autoMessage(type, structureName, structureType, targetChunk,
                ModConfig.includeStructureName, ModConfig.includeStructureType, ModConfig.includeCoordinates);
    }

    /** Fills the placeholders of messages.custom_denial_message. */
    static String fillCustom(String template, @Nullable String structureName, @Nullable String structureType, ChunkPos chunk) {
        return template
                .replace("{structure_name}", structureName != null ? structureName : "structure")
                .replace("{structure_type}", structureType != null ? structureType : "unknown")
                .replace("{chunk_x}", String.valueOf(chunk.x))
                .replace("{chunk_z}", String.valueOf(chunk.z));
    }

    /**
     * One short sentence, e.g. "Can't claim here: this chunk has a protected village." No mod names: players only need
     * to know why. The structure type is only added when the name is hidden (the name already says what it is).
     */
    static String autoMessage(Type type, @Nullable String structureName, @Nullable String structureType, ChunkPos chunk,
                              boolean includeName, boolean includeType, boolean includeCoordinates) {
        String what;
        if (includeName && structureName != null) {
            what = structureName;
        } else if (includeType && structureType != null && type == Type.PROTECTED_STRUCTURE) {
            what = structureType + " structure";
        } else {
            what = "structure";
        }

        StringBuilder message = new StringBuilder("Can't claim here: ");
        switch (type) {
            case PROTECTED_STRUCTURE -> message.append("this chunk has a protected ").append(what);
            case PROTECTED_PADDING -> message.append("too close to a protected ").append(what);
            default -> message.append("this chunk is protected");
        }
        if (includeCoordinates) {
            message.append(" (chunk ").append(chunk.x).append(", ").append(chunk.z).append(")");
        }
        return message.append('.').toString();
    }
}
