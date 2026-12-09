package com.realisticbutchery.entity;

import com.realisticbutchery.butchery.CarcassSpecies;
import com.realisticbutchery.butchery.MobCarcassCatalog;
import com.realisticbutchery.butchery.PartSpec;
import com.realisticbutchery.butchery.PrepZoneSpec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Data-driven physical ground carcass supporting all 78 remaining living mobs in Minecraft 1.21.1,
 * preserving exact variant textures, scaling, tissue palettes, preparation stages, and vanilla loot.
 */
public class UniversalCarcassEntity extends AbstractCarcassEntity {
    private static final EntityDataAccessor<String> DATA_SPECIES_ID =
            SynchedEntityData.defineId(UniversalCarcassEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_VARIANT_TEXTURE =
            SynchedEntityData.defineId(UniversalCarcassEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_EXTRA_SCALE =
            SynchedEntityData.defineId(UniversalCarcassEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TINT_COLOR =
            SynchedEntityData.defineId(UniversalCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_VARIANT_GEO =
            SynchedEntityData.defineId(UniversalCarcassEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_VILLAGER_PROFILE =
            SynchedEntityData.defineId(UniversalCarcassEntity.class, EntityDataSerializers.STRING);

    private int lootingLevel;

    public UniversalCarcassEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPECIES_ID, "zombie");
        builder.define(DATA_VARIANT_TEXTURE, "");
        builder.define(DATA_EXTRA_SCALE, 1.0F);
        builder.define(DATA_TINT_COLOR, 0xFFFFFFFF);
        builder.define(DATA_VARIANT_GEO, "");
        builder.define(DATA_VILLAGER_PROFILE, "");
    }

    public void initSpecies(
            CarcassSpecies species,
            ResourceLocation variantTexture,
            float extraScale,
            int tintArgb,
            int lootingLevel
    ) {
        initSpecies(species, variantTexture, "", extraScale, tintArgb, lootingLevel);
    }

    public void initSpecies(
            CarcassSpecies species,
            ResourceLocation variantTexture,
            String variantGeoId,
            float extraScale,
            int tintArgb,
            int lootingLevel
    ) {
        this.entityData.set(DATA_SPECIES_ID, species.id);
        this.entityData.set(DATA_VARIANT_TEXTURE, variantTexture != null ? variantTexture.toString() : "");
        this.entityData.set(DATA_VARIANT_GEO, variantGeoId != null ? variantGeoId : "");
        this.entityData.set(DATA_EXTRA_SCALE, Mth.clamp(extraScale, 0.25F, 8.0F));
        this.entityData.set(DATA_TINT_COLOR, tintArgb);
        this.lootingLevel = Math.max(0, lootingLevel);
        resetMasksForSpecies(species);
        this.refreshDimensions();
    }

    @Override
    public CarcassSpecies getSpecies() {
        if (this.entityData == null) {
            return MobCarcassCatalog.DEFAULT_SPECIES;
        }
        try {
            String id = this.entityData.get(DATA_SPECIES_ID);
            return MobCarcassCatalog.getById(id);
        } catch (RuntimeException ignored) {
            return MobCarcassCatalog.DEFAULT_SPECIES;
        }
    }

    public float getExtraScale() {
        return Mth.clamp(this.entityData.get(DATA_EXTRA_SCALE), 0.25F, 8.0F);
    }

    public String getResolvedGeoModelId() {
        String s = this.entityData != null ? this.entityData.get(DATA_VARIANT_GEO) : "";
        return (s != null && !s.isEmpty()) ? s : getSpecies().geoModelId;
    }

    /**
     * Stores VillagerType, VillagerProfession, and trade level on Villager and ZombieVillager carcasses.
     */
    public void setVillagerProfile(ResourceLocation typeId, ResourceLocation professionId, int level) {
        String typeStr = typeId != null ? typeId.toString() : "minecraft:plains";
        String profStr = professionId != null ? professionId.toString() : "minecraft:none";
        this.entityData.set(DATA_VILLAGER_PROFILE, typeStr + "|" + profStr + "|" + Mth.clamp(level, 1, 5));
    }

    public boolean hasVillagerProfile() {
        String s = this.entityData != null ? this.entityData.get(DATA_VILLAGER_PROFILE) : "";
        return s != null && !s.isEmpty();
    }

    public ResourceLocation getVillagerTypeId() {
        String s = this.entityData != null ? this.entityData.get(DATA_VILLAGER_PROFILE) : "";
        if (s != null && !s.isEmpty()) {
            int sep = s.indexOf('|');
            String raw = sep >= 0 ? s.substring(0, sep) : s;
            ResourceLocation parsed = ResourceLocation.tryParse(raw);
            if (parsed != null) {
                return parsed;
            }
        }
        return ResourceLocation.withDefaultNamespace("plains");
    }

    public ResourceLocation getVillagerProfessionId() {
        String s = this.entityData != null ? this.entityData.get(DATA_VILLAGER_PROFILE) : "";
        if (s != null && !s.isEmpty()) {
            int first = s.indexOf('|');
            if (first >= 0) {
                int second = s.indexOf('|', first + 1);
                String raw = second >= 0 ? s.substring(first + 1, second) : s.substring(first + 1);
                ResourceLocation parsed = ResourceLocation.tryParse(raw);
                if (parsed != null) {
                    return parsed;
                }
            }
        }
        return ResourceLocation.withDefaultNamespace("none");
    }

    public int getVillagerLevel() {
        String s = this.entityData != null ? this.entityData.get(DATA_VILLAGER_PROFILE) : "";
        if (s != null && !s.isEmpty()) {
            int first = s.indexOf('|');
            int second = first >= 0 ? s.indexOf('|', first + 1) : -1;
            if (second >= 0 && second + 1 < s.length()) {
                try {
                    return Mth.clamp(Integer.parseInt(s.substring(second + 1)), 1, 5);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 1;
    }

    public int getTintColor() {
        return this.entityData.get(DATA_TINT_COLOR);
    }

    public int getLootingLevel() {
        return this.lootingLevel;
    }

    public String getVariantTextureString() {
        return this.entityData.get(DATA_VARIANT_TEXTURE);
    }

    public ResourceLocation getResolvedVanillaTexture() {
        String s = this.entityData.get(DATA_VARIANT_TEXTURE);
        if (s != null && !s.isEmpty()) {
            ResourceLocation parsed = ResourceLocation.tryParse(s);
            if (parsed != null) {
                return parsed;
            }
        }
        return getSpecies().defaultTexture;
    }

    @Override
    public float getVisualTotalScale() {
        return getSpecies().visualScale * getBabyScale() * getExtraScale();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        CarcassSpecies sp = getSpecies();
        return EntityDimensions.scalable(sp.entityWidth, sp.entityHeight)
                .scale(sp.visualScale * getBabyScale() * getExtraScale());
    }

    @Override
    public Component getName() {
        return Component.translatable(getSpecies().getDisplayNameLangKey());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SPECIES_ID.equals(key) || DATA_EXTRA_SCALE.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    protected ItemStack createPickupStack() {
        return ItemStack.EMPTY;
    }

    @Override
    protected void ejectSeveredItems(ServerLevel serverLevel, PartSpec part) {
        MobCarcassCatalog.ejectUniversalPartDrops(this, serverLevel, part);
    }

    @Override
    protected void onPrepZoneRemoved(
            ServerLevel serverLevel,
            net.minecraft.server.level.ServerPlayer player,
            InteractionHand hand,
            ItemStack stack,
            PrepZoneSpec zone,
            int remainingCount,
            float precisionScore
    ) {
        MobCarcassCatalog.onUniversalPrepZoneRemoved(this, serverLevel, zone, remainingCount, precisionScore);
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        buffer.writeUtf(this.entityData.get(DATA_SPECIES_ID));
        buffer.writeUtf(this.entityData.get(DATA_VARIANT_TEXTURE));
        buffer.writeUtf(this.entityData.get(DATA_VARIANT_GEO));
        buffer.writeUtf(this.entityData.get(DATA_VILLAGER_PROFILE));
        buffer.writeFloat(getExtraScale());
        buffer.writeInt(getTintColor());
        super.writeSpawnData(buffer);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buffer) {
        this.entityData.set(DATA_SPECIES_ID, buffer.readUtf());
        this.entityData.set(DATA_VARIANT_TEXTURE, buffer.readUtf());
        this.entityData.set(DATA_VARIANT_GEO, buffer.readUtf());
        this.entityData.set(DATA_VILLAGER_PROFILE, buffer.readUtf());
        this.entityData.set(DATA_EXTRA_SCALE, Mth.clamp(buffer.readFloat(), 0.25F, 8.0F));
        this.entityData.set(DATA_TINT_COLOR, buffer.readInt());
        super.readSpawnData(buffer);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("SpeciesId")) {
            this.entityData.set(DATA_SPECIES_ID, compound.getString("SpeciesId"));
        }
        if (compound.contains("VariantTexture")) {
            this.entityData.set(DATA_VARIANT_TEXTURE, compound.getString("VariantTexture"));
        }
        if (compound.contains("VariantGeo")) {
            this.entityData.set(DATA_VARIANT_GEO, compound.getString("VariantGeo"));
        }
        if (compound.contains("VillagerProfile")) {
            this.entityData.set(DATA_VILLAGER_PROFILE, compound.getString("VillagerProfile"));
        }
        if (compound.contains("ExtraScale")) {
            this.entityData.set(DATA_EXTRA_SCALE, Mth.clamp(compound.getFloat("ExtraScale"), 0.25F, 8.0F));
        }
        if (compound.contains("TintColor")) {
            this.entityData.set(DATA_TINT_COLOR, compound.getInt("TintColor"));
        }
        if (compound.contains("LootingLevel")) {
            this.lootingLevel = Math.max(0, compound.getInt("LootingLevel"));
        }
        super.readAdditionalSaveData(compound);
        this.refreshDimensions();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putString("SpeciesId", this.entityData.get(DATA_SPECIES_ID));
        compound.putString("VariantTexture", this.entityData.get(DATA_VARIANT_TEXTURE));
        compound.putString("VariantGeo", this.entityData.get(DATA_VARIANT_GEO));
        String villagerProfile = this.entityData.get(DATA_VILLAGER_PROFILE);
        if (villagerProfile != null && !villagerProfile.isEmpty()) {
            compound.putString("VillagerProfile", villagerProfile);
        }
        compound.putFloat("ExtraScale", getExtraScale());
        compound.putInt("TintColor", getTintColor());
        compound.putInt("LootingLevel", this.lootingLevel);
        super.addAdditionalSaveData(compound);
    }
}
