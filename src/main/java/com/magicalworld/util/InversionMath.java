package com.magicalworld.util;

import com.magicalworld.InversionType;
import net.minecraft.util.math.MathHelper;

/**
 * Helper math for inversion transformations.
 * Keeps mixin logic clean.
 */
public final class InversionMath {
    private InversionMath() {}

    /**
     * Apply yaw inversion for mirror modes.
     * Simple mirroring: yaw = 180 - yaw or -yaw depending on axis.
     */
    public static float transformYaw(float originalYaw, InversionType type) {
        return switch (type) {
            case MIRROR_X -> -originalYaw;
            case MIRROR_Z -> 180.0f - originalYaw;
            case TOTAL_REVERSAL -> originalYaw + 180.0f;
            case UPSIDE_DOWN -> originalYaw; // pure roll, yaw unchanged
            default -> originalYaw;
        };
    }

    public static float transformPitch(float originalPitch, InversionType type) {
        return switch (type) {
            case TOTAL_REVERSAL -> -originalPitch; // total reversal inverts pitch
            case UPSIDE_DOWN -> originalPitch; // pure roll, pitch unchanged
            case MIRROR_X, MIRROR_Z -> originalPitch; // mirrors keep pitch
            default -> originalPitch;
        };
    }

    /**
     * Returns roll in degrees to apply in GameRenderer bobView.
     */
    public static float getRollDegrees(InversionType type, float tickDelta) {
        return switch (type) {
            case UPSIDE_DOWN -> 180.0f;
            case TOTAL_REVERSAL -> 180.0f;
            default -> 0.0f;
        };
    }

    public static boolean shouldMirrorX(InversionType type) {
        return type == InversionType.MIRROR_X || type == InversionType.TOTAL_REVERSAL;
    }

    public static boolean shouldMirrorZ(InversionType type) {
        return type == InversionType.MIRROR_Z || type == InversionType.TOTAL_REVERSAL;
    }

    public static boolean shouldInvertForward(InversionType type) {
        return type.mirrorForward();
    }

    public static boolean shouldInvertSideways(InversionType type) {
        return type.mirrorSideways();
    }

    // Smooth lerp for transitions (optional)
    public static float lerpAngle(float delta, float start, float end) {
        return MathHelper.lerpAngleDegrees(delta, start, end);
    }
}
