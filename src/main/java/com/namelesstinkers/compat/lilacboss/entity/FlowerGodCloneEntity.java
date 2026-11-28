package com.namelesstinkers.compat.lilacboss.entity;

import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import com.taobao.liyu.lilacboss.init.ModParticles;
import com.taobao.liyu.lilacboss.particle.NovaButterflyParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 花神裂隙冲刺的小蝴蝶分身实体：
 * 对齐原模组 {@code ButterflyChargeCloneEntity} 与 {@code ButterflyChargeCloneRenderer}（0.5x 缩放模型 + 飞行动画 + 星尘粒子）。
 */
public class FlowerGodCloneEntity extends Entity implements GeoEntity {

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_ID =
            SynchedEntityData.defineId(FlowerGodCloneEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("animation.butterfly_boss.fly");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 startPos = Vec3.ZERO;
    private Vec3 endPos = Vec3.ZERO;
    private int flightTicks = 20;
    private float damage = 12.0F;
    private final Set<UUID> hitTargets = new HashSet<>();

    public FlowerGodCloneEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER_ID, Optional.empty());
    }

    public void configure(Player owner, Vec3 start, Vec3 end, int flightTicks, float damage) {
        this.entityData.set(DATA_OWNER_ID, Optional.of(owner.getUUID()));
        this.startPos = start;
        this.endPos = end;
        this.flightTicks = Math.max(4, flightTicks);
        this.damage = damage;
        setPos(start.x, start.y, start.z);
        Vec3 dir = end.subtract(start);
        if (dir.lengthSqr() > 1.0E-4) {
            float yaw = (float) (Math.atan2(-dir.x, dir.z) * (180.0 / Math.PI));
            setYRot(yaw);
            this.yRotO = yaw;
        }
    }

    @Nullable
    public UUID getOwnerId() {
        return this.entityData.get(DATA_OWNER_ID).orElse(null);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            for (int i = 0; i < 2; i++) {
                double ox = (random.nextDouble() - 0.5) * 0.6;
                double oy = random.nextDouble() * 0.9 + 0.2;
                double oz = (random.nextDouble() - 0.5) * 0.6;
                level().addParticle(ModParticles.BUTTERFLY_STAR.get(),
                        getX() + ox, getY() + oy, getZ() + oz, 0, 0.02, 0);
                level().addParticle(new NovaButterflyParticleOptions(1.0F, 0.72F, 0.95F, 0.55F),
                        getX() + ox, getY() + oy, getZ() + oz, 0, 0.03, 0);
            }
            return;
        }

        if (tickCount > flightTicks) {
            discard();
            return;
        }

        double t = Math.min(1.0D, (double) tickCount / (double) flightTicks);
        Vec3 nextPos = startPos.lerp(endPos, t);
        Vec3 delta = nextPos.subtract(position());
        setPos(nextPos.x, nextPos.y, nextPos.z);
        setDeltaMovement(delta);

        UUID ownerId = getOwnerId();
        Player owner = ownerId != null ? level().getPlayerByUUID(ownerId) : null;
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }

        AABB hitBox = getBoundingBox().inflate(1.2D);
        List<LivingEntity> targets = level().getEntitiesOfClass(LivingEntity.class, hitBox,
                e -> LilacBossEffects.isEnemy(owner, e));
        for (LivingEntity target : targets) {
            if (hitTargets.add(target.getUUID())) {
                LilacBossEffects.applyFlowerGodTrueDamage(owner, target, damage);
                LilacBossEffects.tryExecuteFlowerGodTarget(owner, target);
                if (target.isAlive()) {
                    Vec3 push = delta.lengthSqr() > 1.0E-4 ? delta.normalize().scale(0.55) : Vec3.ZERO;
                    target.push(push.x, 0.25, push.z);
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
        this.flightTicks = Math.max(4, tag.getInt("FlightTicks"));
        this.damage = tag.getFloat("Damage");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        UUID ownerId = getOwnerId();
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putInt("FlightTicks", this.flightTicks);
        tag.putFloat("Damage", this.damage);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "fly", 0,
                state -> state.setAndContinue(FLY_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
