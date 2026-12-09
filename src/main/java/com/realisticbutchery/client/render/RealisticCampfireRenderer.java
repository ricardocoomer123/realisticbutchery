package com.realisticbutchery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.registry.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.CampfireRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class RealisticCampfireRenderer implements BlockEntityRenderer<CampfireBlockEntity> {
    private static final float PIXEL = 1.0F / 16.0F;

    private static final ResourceLocation TEX_RAW =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/entity/chicken_skin_raw.png");
    private static final ResourceLocation TEX_SEARING =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/entity/chicken_skin_searing.png");
    private static final ResourceLocation TEX_ROASTED =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/entity/chicken_skin_roasted.png");
    private static final ResourceLocation TEX_LEG =
            ResourceLocation.fromNamespaceAndPath(RealisticButcheryMod.MOD_ID, "textures/entity/chicken_leg.png");

    private static final DustParticleOptions GREASE_SIZZLE =
            new DustParticleOptions(new Vector3f(0.95F, 0.72F, 0.18F), 0.55F);

    private static final class SlotTracker {
        Item item;
        long startTick;
        long lastParticleTick = -1L;
    }

    private final ItemRenderer itemRenderer;
    private final Map<Long, SlotTracker[]> trackers = new HashMap<>();
    private long lastPruneTick = -1L;

    public RealisticCampfireRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(
            CampfireBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Level level = be.getLevel();
        Direction facing = be.getBlockState().getValue(CampfireBlock.FACING);
        boolean lit = be.getBlockState().hasProperty(CampfireBlock.LIT) && be.getBlockState().getValue(CampfireBlock.LIT);
        NonNullList<ItemStack> items = be.getItems();
        int seed = (int) be.getBlockPos().asLong();

        if (level != null && level.getGameTime() - lastPruneTick > 200L) {
            pruneTrackers(level.getGameTime());
        }

        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) {
                clearSlotTracker(be.getBlockPos().asLong(), slot);
                continue;
            }

            if (isRealisticChickenCut(stack)) {
                renderSizzlingChicken(be, level, slot, stack, facing, lit, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
            } else {
                // Identical to vanilla CampfireRenderer for all non-mod items
                poseStack.pushPose();
                poseStack.translate(0.5F, 0.44921875F, 0.5F);
                Direction slotDir = Direction.from2DDataValue((slot + facing.get2DDataValue()) % 4);
                poseStack.mulPose(Axis.YP.rotationDegrees(-slotDir.toYRot()));
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                poseStack.translate(-0.3125F, -0.3125F, 0.0F);
                poseStack.scale(0.375F, 0.375F, 0.375F);
                this.itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, bufferSource, level, seed + slot);
                poseStack.popPose();
            }
        }
    }

    private static boolean isRealisticChickenCut(ItemStack stack) {
        return stack.is(ModItems.RAW_CHICKEN_WING.get())
                || stack.is(ModItems.RAW_CHICKEN_LEG.get())
                || stack.is(ModItems.RAW_CHICKEN_BREAST.get())
                || stack.is(ModItems.PLUCKED_CHICKEN.get());
    }

    private void renderSizzlingChicken(
            CampfireBlockEntity be,
            Level level,
            int slot,
            ItemStack stack,
            Direction facing,
            boolean lit,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        long gameTime = level != null ? level.getGameTime() : 0L;
        SlotTracker tracker = getOrCreateTracker(be.getBlockPos().asLong(), slot, stack.getItem(), gameTime);

        float cookDuration = stack.is(ModItems.PLUCKED_CHICKEN.get()) ? 400.0F : 300.0F;
        float progress = lit && level != null
                ? Mth.clamp(((float) (gameTime - tracker.startTick) + partialTick) / cookDuration, 0.0F, 1.0F)
                : 0.0F;

        Direction slotDir = Direction.from2DDataValue((slot + facing.get2DDataValue()) % 4);
        float time = (float) gameTime + partialTick;

        // Gentle heat-bobbing + sizzle tilt when campfire is lit
        float bobY = lit ? Mth.sin(time * 0.36F + slot * 1.57F) * 0.014F : 0.0F;
        float sizzleTiltX = lit ? Mth.cos(time * 0.48F + slot * 2.1F) * 2.8F : 0.0F;
        float sizzleTiltZ = lit ? Mth.sin(time * 0.42F + slot * 1.1F) * 2.2F : 0.0F;

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.44921875F + bobY, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-slotDir.toYRot()));
        poseStack.translate(-0.28F, 0.0F, -0.28F);
        poseStack.mulPose(Axis.XP.rotationDegrees(sizzleTiltX));
        poseStack.mulPose(Axis.ZP.rotationDegrees(sizzleTiltZ));

        ResourceLocation tex;
        float r, g, b;
        if (progress < 0.38F) {
            float u = progress / 0.38F;
            tex = TEX_RAW;
            r = Mth.lerp(u, 1.0F, 0.98F);
            g = Mth.lerp(u, 1.0F, 0.87F);
            b = Mth.lerp(u, 1.0F, 0.76F);
        } else if (progress < 0.78F) {
            float u = (progress - 0.38F) / 0.40F;
            tex = TEX_SEARING;
            r = Mth.lerp(u, 1.04F, 0.95F);
            g = Mth.lerp(u, 0.96F, 0.80F);
            b = Mth.lerp(u, 0.86F, 0.65F);
        } else {
            float u = (progress - 0.78F) / 0.22F;
            tex = TEX_ROASTED;
            r = Mth.lerp(u, 1.02F, 0.98F);
            g = Mth.lerp(u, 0.96F, 0.92F);
            b = Mth.lerp(u, 0.90F, 0.86F);
        }

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(tex));

        if (stack.is(ModItems.PLUCKED_CHICKEN.get())) {
            // Miniature trussed whole roast chicken on the campfire grate
            poseStack.scale(0.68F, 0.68F, 0.68F);
            CuboidRenderer.renderTintedBox(poseStack, consumer, -2.8F, 0.0F, -3.2F, 2.8F, 3.6F, 3.2F, r, g, b, 1.0F, packedLight, packedOverlay);
            CuboidRenderer.renderTintedBox(poseStack, consumer, -3.7F, 0.5F, -1.8F, -2.8F, 2.6F, 1.6F, r, g, b, 1.0F, packedLight, packedOverlay);
            CuboidRenderer.renderTintedBox(poseStack, consumer, 2.8F, 0.5F, -1.8F, 3.7F, 2.6F, 1.6F, r, g, b, 1.0F, packedLight, packedOverlay);
            CuboidRenderer.renderTintedBox(poseStack, consumer, -2.4F, 0.6F, -4.4F, -1.0F, 2.4F, -2.6F, r, g, b, 1.0F, packedLight, packedOverlay);
            CuboidRenderer.renderTintedBox(poseStack, consumer, 1.0F, 0.6F, -4.4F, 2.4F, 2.4F, -2.6F, r, g, b, 1.0F, packedLight, packedOverlay);
        } else if (stack.is(ModItems.RAW_CHICKEN_LEG.get())) {
            CuboidRenderer.renderTintedBox(poseStack, consumer, -1.5F, 0.0F, -1.4F, 1.5F, 2.0F, 1.8F, r, g, b, 1.0F, packedLight, packedOverlay);
            VertexConsumer boneConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_LEG));
            CuboidRenderer.renderTintedBox(poseStack, boneConsumer, -0.5F, 0.4F, -3.2F, 0.5F, 1.2F, -1.4F, 1.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        } else if (stack.is(ModItems.RAW_CHICKEN_WING.get())) {
            CuboidRenderer.renderTintedBox(poseStack, consumer, -2.0F, 0.0F, -1.3F, 1.6F, 1.3F, 1.3F, r, g, b, 1.0F, packedLight, packedOverlay);
            CuboidRenderer.renderTintedBox(poseStack, consumer, 0.5F, 0.1F, -2.2F, 2.3F, 1.1F, -0.2F, r, g, b, 1.0F, packedLight, packedOverlay);
        } else {
            // Raw chicken breast fillet
            CuboidRenderer.renderTintedBox(poseStack, consumer, -2.1F, 0.0F, -2.6F, 2.1F, 1.8F, 2.6F, r, g, b, 1.0F, packedLight, packedOverlay);
        }

        poseStack.popPose();

        // Rate-limited sizzling grease & smoke particles once per game tick
        if (lit && level != null && tracker.lastParticleTick != gameTime) {
            tracker.lastParticleTick = gameTime;
            int l = facing.get2DDataValue();
            Direction pDir = Direction.from2DDataValue(Math.floorMod(slot + l, 4));
            double px = be.getBlockPos().getX() + 0.5D - pDir.getStepX() * 0.3125D + pDir.getClockWise().getStepX() * 0.3125D;
            double py = be.getBlockPos().getY() + 0.52D;
            double pz = be.getBlockPos().getZ() + 0.5D - pDir.getStepZ() * 0.3125D + pDir.getClockWise().getStepZ() * 0.3125D;

            if (level.random.nextFloat() < 0.18F) {
                level.addParticle(
                        GREASE_SIZZLE,
                        px + (level.random.nextDouble() - 0.5D) * 0.12D,
                        py,
                        pz + (level.random.nextDouble() - 0.5D) * 0.12D,
                        (level.random.nextDouble() - 0.5D) * 0.02D,
                        0.04D,
                        (level.random.nextDouble() - 0.5D) * 0.02D
                );
            }
            if (level.random.nextFloat() < 0.24F) {
                level.addParticle(
                        ParticleTypes.SMOKE,
                        px + (level.random.nextDouble() - 0.5D) * 0.10D,
                        py + 0.04D,
                        pz + (level.random.nextDouble() - 0.5D) * 0.10D,
                        0.0D,
                        0.022D,
                        0.0D
                );
            }
            if (progress > 0.70F && level.random.nextFloat() < 0.07F) {
                level.addParticle(ParticleTypes.SMALL_FLAME, px, py - 0.05D, pz, 0.0D, 0.01D, 0.0D);
            }
        }
    }

    private SlotTracker getOrCreateTracker(long posKey, int slot, Item item, long gameTime) {
        SlotTracker[] arr = trackers.computeIfAbsent(posKey, k -> new SlotTracker[4]);
        SlotTracker tracker = arr[slot];
        if (tracker == null || tracker.item != item) {
            tracker = new SlotTracker();
            tracker.item = item;
            tracker.startTick = gameTime;
            arr[slot] = tracker;
        }
        return tracker;
    }

    private void clearSlotTracker(long posKey, int slot) {
        SlotTracker[] arr = trackers.get(posKey);
        if (arr != null) {
            arr[slot] = null;
        }
    }

    private void pruneTrackers(long gameTime) {
        lastPruneTick = gameTime;
        Iterator<Map.Entry<Long, SlotTracker[]>> it = trackers.entrySet().iterator();
        while (it.hasNext()) {
            SlotTracker[] arr = it.next().getValue();
            boolean anyActive = false;
            for (SlotTracker tracker : arr) {
                if (tracker != null && gameTime - tracker.startTick < 2400L) {
                    anyActive = true;
                    break;
                }
            }
            if (!anyActive) {
                it.remove();
            }
        }
    }
}
