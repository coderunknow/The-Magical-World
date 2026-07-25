package com.magicalworld.item;

import com.magicalworld.InversionType;
import com.magicalworld.network.InversionPayload;
import com.magicalworld.state.ClientInversionState;
import com.magicalworld.state.ServerInversionState;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * Inversion Core item - right-click cycles through inversion modes.
 * Shift-right-click resets to NONE.
 */
public class InversionCoreItem extends Item {

    public InversionCoreItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        InversionType current;
        if (world.isClient) {
            current = ClientInversionState.getCurrent();
        } else {
            if (user instanceof ServerPlayerEntity sp) {
                current = ServerInversionState.get(sp.getUuid());
            } else {
                current = InversionType.NONE;
            }
        }

        InversionType next;
        if (user.isSneaking()) {
            next = InversionType.NONE;
        } else {
            next = current.next();
        }

        if (world.isClient) {
            // Client side: directly set visual state
            ClientInversionState.setCurrent(next);
            user.sendMessage(getFeedbackText(next), true);
            world.playSound(user, user.getBlockPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 1.0f, next == InversionType.NONE ? 0.8f : 1.2f + next.ordinal() * 0.15f);
        } else {
            // Server side: persist and sync to client
            if (user instanceof ServerPlayerEntity serverPlayer) {
                ServerInversionState.set(serverPlayer.getUuid(), next);
                ServerPlayNetworking.send(serverPlayer, new InversionPayload(next));
                serverPlayer.sendMessage(getFeedbackText(next), true);
            }
        }

        // Cooldown to avoid spam (5 ticks client + server)
        user.getItemCooldownManager().set(this, 5);

        return TypedActionResult.success(stack, world.isClient);
    }

    private static Text getFeedbackText(InversionType type) {
        Formatting color = switch (type) {
            case NONE -> Formatting.GRAY;
            case UPSIDE_DOWN -> Formatting.GOLD;
            case MIRROR_X -> Formatting.AQUA;
            case MIRROR_Z -> Formatting.LIGHT_PURPLE;
            case TOTAL_REVERSAL -> Formatting.DARK_PURPLE;
        };
        String symbol = switch (type) {
            case NONE -> "○";
            case UPSIDE_DOWN -> "↕";
            case MIRROR_X -> "⇄ X";
            case MIRROR_Z -> "⇄ Z";
            case TOTAL_REVERSAL -> "⧉";
        };
        return Text.literal(symbol + " ").formatted(color)
                .append(Text.literal("Inversion: " + type.getDisplayName()).formatted(color, Formatting.BOLD));
    }
}
