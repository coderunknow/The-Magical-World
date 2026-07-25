package com.magicalworld.command;

import com.magicalworld.InversionType;
import com.magicalworld.network.InversionPayload;
import com.magicalworld.state.ClientInversionState;
import com.magicalworld.state.ServerInversionState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Arrays;

/**
 * Registers /invert <direction> for both dedicated server and integrated client.
 *
 * Server aspects:
 *   /invert <mode> -> sets server state and sends packet to executors.
 *
 * Client aspects (for singleplayer or permissive client commands):
 *   /invert <mode> direct client visual without needing packet, useful for testing.
 */
public final class InversionCommand {

    private static final SuggestionProvider<ServerCommandSource> SERVER_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(
                    Arrays.stream(InversionType.values()).map(t -> t.getName().toLowerCase()).toList(),
                    builder
            );

    private static final com.mojang.brigadier.suggestion.SuggestionProvider<FabricClientCommandSource> CLIENT_SUGGESTIONS = (ctx, builder) ->
            CommandSource.suggestMatching(
                    Arrays.stream(InversionType.values()).map(t -> t.getName().toLowerCase()).toList(),
                    builder
            );

    private InversionCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("invert")
                        .requires(src -> src.hasPermissionLevel(2) || src.getEntity() != null) // allow non-op players for fun, but server command usually requires 2
                        .then(CommandManager.argument("direction", StringArgumentType.word())
                                .suggests(SERVER_SUGGESTIONS)
                                .executes(InversionCommand::executeServer)
                        )
                        .executes(ctx -> {
                            // no arg -> show current
                            ServerCommandSource source = ctx.getSource();
                            if (source.getEntity() instanceof ServerPlayerEntity sp) {
                                InversionType cur = ServerInversionState.get(sp.getUuid());
                                source.sendFeedback(() -> Text.literal("Current inversion: " + cur.getDisplayName()).formatted(Formatting.YELLOW), false);
                                return 1;
                            }
                            source.sendFeedback(() -> Text.literal("Usage: /invert <upside_down|mirror_x|mirror_z|total_reversal|none>").formatted(Formatting.RED), false);
                            return 0;
                        })
        );
    }

    private static int executeServer(CommandContext<ServerCommandSource> ctx) {
        String dirArg = StringArgumentType.getString(ctx, "direction");
        InversionType type = InversionType.byName(dirArg);

        // validate - if user typed invalid and byName returned NONE but input wasn't none alias, we still treat as NONE? Allow but inform.
        ServerCommandSource source = ctx.getSource();

        if (source.getEntity() instanceof ServerPlayerEntity player) {
            ServerInversionState.set(player.getUuid(), type);
            ServerPlayNetworking.send(player, new InversionPayload(type));
            source.sendFeedback(() -> Text.literal("Set inversion to ")
                    .append(Text.literal(type.getDisplayName()).formatted(Formatting.AQUA, Formatting.BOLD))
                    .append(Text.literal(" for " + player.getName().getString())), true);
        } else {
            // console executed - apply to all? For simplicity, feedback only, since console has no player to invert
            source.sendFeedback(() -> Text.literal("Inversion command executed for type: " + type.getDisplayName() + " (applies to executing player only)").formatted(Formatting.GRAY), false);
            // If console wants to apply to all, could iterate. We'll apply to all online players for console convenience
            if (source.getServer() != null) {
                for (ServerPlayerEntity p : source.getServer().getPlayerManager().getPlayerList()) {
                    ServerInversionState.set(p.getUuid(), type);
                    ServerPlayNetworking.send(p, new InversionPayload(type));
                    p.sendMessage(Text.literal("Server set inversion to " + type.getDisplayName()).formatted(Formatting.YELLOW), false);
                }
            }
        }
        return 1;
    }

    // Client command registration helper - called from client initializer

    public static void registerClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(
                    ClientCommandManager.literal("invert")
                            .then(ClientCommandManager.argument("direction", StringArgumentType.word())
                                    .suggests(CLIENT_SUGGESTIONS)
                                    .executes(ctx -> {
                                        String dir = StringArgumentType.getString(ctx, "direction");
                                        InversionType type = InversionType.byName(dir);
                                        ClientInversionState.setCurrent(type);
                                        ctx.getSource().sendFeedback(Text.literal("Client inversion set to " + type.getDisplayName()).formatted(Formatting.GREEN));
                                        return 1;
                                    })
                            )
                            .executes(ctx -> {
                                InversionType cur = ClientInversionState.getCurrent();
                                ctx.getSource().sendFeedback(Text.literal("Current client inversion: " + cur.getDisplayName()).formatted(Formatting.YELLOW));
                                return 1;
                            })
            );
        });
    }
}
