package com.realisticbutchery.client;

import com.realisticbutchery.client.compat.sable.SableClientCompat;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import com.realisticbutchery.network.SableRagdollSyncPayload;
import net.minecraft.client.Minecraft;

public final class ClientPayloadHandler {
    private ClientPayloadHandler() {
    }

    public static void handleSableRagdollSync(SableRagdollSyncPayload payload) {
        SableClientCompat.handleSync(payload);
    }

    public static void handleKnifeChop(
            int playerEntityId,
            int carcassEntityId,
            boolean mainHand,
            int partOrdinal,
            float swipeAngleRad,
            boolean gestureSwipe
    ) {
        ClientKnifeAnimationState.triggerChop(
                playerEntityId,
                carcassEntityId,
                mainHand,
                partOrdinal,
                swipeAngleRad,
                gestureSwipe
        );
    }

    public static void handleCarcassTurn(
            int playerEntityId,
            int carcassEntityId,
            float axisLocalX,
            float axisLocalZ,
            boolean fromFlipped,
            float fromTurnYawDeg,
            boolean toFlipped,
            float toTurnYawDeg
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(carcassEntityId) instanceof AbstractCarcassEntity carcass) {
            carcass.startClientTurnAnimation(axisLocalX, axisLocalZ, fromFlipped, fromTurnYawDeg, toFlipped, toTurnYawDeg);
        }
        ClientButcheryGestureController.triggerBodyTurn(playerEntityId, carcassEntityId, axisLocalX, axisLocalZ, false);
    }
}
