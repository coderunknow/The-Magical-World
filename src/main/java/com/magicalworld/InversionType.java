package com.magicalworld;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Four-directional world inversion modes plus NONE.
 *
 * <ul>
 *   <li>UPSIDE_DOWN - Y-axis flip / upside-down camera & roll 180°</li>
 *   <li>MIRROR_X - East-West flip (horizontal X axis mirror)</li>
 *   <li>MIRROR_Z - North-South flip (horizontal Z axis mirror)</li>
 *   <li>TOTAL_REVERSAL - Complete spatial / perspective inversion</li>
 *   <li>NONE - No inversion (default)</li>
 * </ul>
 */
public enum InversionType {
    NONE(0, "none", "Normal"),
    UPSIDE_DOWN(1, "upside_down", "Upside-Down"),
    MIRROR_X(2, "mirror_x", "Mirror X (East-West)"),
    MIRROR_Z(3, "mirror_z", "Mirror Z (North-South)"),
    TOTAL_REVERSAL(4, "total_reversal", "Total Reversal");

    private final int id;
    private final String name;
    private final String displayName;

    InversionType(int id, String name, String displayName) {
        this.id = id;
        this.name = name;
        this.displayName = displayName;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDisplayName() { return displayName; }

    private static final Map<String, InversionType> BY_NAME = Arrays.stream(values())
            .collect(Collectors.toMap(t -> t.name.toLowerCase(Locale.ROOT), Function.identity()));

    private static final Map<String, InversionType> BY_ALIAS;
    static {
        Map<String, InversionType> map = new java.util.HashMap<>(BY_NAME);
        // aliases for command ergonomics
        map.put("up", UPSIDE_DOWN);
        map.put("down", UPSIDE_DOWN);
        map.put("y", UPSIDE_DOWN);
        map.put("up_down", UPSIDE_DOWN);
        map.put("upside", UPSIDE_DOWN);
        map.put("x", MIRROR_X);
        map.put("east_west", MIRROR_X);
        map.put("east-west", MIRROR_X);
        map.put("ew", MIRROR_X);
        map.put("z", MIRROR_Z);
        map.put("north_south", MIRROR_Z);
        map.put("north-south", MIRROR_Z);
        map.put("ns", MIRROR_Z);
        map.put("total", TOTAL_REVERSAL);
        map.put("spatial", TOTAL_REVERSAL);
        map.put("flip", TOTAL_REVERSAL);
        map.put("full", TOTAL_REVERSAL);
        map.put("all", TOTAL_REVERSAL);
        map.put("normal", NONE);
        map.put("reset", NONE);
        map.put("clear", NONE);
        map.put("off", NONE);
        BY_ALIAS = java.util.Collections.unmodifiableMap(map);
    }

    public static InversionType byName(String name) {
        if (name == null) return NONE;
        InversionType t = BY_ALIAS.get(name.toLowerCase(Locale.ROOT));
        return t != null ? t : NONE;
    }

    public static boolean isValidAlias(String alias) {
        return alias != null && BY_ALIAS.containsKey(alias.toLowerCase(Locale.ROOT));
    }

    public static InversionType fromNameInsensitive(String name) {
        return byName(name);
    }

    public InversionType next() {
        return switch (this) {
            case NONE -> UPSIDE_DOWN;
            case UPSIDE_DOWN -> MIRROR_X;
            case MIRROR_X -> MIRROR_Z;
            case MIRROR_Z -> TOTAL_REVERSAL;
            case TOTAL_REVERSAL -> NONE;
        };
    }

    /** For packet codec */
    public static final PacketCodec<RegistryByteBuf, InversionType> PACKET_CODEC =
            PacketCodecs.VAR_INT.xmap(
                    id -> {
                        InversionType[] vals = values();
                        if (id < 0 || id >= vals.length) return NONE;
                        return vals[id];
                    },
                    InversionType::ordinal
            );

    /** Controls inversion flags */
    public boolean invertsPitch() {
        return this == UPSIDE_DOWN || this == TOTAL_REVERSAL;
    }

    public boolean invertsYaw() {
        // mirror effects conceptually flip yaw
        return this == MIRROR_X || this == MIRROR_Z || this == TOTAL_REVERSAL;
    }

    public boolean mirrorSideways() {
        return this == MIRROR_X || this == TOTAL_REVERSAL;
    }

    public boolean mirrorForward() {
        return this == MIRROR_Z || this == TOTAL_REVERSAL;
    }

    public boolean isUpsideDown() {
        return this == UPSIDE_DOWN || this == TOTAL_REVERSAL;
    }

    public boolean isMirrored() {
        return this == MIRROR_X || this == MIRROR_Z || this == TOTAL_REVERSAL;
    }
}
