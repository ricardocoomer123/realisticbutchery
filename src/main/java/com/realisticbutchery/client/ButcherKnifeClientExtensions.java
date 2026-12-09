package com.realisticbutchery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class ButcherKnifeClientExtensions implements IClientItemExtensions {
    @Override
    public boolean applyForgeHandTransform(
            PoseStack poseStack,
            LocalPlayer player,
            HumanoidArm arm,
            ItemStack itemInHand,
            float partialTick,
            float equipProcess,
            float swingProcess
    ) {
        return ClientButcheryGestureController.applyKnifeHandRenderTransform(
                poseStack,
                player,
                arm,
                partialTick,
                equipProcess
        );
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
        float progress = ClientKnifeAnimationState.getChopProgress(
                entityLiving.getId(),
                hand == InteractionHand.MAIN_HAND,
                0.0F
        );
        if (progress >= 0.0F && progress < 0.20F) {
            return HumanoidModel.ArmPose.THROW_SPEAR;
        }
        if (progress >= 0.20F && progress < 0.65F) {
            return HumanoidModel.ArmPose.BLOCK;
        }
        return HumanoidModel.ArmPose.ITEM;
    }
}
