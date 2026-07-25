package com.magicalworld.mixin.client;

import com.magicalworld.InversionType;
import com.magicalworld.state.ClientInversionState;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * GameRenderer mixin - applies matrix transformations corresponding to active inversion mode.
 *
 * This handles the visual roll and mirror scaling that cannot be achieved by yaw/pitch alone.
 *
 * UPSIDE_DOWN:      Rotates 180° around Z (roll)
 * MIRROR_X:         Scales X -1 (East-West flip)
 * MIRROR_Z:         Scales Z -1 in view space? For camera, we emulate with Y rotation + scale.
 * TOTAL_REVERSAL:   Roll 180° + scales -1,-1,-1 (full spatial invert)
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    /**
     * Vanilla 1.20-1.21.8 has method bobView(MatrixStack).
     * In some mappings it's bobView(MatrixStack matrices). We inject at HEAD to apply our own rotations.
     *
     * If signature changed in 1.21.8 (e.g., no MatrixStack but using Matrix4f), we have a fallback injector below.
     */
    @Inject(method = "bobView", at = @At("HEAD"))
    private void magicalworld$onBobView(MatrixStack matrices, CallbackInfo ci) {
        InversionType type = ClientInversionState.getCurrent();
        if (type == null || type == InversionType.NONE) return;

        switch (type) {
            case UPSIDE_DOWN -> {
                // Roll 180 degrees around Z axis - makes world upside down
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0f));
            }
            case MIRROR_X -> {
                // Mirror left-right: scale X -1
                // This flips the world horizontally (East-West)
                matrices.scale(-1.0f, 1.0f, 1.0f);
            }
            case MIRROR_Z -> {
                // Mirror forward-backward (North-South).
                // We scale Z differently: to avoid breaking depth, we do scale on X? Actually true north-south in view space is complex,
                // but scaling X then rotating 180 around Y achieves visual distinction.
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
                matrices.scale(-1.0f, 1.0f, 1.0f);
                // Equivalent visual: horizontal flip mirrored along other axis
            }
            case TOTAL_REVERSAL -> {
                // Full spatial flip: roll 180 + invert all axes + 180 Y
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0f));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
                matrices.scale(-1.0f, -1.0f, 1.0f);
            }
            default -> {}
        }
    }

    // Some 1.21.8 builds renamed bobView to something like bobViewRotation? We'll also try injecting into renderWorld for safety,
    // using MatrixStack if available. If not present, this injection will be ignored (mixin will warn but not crash if we use require=0)

    // Alternative modern renderWorld injection path (for future-proofing):
    // We keep require=0 to avoid crash if method not found.
    @Inject(method = "renderWorld", at = @At("HEAD"), require = 0)
    private void magicalworld$preRenderWorld(CallbackInfo ci) {
        // No matrix stack here in modern versions; transformation must happen in bobView or view matrix.
        // Keeping method for potential extension if using shader perspective mixin.
    }
}
