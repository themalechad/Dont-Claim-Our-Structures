package com.leclowndu93150.dont_touch_our_structures.protection;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Remembers who already got a denial in the current server tick, so a refused area claim or drag gives one chat line
 * instead of one per chunk (and a mixin refusal plus a claim-event refusal in the same tick still give one line).
 * <p>
 * Pure logic with an explicit tick so it can be unit-tested. Only the players of the current tick are kept, so memory
 * never grows with the number of players who ever claimed.
 */
public final class DenialDedupe {
    private long currentTick = Long.MIN_VALUE;
    private final Set<UUID> notifiedThisTick = new HashSet<>();

    /** True the first time {@code recipient} asks in {@code tick}; false for every later call in the same tick. */
    public synchronized boolean shouldSend(UUID recipient, long tick) {
        if (tick != currentTick) {
            currentTick = tick;
            notifiedThisTick.clear();
        }
        return notifiedThisTick.add(recipient);
    }

    public synchronized void clear() {
        currentTick = Long.MIN_VALUE;
        notifiedThisTick.clear();
    }
}
