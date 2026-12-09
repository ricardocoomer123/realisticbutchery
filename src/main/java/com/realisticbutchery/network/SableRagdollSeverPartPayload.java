package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Sent from client to server when completing a cutting stroke to sever or harvest a Sable ragdoll part.
 */
public record SableRagdollSeverPartPayload(
        UUID sessionId,
        UUID partSubLevelId,
        int partOrdinal,
        boolean mainHand
) implements CustomPacketPayload {
    public static final Type<SableRagdollSeverPartPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "sable_ragdoll_sever_part"));

    public static final StreamCodec<ByteBuf, SableRagdollSeverPartPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeLong(payload.sessionId().getMostSignificantBits());
                buf.writeLong(payload.sessionId().getLeastSignificantBits());
                buf.writeLong(payload.partSubLevelId().getMostSignificantBits());
                buf.writeLong(payload.partSubLevelId().getLeastSignificantBits());
                ByteBufCodecs.VAR_INT.encode(buf, payload.partOrdinal());
                buf.writeBoolean(payload.mainHand());
            },
            buf -> new SableRagdollSeverPartPayload(
                    new UUID(buf.readLong(), buf.readLong()),
                    new UUID(buf.readLong(), buf.readLong()),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readBoolean()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
