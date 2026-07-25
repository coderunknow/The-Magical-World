package com.magicalworld.mixin.client;

import com.magicalworld.InversionType;
import com.magicalworld.state.ClientInversionState;
import net.minecraft.client.input.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Input mixin - works for yarn 1.19 to 1.21+ where Input is base class holding movement fields.
 */
@Mixin(Input.class)
public class InputMixin {

    @Shadow
    public float movementForward;

    @Shadow
    public float movementSideways;

    @Inject(method = "tick", at = @At(value = "TAIL"))
    private void magicalworld$invertInput(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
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
    }
}
