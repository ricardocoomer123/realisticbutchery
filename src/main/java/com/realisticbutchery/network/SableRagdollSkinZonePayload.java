package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Sent from client to server when finishing a skinning/plucking/shearing stroke on a Sable ragdoll.
 */
public record SableRagdollSkinZonePayload(
        UUID sessionId,
        UUID partSubLevelId,
        int zoneOrdinal,
        float precisionScore,
        boolean mainHand
) implements CustomPacketPayload {
    public static final Type<SableRagdollSkinZonePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "sable_ragdoll_skin_zone"));

    public static final StreamCodec<ByteBuf, SableRagdollSkinZonePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeLong(payload.sessionId().getMostSignificantBits());
                buf.writeLong(payload.sessionId().getLeastSignificantBits());
                buf.writeLong(payload.partSubLevelId().getMostSignificantBits());
                buf.writeLong(payload.partSubLevelId().getLeastSignificantBits());
                ByteBufCodecs.VAR_INT.encode(buf, payload.zoneOrdinal());
                buf.writeFloat(payload.precisionScore());
                buf.writeBoolean(payload.mainHand());
            },
            buf -> new SableRagdollSkinZonePayload(
                    new UUID(buf.readLong(), buf.readLong()),
                    new UUID(buf.readLong(), buf.readLong()),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readFloat(),
                    buf.readBoolean()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
