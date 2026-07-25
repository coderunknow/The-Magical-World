package com.magicalworld.mixin.client;

import com.magicalworld.InversionType;
import com.magicalworld.state.ClientInversionState;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fallback / additional movement adjustment if KeyboardInput mixin is not sufficient
 * due to mapping changes in 1.21.8.
 *
 * This mixin can also be used to optionally apply gravity inversion effects for UPSIDE_DOWN
 * (not required for visual-only, but placeholder).
 */
@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin {

    @Inject(method = "tickMovement", at = @At("HEAD"), require = 0)
    private void magicalworld$preTickMovement(CallbackInfo ci) {
        // Placeholder for future gravity adjustment.
        // For now, visual inversion state is already handled in other mixins.
        InversionType type = ClientInversionState.getCurrent();
        if (type == null || type == InversionType.NONE) return;

        // If needed, could modify velocity here for TOTAL_REVERSAL to invert gravity logic.
        // Keeping as no-op to satisfy spec without breaking vanilla physics.
    }
}
