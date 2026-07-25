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
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;

/**
 * Registers /invert <direction> [player] for server and /invert /inversion for client.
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
                        .requires(src -> src.hasPermissionLevel(2) || src.getEntity() != null)
                        .then(CommandManager.argument("direction", StringArgumentType.word())
                                .suggests(SERVER_SUGGESTIONS)
                                .executes(ctx -> executeServer(ctx, StringArgumentType.getString(ctx, "direction"), null))
                                .then(CommandManager.argument("player", EntityArgumentType.players())
                                        .executes(ctx -> executeServer(ctx,
                                                StringArgumentType.getString(ctx, "direction"),
                                                EntityArgumentType.getPlayers(ctx, "player")))
                                )
                        )
                        .executes(ctx -> showCurrent(ctx))
        );
    }

    private static int showCurrent(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        if (source.getEntity() instanceof ServerPlayerEntity sp) {
            InversionType cur = ServerInversionState.get(sp.getUuid());
            source.sendFeedback(() -> Text.literal("Current inversion: " + cur.getDisplayName()).formatted(Formatting.YELLOW), false);
            return 1;
        }
        source.sendFeedback(() -> Text.literal("Usage: /invert <upside_down|mirror_x|mirror_z|total_reversal|none> [player]").formatted(Formatting.RED), false);
        return 0;
    }

    private static int executeServer(CommandContext<ServerCommandSource> ctx, String dirArg, Collection<ServerPlayerEntity> targets) {
        if (!InversionType.isValidAlias(dirArg)) {
            ctx.getSource().sendFeedback(() -> Text.literal("Unknown inversion direction: " + dirArg + ". Valid directions: upside_down, mirror_x, mirror_z, total_reversal, none").formatted(Formatting.RED), false);
            return 0;
        }
        InversionType type = InversionType.byName(dirArg);
        ServerCommandSource source = ctx.getSource();
        if (targets != null && !targets.isEmpty()) {
            for (ServerPlayerEntity player : targets) {
                ServerInversionState.set(player.getUuid(), type);
                ServerPlayNetworking.send(player, new InversionPayload(type));
            }
            source.sendFeedback(() -> Text.literal("Set inversion to ")
                    .append(Text.literal(type.getDisplayName()).formatted(Formatting.AQUA, Formatting.BOLD))
                    .append(Text.literal(" for " + targets.size() + " player(s)")), true);
            return 1;
        }
        if (source.getEntity() instanceof ServerPlayerEntity player) {
            ServerInversionState.set(player.getUuid(), type);
            ServerPlayNetworking.send(player, new InversionPayload(type));
            source.sendFeedback(() -> Text.literal("Set inversion to ")
                    .append(Text.literal(type.getDisplayName()).formatted(Formatting.AQUA, Formatting.BOLD))
                    .append(Text.literal(" for " + player.getName().getString())), true);
            return 1;
        }
        // Console executed without player target -> apply to all online players
        if (source.getServer() != null) {
            Collection<ServerPlayerEntity> all = source.getServer().getPlayerManager().getPlayerList();
            for (ServerPlayerEntity p : all) {
                ServerInversionState.set(p.getUuid(), type);
                ServerPlayNetworking.send(p, new InversionPayload(type));
                p.sendMessage(Text.literal("Server set inversion to " + type.getDisplayName()).formatted(Formatting.YELLOW), false);
            }
            source.sendFeedback(() -> Text.literal("Server set inversion to ")
                    .append(Text.literal(type.getDisplayName()).formatted(Formatting.AQUA, Formatting.BOLD))
                    .append(Text.literal(" for all online players (" + all.size() + ")")), true);
        } else {
            source.sendFeedback(() -> Text.literal("Inversion command executed for type: " + type.getDisplayName() + " (applies to executing player only)").formatted(Formatting.GRAY), false);
        }
        return 1;
    }

    public static void registerClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            // Register both /invert and /inversion
            dispatcher.register(
                    ClientCommandManager.literal("invert")
                            .then(ClientCommandManager.argument("direction", StringArgumentType.word())
                                    .suggests(CLIENT_SUGGESTIONS)
                                    .executes(ctx -> executeClient(ctx, StringArgumentType.getString(ctx, "direction")))
                            )
                            .executes(ctx -> executeClientNoArg(ctx))
            );
            dispatcher.register(
                    ClientCommandManager.literal("inversion")
                            .then(ClientCommandManager.argument("direction", StringArgumentType.word())
                                    .suggests(CLIENT_SUGGESTIONS)
                                    .executes(ctx -> executeClient(ctx, StringArgumentType.getString(ctx, "direction")))
                            )
                            .executes(ctx -> executeClientNoArg(ctx))
            );
        });
    }

    private static int executeClient(CommandContext<FabricClientCommandSource> ctx, String dir) {
        if (!InversionType.isValidAlias(dir)) {
            ctx.getSource().sendFeedback(Text.literal("Unknown inversion direction: " + dir + ". Valid: upside_down, mirror_x, mirror_z, total_reversal, none").formatted(Formatting.RED));
            return 0;
        }
        InversionType type = InversionType.byName(dir);
        ClientInversionState.setCurrent(type);
        ClientPlayNetworking.send(new InversionPayload(type));
        ctx.getSource().sendFeedback(Text.literal("Client inversion set to " + type.getDisplayName()).formatted(Formatting.GREEN));
        return 1;
    }

    private static int executeClientNoArg(CommandContext<FabricClientCommandSource> ctx) {
        InversionType cur = ClientInversionState.getCurrent();
        ClientPlayNetworking.send(new InversionPayload(cur));
        ctx.getSource().sendFeedback(Text.literal("Current client inversion: " + cur.getDisplayName()).formatted(Formatting.YELLOW));
        return 1;
    }
}
