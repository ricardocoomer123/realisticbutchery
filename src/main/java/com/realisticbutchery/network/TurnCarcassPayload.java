package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TurnCarcassPayload(
        int playerEntityId,
        int carcassEntityId,
        float axisLocalX,
        float axisLocalZ,
        boolean fromFlipped,
        float fromTurnYawDeg,
        boolean toFlipped,
        float toTurnYawDeg
) implements CustomPacketPayload {
    public static final Type<TurnCarcassPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "turn_carcass"));

    public static final StreamCodec<ByteBuf, TurnCarcassPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                ByteBufCodecs.VAR_INT.encode(buf, payload.playerEntityId());
                ByteBufCodecs.VAR_INT.encode(buf, payload.carcassEntityId());
                buf.writeFloat(payload.axisLocalX());
                buf.writeFloat(payload.axisLocalZ());
                buf.writeBoolean(payload.fromFlipped());
                buf.writeFloat(payload.fromTurnYawDeg());
                buf.writeBoolean(payload.toFlipped());
                buf.writeFloat(payload.toTurnYawDeg());
            },
            buf -> new TurnCarcassPayload(
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readBoolean(),
                    buf.readFloat(),
                    buf.readBoolean(),
                    buf.readFloat()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
