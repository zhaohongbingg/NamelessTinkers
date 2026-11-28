package com.namelesstinkers.compat.lilacboss.entity;

import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 独立实现的光矛/凝光球实体（避免原模组类引用 IMagicSummon 导致崩溃），
 * 复用 {@code lilac_boss} 的 {@code condense.geo.json} 与 {@code condense2.png}。
 */
public class LilacYellowCondenseOrbEntity extends Projectile implements GeoEntity {

    private static final EntityDataAccessor<Optional<UUID>> DATA_CASTER_ID =
            SynchedEntityData.defineId(LilacYellowCondenseOrbEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final DustParticleOptions GOLD_PARTICLE =
            new DustParticleOptions(new Vector3f(1.0F, 0.88F, 0.30F), 1.3F);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID targetId;
    private Vec3 aimPoint = Vec3.ZERO;
    private float damage = 14.0F;

    public LilacYellowCondenseOrbEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_CASTER_ID, Optional.empty());
    }

    public void configure(Player caster, @Nullable LivingEntity target, Vec3 aimPoint, float damage) {
        setOwner(caster);
        this.entityData.set(DATA_CASTER_ID, Optional.of(caster.getUUID()));
        this.targetId = target != null ? target.getUUID() : null;
        this.aimPoint = aimPoint;
        this.damage = damage;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level();
        UUID casterId = this.entityData.get(DATA_CASTER_ID).orElse(null);
        Player caster = casterId != null ? serverLevel.getPlayerByUUID(casterId) : null;
        if (caster == null || !caster.isAlive() || tickCount > 80) {
            discard();
            return;
        }

        Vec3 targetPos = aimPoint;
        if (targetId != null) {
            Entity target = serverLevel.getEntity(targetId);
            if (target instanceof LivingEntity living && living.isAlive()) {
                targetPos = living.getEyePosition();
            }
        }
        Vec3 diff = targetPos.subtract(position());
        if (diff.lengthSqr() > 1.0E-4) {
            Vec3 vel = diff.normalize().scale(0.85D);
            setDeltaMovement(vel);
            setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        }

        serverLevel.sendParticles(GOLD_PARTICLE, getX(), getY(), getZ(), 2, 0.1, 0.1, 0.1, 0);

        AABB hitBox = getBoundingBox().inflate(0.8D);
        List<LivingEntity> hits = serverLevel.getEntitiesOfClass(LivingEntity.class, hitBox,
                e -> LilacBossEffects.isEnemy(caster, e));
        if (!hits.isEmpty()) {
            for (LivingEntity hit : hits) {
                hit.hurt(caster.damageSources().indirectMagic(this, caster), damage);
            }
            serverLevel.sendParticles(GOLD_PARTICLE, getX(), getY(), getZ(), 12, 0.4, 0.4, 0.4, 0.05);
            discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.damage = tag.getFloat("Damage");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", this.damage);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0,
                state -> state.setAndContinue(RawAnimation.begin().thenLoop("idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
