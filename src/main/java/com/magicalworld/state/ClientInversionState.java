package com.magicalworld.state;

import com.magicalworld.InversionType;

/**
 * Client-side inversion state holder.
 * This is the authoritative visual state for the local player.
 * Server can sync via InversionPayload.
 */
public final class ClientInversionState {
    private static volatile InversionType current = InversionType.NONE;
    private static volatile long lastChangedMillis = 0L;
    private static volatile boolean transitionActive = false;

    private ClientInversionState() {}

    public static InversionType getCurrent() {
        return current;
    }

    public static void setCurrent(InversionType type) {
        if (type == null) type = InversionType.NONE;
        current = type;
        lastChangedMillis = System.currentTimeMillis();
        transitionActive = true;
    }

    public static long getLastChangedMillis() {
        return lastChangedMillis;
    }

    public static boolean isDefault() {
        return current == InversionType.NONE;
    }

    public static void reset() {
        setCurrent(InversionType.NONE);
    }

    /** Progress 0-1 for optional smooth interpolation */
    public static float getTransitionProgress(float tickDelta) {
        if (!transitionActive) return 1.0f;
        long elapsed = System.currentTimeMillis() - lastChangedMillis;
        float prog = Math.min(1.0f, elapsed / 300.0f);
        if (prog >= 1.0f) transitionActive = false;
        return prog;
    }
}
