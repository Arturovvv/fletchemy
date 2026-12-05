package com.arutzo.fletchemy.network;

import com.arutzo.fletchemy.Fletchemy;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CycleQuiverArrowPayload() implements CustomPacketPayload {
    public static final Type<CycleQuiverArrowPayload> TYPE =
            new Type<>(Fletchemy.id("cycle_quiver_arrow"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CycleQuiverArrowPayload> CODEC =
            StreamCodec.unit(new CycleQuiverArrowPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}