package com.leclowndu93150.dont_touch_our_structures.protection;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The only place that sends a claim denial to chat: one red line per recipient per server tick, whatever mix of claim
 * hooks refused the chunks. Called on the server thread.
 */
public final class DenialMessages {
    /** Shared key for denials to non-player command sources (console, command blocks). */
    private static final UUID NON_PLAYER = new UUID(0L, 0L);
    private static final DenialDedupe DEDUPE = new DenialDedupe();

    private DenialMessages() {
    }

    /** The red chat line for a denial. */
    public static Component format(String message) {
        return Component.literal(message).withStyle(ChatFormatting.RED);
    }

    /** Sends {@code message} to {@code player} unless they already got a denial this tick. */
    public static void send(@Nullable ServerPlayer player, String message) {
        if (player == null) {
            return;
        }
        if (DEDUPE.shouldSend(player.getUUID(), player.server.getTickCount())) {
            player.sendSystemMessage(format(message));
        }
    }

    /** Same as {@link #send(ServerPlayer, String)} for a command source that may not be a player. */
    public static void send(CommandSourceStack source, String message) {
        ServerPlayer player = source.getPlayer();
        if (player != null) {
            send(player, message);
            return;
        }
        MinecraftServer server = source.getServer();
        if (DEDUPE.shouldSend(NON_PLAYER, server.getTickCount())) {
            source.sendSystemMessage(format(message));
        }
    }

    /** Forgets every recipient (server stop). */
    public static void reset() {
        DEDUPE.clear();
    }
}
