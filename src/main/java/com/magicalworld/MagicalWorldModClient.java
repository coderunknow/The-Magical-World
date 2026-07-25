package com.magicalworld;

import com.magicalworld.command.InversionCommand;
import com.magicalworld.network.InversionPayload;
import com.magicalworld.state.ClientInversionState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Client initializer: handles visual inversion state and client-side networking.
 */
public class MagicalWorldModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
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
