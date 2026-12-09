package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PluckTuftPayload(int carcassEntityId, int tuftOrdinal, boolean mainHand, float precisionScore)
        implements CustomPacketPayload {
    public static final Type<PluckTuftPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "pluck_tuft"));

    public static final StreamCodec<ByteBuf, PluckTuftPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PluckTuftPayload::carcassEntityId,
            ByteBufCodecs.VAR_INT, PluckTuftPayload::tuftOrdinal,
            ByteBufCodecs.BOOL, PluckTuftPayload::mainHand,
            ByteBufCodecs.FLOAT, PluckTuftPayload::precisionScore,
            PluckTuftPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
