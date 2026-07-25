package com.magicalworld;

import com.magicalworld.command.InversionCommand;
import com.magicalworld.network.InversionPayload;
import com.magicalworld.state.ClientInversionState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/**
 * Client initializer: handles visual inversion state and client-side networking.
 */
public class MagicalWorldModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Ensure payload is registered client-side as well (fabric requires both sides registered before receiving)
        // Some versions already registered in common, but double registration is safe if idempotent? We'll only register if needed.
        try {
            PayloadTypeRegistry.playS2C().register(InversionPayload.ID, InversionPayload.CODEC);
        } catch (IllegalArgumentException e) {
            // Already registered from common init in same physical side (integrated server+client)
            MagicalWorldMod.LOGGER.debug("Payload already registered: {}", e.getMessage());
        }

        // Client receiver: update client visual state when server sends packet
        ClientPlayNetworking.registerGlobalReceiver(InversionPayload.ID, (payload, context) -> {
            // Must run on client thread
            context.client().execute(() -> {
                ClientInversionState.setCurrent(payload.type());
                MagicalWorldMod.LOGGER.info("Received inversion sync: {}", payload.type().getName());
            });
        });

        // Register client command (/invert) for local visual control
        InversionCommand.registerClient();

        MagicalWorldMod.LOGGER.info("[MagicalWorld] Client initialized - inversion visual pipeline ready.");
    }
}
