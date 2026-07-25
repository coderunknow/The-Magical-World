package com.magicalworld;

import com.magicalworld.command.InversionCommand;
import com.magicalworld.item.InversionCoreItem;
import com.magicalworld.network.InversionPayload;
import com.magicalworld.state.ServerInversionState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.player.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common / Server initializer.
 * Registers item and command and networking payload types once.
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

        // Register payloads ONCE only
        PayloadTypeRegistry.playS2C().register(InversionPayload.ID, InversionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(InversionPayload.ID, InversionPayload.CODEC);

        // C2S receiver: client sends inversion request -> update server state and sync back
        ServerPlayNetworking.registerGlobalReceiver(InversionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (player != null) {
                ServerInversionState.set(player.getUuid(), payload.type());
                ServerPlayNetworking.send(player, new InversionPayload(payload.type()));
            }
        });

        // Register command (server dispatcher)
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                InversionCommand.register(dispatcher)
        );

        // Item group events: add to Ingredients and Tools (duplicates removed by API)
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> entries.add(INVERSION_CORE));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(INVERSION_CORE));

        // Resync hooks
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            if (player != null && ModConfig.KEEP_INVERSION_ON_DEATH) {
                InversionType saved = ServerInversionState.get(player.getUuid());
                if (saved != null && saved != InversionType.NONE) {
                    ServerPlayNetworking.send(player, new InversionPayload(saved));
                }
            }
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (ModConfig.KEEP_INVERSION_ON_DEATH) {
                InversionType saved = ServerInversionState.get(newPlayer.getUuid());
                if (saved != null && saved != InversionType.NONE) {
                    ServerInversionState.set(newPlayer.getUuid(), saved);
                    ServerPlayNetworking.send(newPlayer, new InversionPayload(saved));
                }
            }
        });

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            InversionType saved = ServerInversionState.get(player.getUuid());
            if (saved != null && saved != InversionType.NONE) {
                ServerPlayNetworking.send(player, new InversionPayload(saved));
            }
        });

        LOGGER.info("[MagicalWorld] Inversion Core item registered: {}", Registries.ITEM.getId(INVERSION_CORE));
        LOGGER.info("[MagicalWorld] Commands, networking, and resync hooks ready.");
    }
}
