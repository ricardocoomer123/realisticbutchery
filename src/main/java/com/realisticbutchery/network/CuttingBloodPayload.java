package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Throttled client-to-server notification emitted while actively sawing a locked limb,
 * growing the carcass ground blood pool and broadcasting cutting blood bursts to nearby players.
 */
public record CuttingBloodPayload(
        int carcassEntityId,
        int partOrdinal,
        float cutProgress
) implements CustomPacketPayload {
    public static final Type<CuttingBloodPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "cutting_blood"));

    public static final StreamCodec<ByteBuf, CuttingBloodPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CuttingBloodPayload::carcassEntityId,
            ByteBufCodecs.VAR_INT, CuttingBloodPayload::partOrdinal,
            ByteBufCodecs.FLOAT, CuttingBloodPayload::cutProgress,
            CuttingBloodPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
