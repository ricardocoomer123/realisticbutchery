package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SeverLimbPayload(
        int carcassEntityId,
        int partOrdinal,
        float swipeAngleRad,
        boolean isGestureSwipe,
        boolean mainHand
) implements CustomPacketPayload {
    public static final Type<SeverLimbPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "sever_limb"));

    public static final StreamCodec<ByteBuf, SeverLimbPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SeverLimbPayload::carcassEntityId,
            ByteBufCodecs.VAR_INT, SeverLimbPayload::partOrdinal,
            ByteBufCodecs.FLOAT, SeverLimbPayload::swipeAngleRad,
            ByteBufCodecs.BOOL, SeverLimbPayload::isGestureSwipe,
            ByteBufCodecs.BOOL, SeverLimbPayload::mainHand,
            SeverLimbPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
