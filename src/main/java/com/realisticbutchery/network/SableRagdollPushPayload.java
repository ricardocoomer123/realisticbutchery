package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Sent from client to server when rolling/pushing a Sable ragdoll carcass with an empty hand.
 */
public record SableRagdollPushPayload(
        UUID sessionId,
        float pushX,
        float pushY,
        float pushZ
) implements CustomPacketPayload {
    public static final Type<SableRagdollPushPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "sable_ragdoll_push"));

    public static final StreamCodec<ByteBuf, SableRagdollPushPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeLong(payload.sessionId().getMostSignificantBits());
                buf.writeLong(payload.sessionId().getLeastSignificantBits());
                buf.writeFloat(payload.pushX());
                buf.writeFloat(payload.pushY());
                buf.writeFloat(payload.pushZ());
            },
            buf -> new SableRagdollPushPayload(
                    new UUID(buf.readLong(), buf.readLong()),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
