package com.namelesstinkers.compat.lilacboss.entity;

import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 独立实现的花月四季领域实体（不依赖 {@code HuayueBossEntity}）：
 * 复用 {@code lilac_boss} 的 {@code purple_field.geo.json}、法阵贴图与 {@code animation.lilac_boss.purple_field} 动画，
 * 对领域范围内的敌人造成周期魔法伤害与减速。
 */
public class LilacMagicFieldEntity extends Entity implements GeoEntity {

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_ID =
            SynchedEntityData.defineId(LilacMagicFieldEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_COLOR_INDEX =
            SynchedEntityData.defineId(LilacMagicFieldEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation FIELD_ANIM =
            RawAnimation.begin().thenLoop("animation.lilac_boss.purple_field");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int durationTicks = 100;
    private float damage = 3.5F;
    private double radius = 5.0D;

    public LilacMagicFieldEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER_ID, Optional.empty());
        this.entityData.define(DATA_COLOR_INDEX, 0);
    }

    public int getColorIndex() {
        return this.entityData.get(DATA_COLOR_INDEX);
    }

    public void configure(Player owner, int colorIndex, int durationTicks, float damage, double radius) {
        this.entityData.set(DATA_OWNER_ID, Optional.of(owner.getUUID()));
        this.entityData.set(DATA_COLOR_INDEX, Math.floorMod(colorIndex, 4));
        this.durationTicks = Math.max(20, durationTicks);
        this.damage = damage;
        this.radius = radius;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (tickCount > durationTicks) {
            discard();
            return;
        }
        if (tickCount == 1 || tickCount % 20 == 0) {
            ServerLevel serverLevel = (ServerLevel) level();
            UUID ownerId = this.entityData.get(DATA_OWNER_ID).orElse(null);
            Player owner = ownerId != null ? serverLevel.getPlayerByUUID(ownerId) : null;
            AABB box = getBoundingBox().inflate(radius, 2.0D, radius);
            List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                    e -> owner == null ? e.isAlive() : LilacBossEffects.isEnemy(owner, e));
            for (LivingEntity enemy : enemies) {
                if (enemy.distanceToSqr(this) <= radius * radius + 1.0D) {
                    DamageSource src = owner != null
                            ? owner.damageSources().indirectMagic(this, owner)
                            : serverLevel.damageSources().magic();
                    enemy.hurt(src, damage);
                    enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                }
            }
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.entityData.set(DATA_OWNER_ID, Optional.of(tag.getUUID("Owner")));
        }
        this.durationTicks = Math.max(20, tag.getInt("Duration"));
        this.damage = tag.getFloat("Damage");
        this.radius = tag.getDouble("Radius");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        UUID ownerId = this.entityData.get(DATA_OWNER_ID).orElse(null);
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putInt("Duration", this.durationTicks);
        tag.putFloat("Damage", this.damage);
        tag.putDouble("Radius", this.radius);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "field", 0,
                state -> state.setAndContinue(FIELD_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
