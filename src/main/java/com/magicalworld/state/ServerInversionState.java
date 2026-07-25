package com.magicalworld.state;

import com.magicalworld.InversionType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side storage: maps player UUID -> InversionType.
 * Used to re-sync on dimension change / respawn.
 */
public final class ServerInversionState {
    private static final Map<UUID, InversionType> PLAYER_STATES = new ConcurrentHashMap<>();

    private ServerInversionState() {}

    public static InversionType get(UUID uuid) {
        return PLAYER_STATES.getOrDefault(uuid, InversionType.NONE);
    }

    public static void set(UUID uuid, InversionType type) {
        if (type == null || type == InversionType.NONE) {
            PLAYER_STATES.remove(uuid);
        } else {
            PLAYER_STATES.put(uuid, type);
        }
    }

    public static void clear(UUID uuid) {
        PLAYER_STATES.remove(uuid);
    }

    public static Map<UUID, InversionType> snapshot() {
        return Map.copyOf(PLAYER_STATES);
    }
}
