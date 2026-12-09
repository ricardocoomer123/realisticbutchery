package com.realisticbutchery.network;

import com.realisticbutchery.butchery.ButcheryWeapons;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import com.realisticbutchery.client.ClientPayloadHandler;
import com.realisticbutchery.compat.sable.SableRagdollCompat;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetworking {
    private ModNetworking() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToClient(
                KnifeChopPayload.TYPE,
                KnifeChopPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        ClientPayloadHandler.handleKnifeChop(
                                payload.playerEntityId(),
                                payload.carcassEntityId(),
                                payload.mainHand(),
                                payload.partOrdinal(),
                                payload.swipeAngleRad(),
                                payload.isGestureSwipe()
                        )
                )
        );

        registrar.playToClient(
                TurnCarcassPayload.TYPE,
                TurnCarcassPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        ClientPayloadHandler.handleCarcassTurn(
                                payload.playerEntityId(),
                                payload.carcassEntityId(),
                                payload.axisLocalX(),
                                payload.axisLocalZ(),
                                payload.fromFlipped(),
                                payload.fromTurnYawDeg(),
                                payload.toFlipped(),
                                payload.toTurnYawDeg()
                        )
                )
        );

        registrar.playToServer(
                SeverLimbPayload.TYPE,
                SeverLimbPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    if (!(player.level().getEntity(payload.carcassEntityId()) instanceof AbstractCarcassEntity carcass)) {
                        return;
                    }
                    if (!carcass.isReadyForButchery()) {
                        return;
                    }
                    PartSpec part = carcass.getSpecies().getPart(payload.partOrdinal());
                    if (part == null) {
                        return;
                    }
                    double maxReach = 6.0D + Math.max(0.0D, (carcass.getVisualTotalScale() - 1.0F) * 2.5D);
                    if (player.getEyePosition().distanceToSqr(
                            carcass.getX(),
                            carcass.getY() + carcass.getSpecies().topSurfaceHeight * carcass.getVisualTotalScale() * 0.5D,
                            carcass.getZ()) > maxReach * maxReach) {
                        return;
                    }
                    InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                    ItemStack stack = player.getItemInHand(hand);
                    if (!ButcheryWeapons.isSharpWeapon(stack)) {
                        return;
                    }
                    float angle = Float.isFinite(payload.swipeAngleRad()) ? payload.swipeAngleRad() : part.defaultSwipeAngleRad;
                    carcass.severPart(player, hand, stack, part, angle, payload.isGestureSwipe());
                })
        );

        registrar.playToServer(
                PluckTuftPayload.TYPE,
                PluckTuftPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    if (!(player.level().getEntity(payload.carcassEntityId()) instanceof AbstractCarcassEntity carcass)) {
                        return;
                    }
                    if (!carcass.isReadyForButchery()) {
                        return;
                    }
                    PrepZoneSpec zone = carcass.getSpecies().getPrepZone(payload.tuftOrdinal());
                    if (zone == null) {
                        return;
                    }
                    double maxReach = 6.0D + Math.max(0.0D, (carcass.getVisualTotalScale() - 1.0F) * 2.5D);
                    if (player.getEyePosition().distanceToSqr(
                            carcass.getX(),
                            carcass.getY() + carcass.getSpecies().topSurfaceHeight * carcass.getVisualTotalScale() * 0.5D,
                            carcass.getZ()) > maxReach * maxReach) {
                        return;
                    }
                    InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                    ItemStack held = player.getItemInHand(hand);
                    CarcassSpecies.PrepType prepType = carcass.getSpecies().prepType;
                    boolean validShears = (prepType == CarcassSpecies.PrepType.WOOL
                            || prepType == CarcassSpecies.PrepType.MUSHROOMS
                            || prepType == CarcassSpecies.PrepType.PUMPKIN)
                            && held.getItem() instanceof ShearsItem;
                    boolean validKnifePrep = (prepType == CarcassSpecies.PrepType.HIDE
                            || prepType == CarcassSpecies.PrepType.SHELL)
                            && ButcheryWeapons.isSharpWeapon(held);
                    if (!held.isEmpty() && !validShears && !validKnifePrep) {
                        return;
                    }
                    float precision = Float.isFinite(payload.precisionScore())
                            ? Math.max(0.0F, Math.min(1.0F, payload.precisionScore()))
                            : 0.75F;
                    carcass.removePrepZone(player, hand, held, zone, precision);
                })
        );

        registrar.playToServer(
                RequestTurnCarcassPayload.TYPE,
                RequestTurnCarcassPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    if (!(player.level().getEntity(payload.carcassEntityId()) instanceof AbstractCarcassEntity carcass)) {
                        return;
                    }
                    if (!carcass.isReadyForButchery() || !player.getMainHandItem().isEmpty()) {
                        return;
                    }
                    double maxReach = 6.0D + Math.max(0.0D, (carcass.getVisualTotalScale() - 1.0F) * 2.5D);
                    if (player.getEyePosition().distanceToSqr(
                            carcass.getX(),
                            carcass.getY() + carcass.getSpecies().topSurfaceHeight * carcass.getVisualTotalScale() * 0.5D,
                            carcass.getZ()) > maxReach * maxReach) {
                        return;
                    }
                    carcass.turnOver(player, payload.axisLocalX(), payload.axisLocalZ());
                })
        );

        registrar.playToServer(
                CuttingBloodPayload.TYPE,
                CuttingBloodPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)) {
                        return;
                    }
                    if (!(player.level().getEntity(payload.carcassEntityId()) instanceof AbstractCarcassEntity carcass)) {
                        return;
                    }
                    if (!carcass.isReadyForButchery() || !carcass.isPrepared()) {
                        return;
                    }
                    PartSpec part = carcass.getSpecies().getPart(payload.partOrdinal());
                    if (part == null) {
                        return;
                    }
                    double maxReach = 6.0D + Math.max(0.0D, (carcass.getVisualTotalScale() - 1.0F) * 2.5D);
                    if (player.getEyePosition().distanceToSqr(
                            carcass.getX(),
                            carcass.getY() + carcass.getSpecies().topSurfaceHeight * carcass.getVisualTotalScale() * 0.5D,
                            carcass.getZ()) > maxReach * maxReach) {
                        return;
                    }
                    if (!ButcheryWeapons.isSharpWeapon(player.getMainHandItem())) {
                        return;
                    }
                    float progress = Float.isFinite(payload.cutProgress())
                            ? Math.max(0.0F, Math.min(1.0F, payload.cutProgress()))
                            : 0.5F;
                    carcass.onActiveCuttingTick(player, part, progress);
                })
        );

        registrar.playToClient(
                SableRagdollSyncPayload.TYPE,
                SableRagdollSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientPayloadHandler.handleSableRagdollSync(payload))
        );

        registrar.playToServer(
                SableRagdollSkinZonePayload.TYPE,
                SableRagdollSkinZonePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        SableRagdollCompat.handleSkinZone(player, payload);
                    }
                })
        );

        registrar.playToServer(
                SableRagdollSeverPartPayload.TYPE,
                SableRagdollSeverPartPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        SableRagdollCompat.handleSeverPart(player, payload);
                    }
                })
        );

        registrar.playToServer(
                SableRagdollCutBloodPayload.TYPE,
                SableRagdollCutBloodPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        SableRagdollCompat.handleCutBlood(player, payload);
                    }
                })
        );

        registrar.playToServer(
                SableRagdollPushPayload.TYPE,
                SableRagdollPushPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        SableRagdollCompat.handlePush(player, payload);
                    }
                })
        );
    }
}
