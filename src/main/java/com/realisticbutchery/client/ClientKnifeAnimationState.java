package com.realisticbutchery.client;

import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class ClientKnifeAnimationState {
    public static final float CHOP_DURATION_TICKS = 9.0F;

    public record ChopState(
            long startTick,
            int carcassEntityId,
            boolean mainHand,
            int partOrdinal,
            float swipeAngleRad,
            boolean gestureSwipe
    ) {
    }

    private static final Map<Integer, ChopState> ACTIVE_CHOPS = new HashMap<>();

    private ClientKnifeAnimationState() {
    }

    public static void triggerChop(
            int playerEntityId,
            int carcassEntityId,
            boolean mainHand,
            int partOrdinal,
            float swipeAngleRad,
            boolean gestureSwipe
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        ACTIVE_CHOPS.put(
                playerEntityId,
                new ChopState(mc.level.getGameTime(), carcassEntityId, mainHand, partOrdinal, swipeAngleRad, gestureSwipe)
        );
        ClientButcheryGestureController.spawnSlashTrail(carcassEntityId, partOrdinal, swipeAngleRad);
        if (mc.player != null && mc.player.getId() == playerEntityId) {
            ClientButcheryGestureController.triggerSeverImpact(gestureSwipe, swipeAngleRad);
        }
    }

    public static float getChopProgress(int entityId, boolean isMainHand, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return -1.0F;
        }
        ChopState state = ACTIVE_CHOPS.get(entityId);
        if (state == null || state.mainHand() != isMainHand) {
            return -1.0F;
        }
        float effectivePartial = ClientButcheryGestureController.isInHitstop() ? 0.0F : partialTick;
        float elapsed = (float) (mc.level.getGameTime() - state.startTick()) + effectivePartial;
        if (elapsed < 0.0F || elapsed >= CHOP_DURATION_TICKS) {
            return -1.0F;
        }
        return elapsed / CHOP_DURATION_TICKS;
    }

    public static ChopState getChopState(int entityId) {
        return ACTIVE_CHOPS.get(entityId);
    }

    public static void tick(long gameTime) {
        Iterator<Map.Entry<Integer, ChopState>> it = ACTIVE_CHOPS.entrySet().iterator();
        while (it.hasNext()) {
            if (gameTime - it.next().getValue().startTick() > 20L) {
                it.remove();
            }
        }
    }

    public static void reset() {
        ACTIVE_CHOPS.clear();
    }
}
