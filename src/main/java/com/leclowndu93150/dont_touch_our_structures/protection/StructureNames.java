package com.leclowndu93150.dont_touch_our_structures.protection;

import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Short, player-friendly structure names for denial messages ({@code minecraft:village_plains} -> "village").
 * <p>
 * Pure logic, no Minecraft bootstrap: the translation lookup is passed in as a function so unit tests can run without a game.
 * Order: config override, then a server-side translation, then {@link #fallback(ResourceLocation)}.
 */
public final class StructureNames {

    /** Variant families: any path starting with the prefix gets the family name. Checked in order. */
    private static final List<Map.Entry<String, String>> FAMILIES = List.of(
            Map.entry("village", "village"),
            Map.entry("ruined_portal", "ruined portal"),
            Map.entry("shipwreck", "shipwreck"),
            Map.entry("ocean_ruin", "ocean ruin"),
            Map.entry("trail_ruins", "trail ruins"),
            Map.entry("mineshaft", "mineshaft"),
            Map.entry("pillager_outpost", "pillager outpost"),
            Map.entry("ancient_city", "ancient city"),
            Map.entry("trial_chambers", "trial chambers"),
            Map.entry("bastion_remnant", "bastion remnant"),
            Map.entry("nether_fossil", "nether fossil"),
            Map.entry("end_city", "end city"));

    /** Vanilla ids whose path is not the name players know. Only used for the minecraft namespace. */
    private static final Map<String, String> VANILLA_NAMES = Map.of(
            "mansion", "woodland mansion",
            "monument", "ocean monument",
            "fortress", "nether fortress",
            "jungle_pyramid", "jungle temple",
            "desert_pyramid", "desert temple",
            "swamp_hut", "witch hut");

    /** Trailing biome/variant words dropped from unknown ids ("tower_desert" -> "tower"). */
    private static final Set<String> VARIANT_SUFFIXES = Set.of(
            "plains", "desert", "savanna", "snowy", "taiga", "mesa", "badlands", "jungle", "swamp", "mountains",
            "beached", "cold", "warm", "frozen", "birch", "mushroom", "normal", "small", "large", "variant");

    /** Minecraft's legacy formatting-code prefix; not allowed in ops-provided names. */
    private static final char SECTION_SIGN = (char) 0xA7;

    private StructureNames() {
    }

    /**
     * Resolves the name to show for a structure.
     *
     * @param overrides   ops' {@code messages.structure_display_names}, keyed by full id
     * @param translation returns the translated text for a key, or null when the key is missing
     */
    public static String resolve(ResourceLocation id, Map<ResourceLocation, String> overrides,
                                 Function<String, String> translation) {
        String override = overrides.get(id);
        if (override != null) {
            return override;
        }
        for (String key : translationKeys(id)) {
            String translated = translation.apply(key);
            if (translated != null && !translated.isBlank() && !translated.equals(key)) {
                return translated;
            }
        }
        return fallback(id);
    }

    /** Translation keys tried for a structure, most common convention first. */
    public static List<String> translationKeys(ResourceLocation id) {
        return List.of("structure." + id.getNamespace() + "." + id.getPath(),
                id.getNamespace() + ".structure." + id.getPath());
    }

    /** Cleaned English name from the id alone: variant families collapsed, no namespace, no underscores. */
    public static String fallback(ResourceLocation id) {
        String path = id.getPath().toLowerCase(Locale.ROOT);
        int slash = path.lastIndexOf('/');
        if (slash >= 0 && slash < path.length() - 1) {
            path = path.substring(slash + 1);
        }

        for (Map.Entry<String, String> family : FAMILIES) {
            String prefix = family.getKey();
            if (path.equals(prefix) || path.startsWith(prefix + "_") || path.startsWith(prefix + "s")) {
                return family.getValue();
            }
        }
        if (ResourceLocation.DEFAULT_NAMESPACE.equals(id.getNamespace())) {
            String vanilla = VANILLA_NAMES.get(path);
            if (vanilla != null) {
                return vanilla;
            }
        }
        return clean(dropVariantSuffix(path));
    }

    private static String dropVariantSuffix(String path) {
        String result = stripLastWord(path, word -> !word.isEmpty() && word.chars().allMatch(Character::isDigit));
        return stripLastWord(result, VARIANT_SUFFIXES::contains);
    }

    private static String stripLastWord(String path, java.util.function.Predicate<String> drop) {
        int underscore = path.lastIndexOf('_');
        if (underscore <= 0) {
            return path;
        }
        String last = path.substring(underscore + 1);
        return drop.test(last) ? path.substring(0, underscore) : path;
    }

    private static String clean(String path) {
        String name = path.replace('_', ' ').replace('-', ' ').replace('/', ' ').trim().replaceAll(" +", " ");
        return name.isEmpty() ? "structure" : name;
    }

    /** Validates an ops-provided display name: 1-64 printable characters, no formatting codes. */
    public static boolean isValidName(@Nullable String name) {
        if (name == null || name.isBlank() || name.length() > 64) {
            return false;
        }
        return name.chars().noneMatch(c -> c == SECTION_SIGN || Character.isISOControl(c));
    }
}
