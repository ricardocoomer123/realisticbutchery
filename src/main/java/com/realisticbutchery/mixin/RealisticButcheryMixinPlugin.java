package com.realisticbutchery.mixin;

import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Conditionally applies optional Sable / Sable Ragdoll client mixins only when both
 * {@code sable} and {@code sable_player_ragdoll} are loaded.
 */
public final class RealisticButcheryMixinPlugin implements IMixinConfigPlugin {
    private static final String SABLE_MIXIN_PREFIX = "com.realisticbutchery.mixin.sable.";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.startsWith(SABLE_MIXIN_PREFIX)) {
            return FMLLoader.getLoadingModList().getModFileById("sable") != null
                    && FMLLoader.getLoadingModList().getModFileById("sable_player_ragdoll") != null;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
