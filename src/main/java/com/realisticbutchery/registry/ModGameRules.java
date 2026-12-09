package com.realisticbutchery.registry;

import net.minecraft.world.level.GameRules;

/**
 * Custom server/world game rules for Realistic Butchery.
 */
public final class ModGameRules {
    public static final GameRules.Key<GameRules.BooleanValue> DO_BRUTAL_KILLS = GameRules.register(
            "doBrutalkills",
            GameRules.Category.MOBS,
            GameRules.BooleanValue.create(true)
    );

    private ModGameRules() {
    }

    public static void init() {
        // Trigger static initialization during mod construction
    }
}
