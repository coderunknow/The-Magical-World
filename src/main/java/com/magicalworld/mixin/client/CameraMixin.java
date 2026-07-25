package com.magicalworld.mixin.client;

import com.magicalworld.InversionType;
import com.magicalworld.state.ClientInversionState;
import com.magicalworld.util.InversionMath;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Camera inversion mixin.
 * Applies yaw/pitch transformations after vanilla update.
 * Roll is handled in GameRendererMixin via matrix stack.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private float yaw;

    @Shadow
    private float pitch;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPos(double x, double y, double z);

    // For 1.21+ camera stores pos via Vec3d, but setPos double variant exists; keep both paths via field access if needed.

    @Inject(method = "update", at = @At("TAIL"))
    private void magicalworld$applyInversion(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        InversionType type = ClientInversionState.getCurrent();
        if (type == null || type == InversionType.NONE) {
            return;
        }

        // Preserve original yaw/pitch computed by vanilla, then transform.
        float originalYaw = this.yaw;
        float originalPitch = this.pitch;

        float newYaw = InversionMath.transformYaw(originalYaw, type);
        float newPitch = InversionMath.transformPitch(originalPitch, type);

        // Clamp pitch and wrap yaw
        newPitch = Math.max(-90.0f, Math.min(90.0f, newPitch));
        newYaw = newYaw % 360.0f;
        if (newYaw < -180.0f) newYaw += 360.0f;
        else if (newYaw > 180.0f) newYaw -= 360.0f;

        // Only set if changed to avoid recursion loops
        if (newYaw != originalYaw || newPitch != originalPitch) {
            this.setRotation(newYaw, newPitch);
        }

        // For TOTAL_REVERSAL, you could also invert position slightly? Not needed for visual.
        // The spec mentions gravity offset; we could offset eye height, but keep simple visual.
    }
}
