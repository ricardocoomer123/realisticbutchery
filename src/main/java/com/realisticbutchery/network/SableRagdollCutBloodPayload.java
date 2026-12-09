package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Throttled client-to-server cutting blood notification for active Sable ragdoll sawing.
 */
public record SableRagdollCutBloodPayload(
        UUID sessionId,
        UUID partSubLevelId,
        float cutProgress
) implements CustomPacketPayload {
    public static final Type<SableRagdollCutBloodPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "sable_ragdoll_cut_blood"));

    public static final StreamCodec<ByteBuf, SableRagdollCutBloodPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeLong(payload.sessionId().getMostSignificantBits());
                buf.writeLong(payload.sessionId().getLeastSignificantBits());
                buf.writeLong(payload.partSubLevelId().getMostSignificantBits());
                buf.writeLong(payload.partSubLevelId().getLeastSignificantBits());
                buf.writeFloat(payload.cutProgress());
            },
            buf -> new SableRagdollCutBloodPayload(
                    new UUID(buf.readLong(), buf.readLong()),
                    new UUID(buf.readLong(), buf.readLong()),
                    buf.readFloat()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
