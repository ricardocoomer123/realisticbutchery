package com.realisticbutchery.event;

import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.ButcheryWeapons;
import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.DeathChoreography;
import com.realisticbutchery.butchery.MobCarcassCatalog;
import com.realisticbutchery.compat.sable.SableRagdollCompat;
import com.realisticbutchery.entity.AbstractCarcassEntity;
import com.realisticbutchery.entity.UniversalCarcassEntity;
import com.realisticbutchery.particle.BloodParticleOptions;
import com.realisticbutchery.registry.ModEntities;
import com.realisticbutchery.registry.ModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = RealisticButcheryMod.MOD_ID)
public final class ModGameEvents {
    private static final Set<UUID> SPAWNED_DRAGON_CARCASSES = new HashSet<>();
    private static final Method DROP_EQUIPMENT_METHOD = findLivingMethod("dropEquipment");
    private static final Method GET_DEATH_SOUND_METHOD = findLivingMethod("getDeathSound");

    private ModGameEvents() {
    }

    private static Method findLivingMethod(String name) {
        try {
            Method m = LivingEntity.class.getDeclaredMethod(name);
            m.setAccessible(true);
            return m;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!MobCarcassCatalog.isSupported(entity) || !(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!serverLevel.getGameRules().getBoolean(ModGameRules.DO_BRUTAL_KILLS)) {
            return;
        }

        // Let vanilla handle Ender Dragon's EndDragonFight portal/egg/XP finale; carcass spawns on finish
        if (entity instanceof EnderDragon) {
            return;
        }

        // Let Large/Medium Slimes and Magma Cubes split normally; spawn carcass on final small stage
        if (entity instanceof Slime slime && slime.getSize() > 1) {
            return;
        }

        CarcassSpecies species = MobCarcassCatalog.getForEntity(entity);
        if (species == null) {
            return;
        }

        Vec3 pos = entity.position();
        float yRot = entity.yBodyRot;
        Vec3 motion = entity.getDeltaMovement();
        boolean onFire = entity.isOnFire() || entity.getRemainingFireTicks() > 0;

        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity le ? le : null;
        boolean sharpKill = attacker != null && ButcheryWeapons.isSharpWeapon(attacker.getMainHandItem());
        int lootingLevel = 0;
        if (attacker != null) {
            try {
                lootingLevel = EnchantmentHelper.getEnchantmentLevel(
                        serverLevel.registryAccess().holderOrThrow(Enchantments.LOOTING), attacker);
            } catch (RuntimeException ignored) {
                lootingLevel = 0;
            }
        }

        // Capture normalized horizontal impact direction away from the killing blow
        double hitX = 0.0D;
        double hitZ = 0.0D;
        if (event.getSource().getEntity() instanceof Entity sourceEnt) {
            hitX = pos.x - sourceEnt.getX();
            hitZ = pos.z - sourceEnt.getZ();
        }
        if (Math.hypot(hitX, hitZ) < 1.0E-4D) {
            hitX = motion.x;
            hitZ = motion.z;
        }
        if (Math.hypot(hitX, hitZ) < 1.0E-4D) {
            double randAng = serverLevel.random.nextDouble() * Math.PI * 2.0D;
            hitX = Math.cos(randAng);
            hitZ = Math.sin(randAng);
        }
        double hitLen = Math.hypot(hitX, hitZ);
        double nHitX = hitX / hitLen;
        double nHitZ = hitZ / hitLen;

        // Convert world blow direction to carcass-local (lx, lz)
        double yawRad = Math.toRadians(yRot);
        double cos = Math.cos(yawRad);
        double sin = Math.sin(yawRad);
        float hitLocalX = (float) (-nHitX * cos - nHitZ * sin);
        float hitLocalZ = (float) (nHitX * sin - nHitZ * cos);

        int fallSide = Math.abs(hitLocalX) > 0.12F
                ? (hitLocalX >= 0.0F ? 1 : -1)
                : (serverLevel.random.nextBoolean() ? 1 : -1);
        float impactSpeed = Mth.clamp((float) (Math.hypot(motion.x, motion.z) * 3.2D + (sharpKill ? 0.25D : 0.0D)),
                0.05F, 1.45F);

        int hitZone;
        double mobH = Math.max(0.4D, entity.getBbHeight());
        double hitY = pos.y + mobH * 0.45D;
        if (event.getSource().getDirectEntity() instanceof Projectile proj) {
            hitY = proj.getY();
        } else if (attacker != null) {
            Vec3 eye = attacker.getEyePosition(1.0F);
            Vec3 look = attacker.getLookAngle();
            double dist = Math.hypot(pos.x - eye.x, pos.z - eye.z);
            hitY = eye.y + look.y * dist;
        }
        if (hitY >= pos.y + mobH * 0.65D) {
            hitZone = AbstractCarcassEntity.HIT_ZONE_HEAD;
        } else if (hitLocalZ > 0.55F) {
            hitZone = AbstractCarcassEntity.HIT_ZONE_FRONT;
        } else if (hitLocalZ < -0.55F) {
            hitZone = AbstractCarcassEntity.HIT_ZONE_REAR;
        } else {
            hitZone = AbstractCarcassEntity.HIT_ZONE_FLANK;
        }

        float initialBlood = sharpKill ? 0.22F : 0.06F;

        // If Sable + Sable Ragdolls are installed, trigger a physical Sable ragdoll reaction
        // on death and hand off to a settled RealisticButchery carcass once it lands.
        if (SableRagdollCompat.isAvailable()) {
            DyeColor woolColor = (entity instanceof Sheep sheep) ? sheep.getColor() : DyeColor.WHITE;
            boolean sheared = (entity instanceof Sheep sheep) && sheep.isSheared();
            ResourceLocation variantTex = MobCarcassCatalog.resolveVariantTexture(entity, species);
            String variantGeo = MobCarcassCatalog.resolveVariantGeoOverride(entity);
            int tint = MobCarcassCatalog.resolveTintColor(entity);
            float extraScale = entity.getScale();
            if (entity instanceof Phantom phantom) {
                extraScale *= (1.0F + 0.15F * phantom.getPhantomSize());
            }
            ResourceLocation villagerType = null;
            ResourceLocation villagerProfession = null;
            int villagerLevel = 1;
            if (entity instanceof VillagerDataHolder holder) {
                VillagerData vd = holder.getVillagerData();
                villagerType = BuiltInRegistries.VILLAGER_TYPE.getKey(vd.getType());
                villagerProfession = BuiltInRegistries.VILLAGER_PROFESSION.getKey(vd.getProfession());
                villagerLevel = Mth.clamp(vd.getLevel(), 1, 5);
            }
            if (SableRagdollCompat.tryStartDeathRagdoll(
                    serverLevel, entity, event.getSource(), species,
                    variantTex, variantGeo, tint, extraScale,
                    entity.isBaby(), onFire, woolColor, sheared,
                    villagerType, villagerProfession, villagerLevel, lootingLevel,
                    initialBlood, fallSide, impactSpeed, hitLocalX, hitLocalZ, hitZone)) {
                dropPreservedGear(entity, serverLevel, pos);
                emitDeathFeedbackAndXp(entity, species, serverLevel, pos, onFire, attacker, sharpKill);
                return;
            }
        }

        // Preserve worn armor, held gear, chest contents, and saddles immediately
        dropPreservedGear(entity, serverLevel, pos);

        AbstractCarcassEntity carcass = createCarcassForMob(entity, species, serverLevel, lootingLevel);
        if (carcass != null) {
            boolean isBaby = entity.isBaby();
            carcass.setBabyCarcass(isBaby);
            carcass.moveTo(pos.x, pos.y, pos.z, yRot, 0.0F);
            carcass.setSinged(onFire);

            boolean isFireOrExplosion = onFire
                    || event.getSource().is(DamageTypeTags.IS_EXPLOSION)
                    || event.getSource().is(DamageTypeTags.IS_FIRE);
            boolean isProjectile = event.getSource().is(DamageTypeTags.IS_PROJECTILE);
            boolean isCrit = impactSpeed > 0.65F || (attacker != null && !attacker.onGround() && attacker.getDeltaMovement().y < -0.05D);

            DeathChoreography choreo = DeathChoreography.selectContextual(
                    serverLevel.random, impactSpeed, hitZone, isFireOrExplosion, isProjectile, isCrit);

            int deathSeed = serverLevel.random.nextInt();
            if (deathSeed == 0) {
                deathSeed = 1;
            }

            carcass.initProceduralDeath(
                    deathSeed,
                    fallSide,
                    impactSpeed,
                    choreo.index,
                    initialBlood,
                    hitLocalX,
                    hitLocalZ,
                    hitZone
            );

            // Knockback hop & arc matched to selected keyframe choreography
            double mass = species.massScale * (isBaby ? 0.58D : 1.0D);
            double horiz = Mth.clamp((0.18D + Math.hypot(motion.x, motion.z) * 0.35D) / Math.pow(mass, 0.30D), 0.14D, 0.28D)
                    * choreo.horizVelMult;
            double hopY = Mth.clamp(0.25D / Math.pow(mass, 0.22D), 0.14D, 0.29D) * choreo.hopYMult;
            carcass.setDeltaMovement(nHitX * horiz, hopY, nHitZ * horiz);
            serverLevel.addFreshEntity(carcass);
        }

        emitDeathFeedbackAndXp(entity, species, serverLevel, pos, onFire, attacker, sharpKill);

        // Discard immediately and cancel vanilla death animation so no duplicate red mob renders
        entity.discard();
        event.setCanceled(true);
    }

    private static void emitDeathFeedbackAndXp(
            LivingEntity entity,
            CarcassSpecies species,
            ServerLevel serverLevel,
            Vec3 pos,
            boolean onFire,
            LivingEntity attacker,
            boolean sharpKill
    ) {
        if (onFire) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + 0.35D, pos.z, 12, 0.22D, 0.14D, 0.22D, 0.02D);
            serverLevel.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.25D, pos.z, 5, 0.16D, 0.09D, 0.16D, 0.01D);
        }

        SoundEvent deathSound = resolveMobDeathSound(entity, species);
        float deathPitch = (entity.isBaby() ? 1.35F : 0.85F) + serverLevel.random.nextFloat() * 0.30F;
        serverLevel.playSound(null, pos.x, pos.y, pos.z, deathSound, SoundSource.NEUTRAL, 1.0F, deathPitch);

        if (sharpKill && species.tissueType.hasBloodPool) {
            double sx = pos.x - attacker.getX();
            double sz = pos.z - attacker.getZ();
            double sLen = Math.hypot(sx, sz);
            double sHitX = sLen > 1.0E-4D ? (sx / sLen) : 0.0D;
            double sHitZ = sLen > 1.0E-4D ? (sz / sLen) : 0.0D;
            BloodParticleOptions killDroplet = BloodParticleOptions.forTissue(species.tissueType, 1.00F, true);
            BloodParticleOptions killMist = BloodParticleOptions.mistForTissue(species.tissueType, 0.90F);
            for (int i = 0; i < 10; i++) {
                double spd = 0.12D + serverLevel.random.nextDouble() * 0.14D;
                serverLevel.sendParticles(killDroplet,
                        pos.x + (serverLevel.random.nextDouble() - 0.5D) * 0.20D,
                        pos.y + 0.35D,
                        pos.z + (serverLevel.random.nextDouble() - 0.5D) * 0.20D,
                        0,
                        sHitX * spd + (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                        0.12D + serverLevel.random.nextDouble() * 0.12D,
                        sHitZ * spd + (serverLevel.random.nextDouble() - 0.5D) * 0.08D,
                        1.0D);
            }
            serverLevel.sendParticles(killMist, pos.x, pos.y + 0.32D, pos.z,
                    3, 0.14D, 0.08D, 0.14D, 0.04D);
            serverLevel.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35F, 1.20F);
        }

        if (attacker instanceof Player || entity.shouldDropExperience()) {
            int xp = entity.getExperienceReward(serverLevel, attacker);
            if (xp > 0) {
                ExperienceOrb.award(serverLevel, pos, xp);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            SableRagdollCompat.tickLevel(serverLevel);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel serverLevel
                && SableRagdollCompat.onRightClickBlock(serverLevel, event.getPos(), event.getEntity())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            SableRagdollCompat.clearLevel(serverLevel);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SableRagdollCompat.clearAll();
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof EnderDragon dragon)
                || !(event.getLevel() instanceof ServerLevel serverLevel)
                || !dragon.isDeadOrDying()) {
            return;
        }
        if (!serverLevel.getGameRules().getBoolean(ModGameRules.DO_BRUTAL_KILLS)) {
            return;
        }
        if (!SPAWNED_DRAGON_CARCASSES.add(dragon.getUUID())) {
            return;
        }
        if (SPAWNED_DRAGON_CARCASSES.size() > 64) {
            SPAWNED_DRAGON_CARCASSES.clear();
        }
        CarcassSpecies dragonSpec = MobCarcassCatalog.getForEntity(dragon);
        if (dragonSpec == null) {
            return;
        }
        UniversalCarcassEntity carcass = ModEntities.UNIVERSAL_CARCASS.get().create(serverLevel);
        if (carcass == null) {
            return;
        }
        BlockPos surfacePos = serverLevel.getHeightmapPos(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BlockPos.containing(dragon.getX(), dragon.getY(), dragon.getZ())
        );
        double spawnY = Math.max(surfacePos.getY(), 58.0D);
        int dragonSeed = serverLevel.random.nextInt() | 1;
        carcass.initSpecies(dragonSpec, dragonSpec.defaultTexture, 1.0F, 0xFFFFFFFF, 0);
        carcass.moveTo(dragon.getX(), spawnY, dragon.getZ(), dragon.getYRot(), 0.0F);
        DeathChoreography choreo = DeathChoreography.selectContextual(serverLevel.random, 0.5F, 0, false, false, false);
        carcass.initProceduralDeath(dragonSeed, 1, 0.35F, choreo.index, 0.25F, 1.0F, 0.0F, 0);
        serverLevel.addFreshEntity(carcass);
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel serverLevel) || !MobCarcassCatalog.isSupported(entity)) {
            return;
        }
        if (!serverLevel.getGameRules().getBoolean(ModGameRules.DO_BRUTAL_KILLS)) {
            return;
        }
        if (entity instanceof EnderDragon || (entity instanceof Slime slime && slime.getSize() > 1)) {
            return;
        }
        event.getDrops().clear();
        event.setCanceled(true);
    }

    private static AbstractCarcassEntity createCarcassForMob(
            LivingEntity entity,
            CarcassSpecies species,
            ServerLevel serverLevel,
            int lootingLevel
    ) {
        if (species == CarcassSpecies.CHICKEN && entity instanceof Chicken) {
            return ModEntities.CHICKEN_CARCASS.get().create(serverLevel);
        }
        if (species == CarcassSpecies.PIG && entity instanceof Pig) {
            return ModEntities.PIG_CARCASS.get().create(serverLevel);
        }
        if (species == CarcassSpecies.COW && entity instanceof Cow && !(entity instanceof MushroomCow)) {
            return ModEntities.COW_CARCASS.get().create(serverLevel);
        }
        if (species == CarcassSpecies.SHEEP && entity instanceof Sheep sheep) {
            AbstractCarcassEntity c = ModEntities.SHEEP_CARCASS.get().create(serverLevel);
            if (c != null) {
                c.setWoolColor(sheep.getColor());
                if (sheep.isSheared()) {
                    c.setPreparedState(true);
                }
            }
            return c;
        }

        UniversalCarcassEntity universal = ModEntities.UNIVERSAL_CARCASS.get().create(serverLevel);
        if (universal != null) {
            ResourceLocation tex = MobCarcassCatalog.resolveVariantTexture(entity, species);
            String variantGeo = MobCarcassCatalog.resolveVariantGeoOverride(entity);
            int tint = MobCarcassCatalog.resolveTintColor(entity);
            float extraScale = entity.getScale();
            if (entity instanceof net.minecraft.world.entity.monster.Phantom phantom) {
                extraScale *= (1.0F + 0.15F * phantom.getPhantomSize());
            }
            universal.initSpecies(species, tex, variantGeo, extraScale, tint, lootingLevel);
            if (entity instanceof VillagerDataHolder holder) {
                VillagerData vd = holder.getVillagerData();
                ResourceLocation typeKey = BuiltInRegistries.VILLAGER_TYPE.getKey(vd.getType());
                ResourceLocation profKey = BuiltInRegistries.VILLAGER_PROFESSION.getKey(vd.getProfession());
                universal.setVillagerProfile(typeKey, profKey, Mth.clamp(vd.getLevel(), 1, 5));
            }
        }
        return universal;
    }

    private static void dropPreservedGear(LivingEntity entity, ServerLevel serverLevel, Vec3 pos) {
        if (DROP_EQUIPMENT_METHOD != null) {
            try {
                DROP_EQUIPMENT_METHOD.invoke(entity);
            } catch (ReflectiveOperationException ignored) {
            }
        }
        if (entity instanceof Pig pig && pig.isSaddled()) {
            spawnDrop(serverLevel, pos, new ItemStack(Items.SADDLE));
        } else if (entity instanceof Saddleable saddleable && saddleable.isSaddled() && !(entity instanceof AbstractHorse)) {
            spawnDrop(serverLevel, pos, new ItemStack(Items.SADDLE));
        }
        if (entity instanceof AbstractHorse horse) {
            Container inv = horse.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.removeItemNoUpdate(i);
                if (!stack.isEmpty()) {
                    spawnDrop(serverLevel, pos, stack);
                }
            }
            if (horse instanceof AbstractChestedHorse chested && chested.hasChest()) {
                spawnDrop(serverLevel, pos, new ItemStack(Items.CHEST));
            }
        }
    }

    private static void spawnDrop(ServerLevel level, Vec3 pos, ItemStack stack) {
        ItemEntity drop = new ItemEntity(level, pos.x, pos.y + 0.3D, pos.z, stack);
        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
    }

    private static SoundEvent resolveMobDeathSound(LivingEntity entity, CarcassSpecies species) {
        if (GET_DEATH_SOUND_METHOD != null) {
            try {
                Object res = GET_DEATH_SOUND_METHOD.invoke(entity);
                if (res instanceof SoundEvent sound) {
                    return sound;
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return species.stepSound;
    }
}
