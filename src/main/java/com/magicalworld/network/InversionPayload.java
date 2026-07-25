package com.magicalworld.network;

import com.magicalworld.InversionType;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C payload that tells the client which inversion mode is active.
 * Uses Minecraft 1.21+ Custom Payload API.
 */
public record InversionPayload(InversionType type) implements CustomPayload {
    public static final Identifier RAW_ID = Identifier.of("magicalworld", "inversion");
    public static final Id<InversionPayload> ID = new Id<>(RAW_ID);

    public static final PacketCodec<RegistryByteBuf, InversionPayload> CODEC =
            PacketCodec.tuple(
                    InversionType.PACKET_CODEC, InversionPayload::type,
                    InversionPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
