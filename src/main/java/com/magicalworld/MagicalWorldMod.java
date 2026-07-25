package com.magicalworld;

import com.magicalworld.command.InversionCommand;
import com.magicalworld.item.InversionCoreItem;
import com.magicalworld.network.InversionPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common / Server initializer.
 * Registers item and command and networking payload type.
 */
public class MagicalWorldMod implements ModInitializer {
    public static final String MOD_ID = "magicalworld";
    public static final Logger LOGGER = LoggerFactory.getLogger("TheMagicalWorld");

    public static final Item INVERSION_CORE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "inversion_core"),
            new InversionCoreItem(new Item.Settings().maxCount(1).fireproof())
    );

    @Override
    public void onInitialize() {
        LOGGER.info("[MagicalWorld] Initializing common...");

        // Register S2C payload (server to client sync)
        PayloadTypeRegistry.playS2C().register(InversionPayload.ID, InversionPayload.CODEC);

        // Register command (server dispatcher)
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                InversionCommand.register(dispatcher)
        );

        LOGGER.info("[MagicalWorld] Inversion Core item registered: {}", Registries.ITEM.getId(INVERSION_CORE));
        LOGGER.info("[MagicalWorld] Commands and networking ready.");
    }
}
