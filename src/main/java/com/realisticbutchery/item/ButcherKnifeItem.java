package com.realisticbutchery.item;

import com.realisticbutchery.client.render.ButcherKnifeGeoRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class ButcherKnifeItem extends SwordItem implements GeoItem {
    public static final String CONTROLLER_NAME = "knife_controller";
    public static final String CHOP_ANIM_NAME = "cleaver_followthrough";
    private static final String TAG_BLOOD_LEVEL = "BloodLevel";

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("anim.idle");
    private static final RawAnimation CHOP_ANIM = RawAnimation.begin().thenPlay("anim.cleaver_followthrough");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ButcherKnifeItem(Tier tier, Properties properties) {
        super(tier, properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public static float getBloodiness(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0F;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return 0.0F;
        }
        CompoundTag tag = data.copyTag();
        return tag.contains(TAG_BLOOD_LEVEL) ? Mth.clamp(tag.getFloat(TAG_BLOOD_LEVEL), 0.0F, 1.0F) : 0.0F;
    }

    public static void addBloodiness(ItemStack stack, float amount) {
        if (stack.isEmpty()) {
            return;
        }
        float next = Mth.clamp(getBloodiness(stack) + amount, 0.0F, 1.0F);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putFloat(TAG_BLOOD_LEVEL, next));
    }

    public static void cleanBloodiness(ItemStack stack) {
        if (stack.isEmpty() || getBloodiness(stack) <= 0.0F) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putFloat(TAG_BLOOD_LEVEL, 0.0F));
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private ButcherKnifeGeoRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new ButcherKnifeGeoRenderer();
                }
                return this.renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, CONTROLLER_NAME, 1, state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim(CHOP_ANIM_NAME, CHOP_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide && getBloodiness(stack) > 0.0F && entity.isInWaterOrRain()) {
            cleanBloodiness(stack);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.25F, 1.40F);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (getBloodiness(stack) > 0.0F) {
            BlockHitResult fluidHit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            if (fluidHit.getType() == HitResult.Type.BLOCK
                    && level.getFluidState(fluidHit.getBlockPos()).is(FluidTags.WATER)) {
                if (!level.isClientSide) {
                    cleanBloodiness(stack);
                    level.playSound(null, fluidHit.getBlockPos(),
                            SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.55F, 1.30F);
                    if (level instanceof ServerLevel serverLevel) {
                        var hitLoc = fluidHit.getLocation();
                        serverLevel.sendParticles(ParticleTypes.SPLASH, hitLoc.x, hitLoc.y + 0.05D, hitLoc.z,
                                8, 0.12D, 0.06D, 0.12D, 0.04D);
                    }
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    cleanBloodiness(stack);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.WOOL_STEP, SoundSource.PLAYERS, 0.45F, 1.25F);
                }
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    public void triggerChopAnimation(ServerLevel serverLevel, Player player, ItemStack stack) {
        long instanceId = GeoItem.getOrAssignId(stack, serverLevel);
        triggerAnim(player, instanceId, CONTROLLER_NAME, CHOP_ANIM_NAME);
    }
}
