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
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    private static long lastAppliedFrame = -1L;

    /**
     * Single injection point with require=0 and a millisecond-level frame guard
     * to prevent double application when multiple overloads exist.
     */
    @Inject(method = "bobView", at = @At("HEAD"), require = 0)
    private void magicalworld$onBobView(MatrixStack matrices, CallbackInfo ci) {
        long now = System.currentTimeMillis();
        if (now == lastAppliedFrame) {
            return; // same frame, skip double apply
        }
        lastAppliedFrame = now;

        InversionType type = ClientInversionState.getCurrent();
        if (type == null || type == InversionType.NONE) return;

        switch (type) {
            case UPSIDE_DOWN -> {
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0f));
            }
            case MIRROR_X -> {
                matrices.scale(-1.0f, 1.0f, 1.0f);
            }
            case MIRROR_Z -> {
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
                matrices.scale(-1.0f, 1.0f, 1.0f);
            }
            case TOTAL_REVERSAL -> {
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0f));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
                matrices.scale(-1.0f, -1.0f, 1.0f);
            }
            default -> {}
        }
    }
}
