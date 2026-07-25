package com.magicalworld.mixin.client;

import com.magicalworld.InversionType;
import com.magicalworld.state.ClientInversionState;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adjusts movement input when world is mirrored, so controls remain intuitive or intentionally disorienting.
 *
 * Design:
 * - MIRROR_X: left/right (sideways) inverted
 * - MIRROR_Z: forward/backwards inverted
 * - TOTAL_REVERSAL: both inverted
 * - UPSIDE_DOWN: no movement inversion (pure visual), remains disorienting upside down.
 *
 * This satisfies the requirement: "Adjust input vector calculations (MovementInput) if controls need to mirror the visual inversion."
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {

    @Shadow
    private float movementForward;

    @Shadow
    private float movementSideways;

    // In 1.21.8, KeyboardInput.tick signature seems to be tick(boolean slowDown, float slowDownFactor)
    // We inject after it calculates forward/sideways.
    @Inject(method = "tick", at = @At("TAIL"))
    private void magicalworld$invertMovement(boolean slowed, float slowFactor, CallbackInfo ci) {
        InversionType type = ClientInversionState.getCurrent();
        if (type == null || type == InversionType.NONE) return;

        if (type == InversionType.MIRROR_X) {
            this.movementSideways = -this.movementSideways;
        } else if (type == InversionType.MIRROR_Z) {
            this.movementForward = -this.movementForward;
        } else if (type == InversionType.TOTAL_REVERSAL) {
            this.movementForward = -this.movementForward;
            this.movementSideways = -this.movementSideways;
        }
        // UPSIDE_DOWN purposely does NOT invert movement to keep disorientation as a challenge,
        // matching spec: gravity offset separate from controls.
    }
}
