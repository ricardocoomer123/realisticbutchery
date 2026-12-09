package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server payload triggered when the player completes a mouse-drag heave
 * past the tipping threshold to roll a carcass 180 degrees around an entity-local horizontal axis.
 */
public record RequestTurnCarcassPayload(
        int carcassEntityId,
        float axisLocalX,
        float axisLocalZ
) implements CustomPacketPayload {
    public static final Type<RequestTurnCarcassPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "request_turn_carcass")
    );

    public static final StreamCodec<ByteBuf, RequestTurnCarcassPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            RequestTurnCarcassPayload::carcassEntityId,
            ByteBufCodecs.FLOAT,
            RequestTurnCarcassPayload::axisLocalX,
            ByteBufCodecs.FLOAT,
            RequestTurnCarcassPayload::axisLocalZ,
            RequestTurnCarcassPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
