package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record KnifeChopPayload(
        int playerEntityId,
        int carcassEntityId,
        boolean mainHand,
        int partOrdinal,
        float swipeAngleRad,
        boolean isGestureSwipe
) implements CustomPacketPayload {
    public static final Type<KnifeChopPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "knife_chop"));

    public static final StreamCodec<ByteBuf, KnifeChopPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, KnifeChopPayload::playerEntityId,
            ByteBufCodecs.VAR_INT, KnifeChopPayload::carcassEntityId,
            ByteBufCodecs.BOOL, KnifeChopPayload::mainHand,
            ByteBufCodecs.VAR_INT, KnifeChopPayload::partOrdinal,
            ByteBufCodecs.FLOAT, KnifeChopPayload::swipeAngleRad,
            ByteBufCodecs.BOOL, KnifeChopPayload::isGestureSwipe,
            KnifeChopPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
