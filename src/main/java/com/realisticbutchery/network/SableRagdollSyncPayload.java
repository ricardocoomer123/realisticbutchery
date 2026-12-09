package com.realisticbutchery.network;

import com.realisticbutchery.RealisticButcheryMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Synchronizes active Sable ragdoll butchery state (source entity identity, villager appearance,
 * prep/part bitmasks, and per-part Sable sub-level bindings) from server to client.
 */
public record SableRagdollSyncPayload(
        UUID sessionId,
        UUID sourceEntityUuid,
        int sourceEntityId,
        String speciesId,
        boolean isBaby,
        boolean onFire,
        int woolColorId,
        String villagerType,
        String villagerProfession,
        int villagerLevel,
        int prepMask,
        int partsMask,
        boolean removed,
        List<PartEntry> parts
) implements CustomPacketPayload {
    public record PartEntry(
            UUID partSubLevelId,
            String partName,
            int partOrdinal,
            boolean severed,
            boolean isTorso
    ) {
    }

    public static final Type<SableRagdollSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "sable_ragdoll_sync"));

    public static final StreamCodec<ByteBuf, SableRagdollSyncPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                writeUuid(buf, payload.sessionId());
                writeUuid(buf, payload.sourceEntityUuid());
                ByteBufCodecs.VAR_INT.encode(buf, payload.sourceEntityId());
                ByteBufCodecs.STRING_UTF8.encode(buf, nonNull(payload.speciesId()));
                buf.writeBoolean(payload.isBaby());
                buf.writeBoolean(payload.onFire());
                ByteBufCodecs.VAR_INT.encode(buf, payload.woolColorId());
                ByteBufCodecs.STRING_UTF8.encode(buf, nonNull(payload.villagerType()));
                ByteBufCodecs.STRING_UTF8.encode(buf, nonNull(payload.villagerProfession()));
                ByteBufCodecs.VAR_INT.encode(buf, payload.villagerLevel());
                ByteBufCodecs.VAR_INT.encode(buf, payload.prepMask());
                ByteBufCodecs.VAR_INT.encode(buf, payload.partsMask());
                buf.writeBoolean(payload.removed());
                List<PartEntry> partList = payload.parts() != null ? payload.parts() : List.of();
                ByteBufCodecs.VAR_INT.encode(buf, partList.size());
                for (PartEntry entry : partList) {
                    writeUuid(buf, entry.partSubLevelId());
                    ByteBufCodecs.STRING_UTF8.encode(buf, nonNull(entry.partName()));
                    ByteBufCodecs.VAR_INT.encode(buf, entry.partOrdinal());
                    buf.writeBoolean(entry.severed());
                    buf.writeBoolean(entry.isTorso());
                }
            },
            buf -> {
                UUID sessionId = readUuid(buf);
                UUID sourceEntityUuid = readUuid(buf);
                int sourceEntityId = ByteBufCodecs.VAR_INT.decode(buf);
                String speciesId = ByteBufCodecs.STRING_UTF8.decode(buf);
                boolean isBaby = buf.readBoolean();
                boolean onFire = buf.readBoolean();
                int woolColorId = ByteBufCodecs.VAR_INT.decode(buf);
                String villagerType = ByteBufCodecs.STRING_UTF8.decode(buf);
                String villagerProfession = ByteBufCodecs.STRING_UTF8.decode(buf);
                int villagerLevel = ByteBufCodecs.VAR_INT.decode(buf);
                int prepMask = ByteBufCodecs.VAR_INT.decode(buf);
                int partsMask = ByteBufCodecs.VAR_INT.decode(buf);
                boolean removed = buf.readBoolean();
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                List<PartEntry> parts = new ArrayList<>(Math.max(0, Math.min(count, 64)));
                for (int i = 0; i < count; i++) {
                    UUID partId = readUuid(buf);
                    String partName = ByteBufCodecs.STRING_UTF8.decode(buf);
                    int partOrdinal = ByteBufCodecs.VAR_INT.decode(buf);
                    boolean severed = buf.readBoolean();
                    boolean isTorso = buf.readBoolean();
                    parts.add(new PartEntry(partId, partName, partOrdinal, severed, isTorso));
                }
                return new SableRagdollSyncPayload(
                        sessionId,
                        sourceEntityUuid,
                        sourceEntityId,
                        speciesId,
                        isBaby,
                        onFire,
                        woolColorId,
                        villagerType,
                        villagerProfession,
                        villagerLevel,
                        prepMask,
                        partsMask,
                        removed,
                        List.copyOf(parts)
                );
            }
    );

    private static String nonNull(String s) {
        return s != null ? s : "";
    }

    private static void writeUuid(ByteBuf buf, UUID uuid) {
        UUID u = uuid != null ? uuid : new UUID(0L, 0L);
        buf.writeLong(u.getMostSignificantBits());
        buf.writeLong(u.getLeastSignificantBits());
    }

    private static UUID readUuid(ByteBuf buf) {
        long msb = buf.readLong();
        long lsb = buf.readLong();
        return new UUID(msb, lsb);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
