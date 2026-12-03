package com.arutzo.fletchemy.network;

import com.arutzo.fletchemy.Fletchemy;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenEquippedQuiverPayload() implements CustomPacketPayload {
    public static final Type<OpenEquippedQuiverPayload> TYPE =
            new Type<>(Fletchemy.id("open_equipped_quiver"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenEquippedQuiverPayload> CODEC =
            StreamCodec.unit(new OpenEquippedQuiverPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}