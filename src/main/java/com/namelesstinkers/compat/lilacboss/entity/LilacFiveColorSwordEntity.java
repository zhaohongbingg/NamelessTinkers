package com.namelesstinkers.compat.lilacboss.entity;

import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 独立实现的五彩飞剑实体：逐行对齐官方 {@code FiveColorSwordEntity} 的站位、外甩弧线、旋转量与追踪逻辑。
 */
public class LilacFiveColorSwordEntity extends Projectile implements GeoEntity {

    private static final EntityDataAccessor<Integer> DATA_COLOR_INDEX =
            SynchedEntityData.defineId(LilacFiveColorSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SLOT =
            SynchedEntityData.defineId(LilacFiveColorSwordEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LAUNCHED =
            SynchedEntityData.defineId(LilacFiveColorSwordEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> DATA_CASTER_ID =
            SynchedEntityData.defineId(LilacFiveColorSwordEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private static final double FAN_BACK_OFFSET = 0.8D;
    private static final double FAN_HEIGHT = 0.9D;
    private static final double FAN_ANGLE_DEGREES = 15.0D;
    private static final double FAN_SPREAD = 0.08D;
    private static final int FIRST_LAUNCH_OFFSET = 10;
    private static final int LAUNCH_INTERVAL = 10;
    private static final int[] LAUNCH_ORDER = {2, 1, 3, 0, 4};
    private static final double PRE_HOMING_DISTANCE = 3.5D;
    private static final double ARRIVE_HORIZONTAL_RADIUS = 2.5D;
    private static final double ARRIVE_VERTICAL_TOLERANCE = 3.0D;
    private static final double HOMING_TURN_RAD = Math.toRadians(12.0D);

    private static final DustParticleOptions[] TRAIL_COLORS = {
            new DustParticleOptions(new Vector3f(1.0F, 0.25F, 0.25F), 1.0F),
            new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.20F), 1.0F),
            new DustParticleOptions(new Vector3f(0.30F, 0.95F, 0.45F), 1.0F),
            new DustParticleOptions(new Vector3f(0.25F, 0.70F, 1.00F), 1.0F),
            new DustParticleOptions(new Vector3f(1.00F, 0.45F, 0.85F), 1.0F)
    };

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public float smoothRenderYaw;
    public float smoothRenderPitch;
    public boolean smoothRenderRotInit;

    private UUID targetId;
    private Vec3 fallbackDir = new Vec3(0, 0, 1);
    private Vec3 homingTarget;
    private Vec3 launchOrigin = Vec3.ZERO;
    private float damage = 15.0F;
    private int flightTicks = 0;

    public LilacFiveColorSwordEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_COLOR_INDEX, 0);
        this.entityData.define(DATA_SLOT, 0);
        this.entityData.define(DATA_LAUNCHED, false);
        this.entityData.define(DATA_CASTER_ID, Optional.empty());
    }

    public int getColorIndex() {
        return this.entityData.get(DATA_COLOR_INDEX);
    }

    public boolean hasLaunched() {
        return this.entityData.get(DATA_LAUNCHED);
    }

    public void configure(Player caster, int slot, int colorIndex, float damage, Vec3 fallbackDir, @Nullable LivingEntity target) {
        setOwner(caster);
        this.entityData.set(DATA_CASTER_ID, Optional.of(caster.getUUID()));
        this.entityData.set(DATA_SLOT, slot);
        this.entityData.set(DATA_COLOR_INDEX, Math.floorMod(colorIndex, 5));
        this.damage = damage;
        this.fallbackDir = fallbackDir.lengthSqr() > 1.0E-4 ? fallbackDir.normalize() : new Vec3(0, 0, 1);
        this.targetId = target != null ? target.getUUID() : null;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean onGround) {
        if (this.level().isClientSide() && !this.hasLaunched()) {
            return;
        }
        super.lerpTo(x, y, z, yaw, pitch, steps, onGround);
    }

    @Override
    public void tick() {
        super.tick();
        if (!hasLaunched()) {
            tickWaiting();
            return;
        }
        tickFlying();
    }

    private void tickWaiting() {
        Player caster = resolveCaster();
        int slot = Math.floorMod(this.entityData.get(DATA_SLOT), 5);
        if (caster != null) {
            Vec3 pivot = fanPivot(caster, slot);
            double bob = Math.sin((tickCount + slot * 5) * 0.15D) * 0.06D;
            setPos(pivot.x, pivot.y + bob, pivot.z);
            Vec3 blade = bladeDir(caster, slot);
            updateSwordRotation(blade);
        }

        if (level().isClientSide()) {
            return;
        }
        if (caster == null || !caster.isAlive() || tickCount >= 80) {
            discard();
            return;
        }
        if (tickCount % 4 == 0 && level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(TRAIL_COLORS[getColorIndex() % 5], getX(), getY(), getZ(),
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        int orderIndex = 0;
        for (int i = 0; i < LAUNCH_ORDER.length; i++) {
            if (LAUNCH_ORDER[i] == slot) {
                orderIndex = i;
                break;
            }
        }
        if (tickCount >= FIRST_LAUNCH_OFFSET + orderIndex * LAUNCH_INTERVAL) {
            launch(caster);
        }
    }

    private void launch(Player caster) {
        LivingEntity liveTarget = resolveTarget();
        this.homingTarget = liveTarget != null
                ? liveTarget.position().add(0.0D, liveTarget.getBbHeight() * 0.5D, 0.0D)
                : position().add(fallbackDir.scale(30.0D));
        this.launchOrigin = position();
        this.flightTicks = 0;
        this.entityData.set(DATA_LAUNCHED, true);

        // 对齐官方：在右/上平面内随机取向后向外微倾 15° 甩出
        Vec3 look = fallbackDir.lengthSqr() > 1.0E-6D ? fallbackDir.normalize() : caster.getLookAngle().normalize();
        Vec3 flatLook = new Vec3(look.x, 0.0D, look.z);
        flatLook = flatLook.lengthSqr() > 1.0E-6D ? flatLook.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 right = new Vec3(-flatLook.z, 0.0D, flatLook.x);
        double beta = random.nextDouble() * Math.PI;
        Vec3 inPlane = right.scale(Math.cos(beta)).add(new Vec3(0.0D, 1.0D, 0.0D).scale(Math.sin(beta)));
        double tilt = random.nextDouble() * Math.toRadians(15.0D);
        Vec3 initial = inPlane.scale(Math.cos(tilt)).add(flatLook.scale(-Math.sin(tilt))).normalize();

        double speed = 0.8D * (1.2D + random.nextDouble() * 0.4D);
        setDeltaMovement(initial.scale(speed));
        updateSwordRotation(initial);

        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.35F);
        }
    }

    private void tickFlying() {
        if (level().isClientSide()) {
            Vec3 movement = getDeltaMovement();
            if (movement.lengthSqr() >= 0.001D) {
                setPos(getX() + movement.x, getY() + movement.y, getZ() + movement.z);
                updateSwordRotation(movement);
            }
            return;
        }

        flightTicks++;
        if (flightTicks >= 200) {
            discard();
            return;
        }

        LivingEntity target = resolveTarget();
        if (target != null && target.isAlive()) {
            this.homingTarget = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        }

        tickHoming();
        if (isRemoved()) {
            return;
        }

        Vec3 movement = getDeltaMovement();
        if (movement.lengthSqr() < 0.001D) {
            discard();
            return;
        }
        setPos(getX() + movement.x, getY() + movement.y, getZ() + movement.z);
        updateSwordRotation(movement);

        if (tickCount % 2 == 0 && level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(TRAIL_COLORS[getColorIndex() % 5], getX(), getY(), getZ(),
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        Player caster = resolveCaster();
        if (caster != null) {
            AABB hitBox = getBoundingBox().inflate(1.0D);
            List<LivingEntity> hits = level().getEntitiesOfClass(LivingEntity.class, hitBox,
                    e -> LilacBossEffects.isEnemy(caster, e));
            if (!hits.isEmpty()) {
                applyAreaDamage(1.0D);
                discard();
            }
        }
    }

    private void tickHoming() {
        boolean inPreHoming = position().distanceToSqr(launchOrigin) < PRE_HOMING_DISTANCE * PRE_HOMING_DISTANCE;
        if (homingTarget == null || inPreHoming) {
            return;
        }
        Vec3 toTarget = homingTarget.subtract(position());
        if (toTarget.x * toTarget.x + toTarget.z * toTarget.z <= ARRIVE_HORIZONTAL_RADIUS * ARRIVE_HORIZONTAL_RADIUS
                && Math.abs(toTarget.y) <= ARRIVE_VERTICAL_TOLERANCE) {
            applyAreaDamage(ARRIVE_HORIZONTAL_RADIUS);
            if (level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 4, 0.15D, 0.15D, 0.15D, 0.02D);
            }
            discard();
            return;
        }
        Vec3 current = getDeltaMovement();
        double speed = current.length();
        if (speed < 1.0E-4D) {
            return;
        }
        if (toTarget.lengthSqr() < 64.0D) {
            setDeltaMovement(toTarget.normalize().scale(speed));
            this.hurtMarked = true;
            return;
        }
        Vec3 currentDir = current.scale(1.0D / speed);
        Vec3 desired = toTarget.normalize();
        double angle = Math.acos(Mth.clamp(currentDir.dot(desired), -1.0D, 1.0D));
        Vec3 newDir;
        if (angle <= HOMING_TURN_RAD) {
            newDir = desired;
        } else {
            double t = HOMING_TURN_RAD / angle;
            newDir = currentDir.add(desired.subtract(currentDir).scale(t)).normalize();
        }
        setDeltaMovement(newDir.scale(speed));
        this.hurtMarked = true;
    }

    private void applyAreaDamage(double radius) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Player caster = resolveCaster();
        if (caster == null) {
            return;
        }
        AABB area = getBoundingBox().inflate(radius);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, area,
                e -> LilacBossEffects.isEnemy(caster, e))) {
            target.setLastHurtByPlayer(caster);
            target.hurt(caster.damageSources().indirectMagic(this, caster), damage);
        }
    }

    private Vec3 bladeDir(Player owner, int slot) {
        Vec3 look = owner.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        horizontal = horizontal.lengthSqr() > 1.0E-6D ? horizontal.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 right = new Vec3(-horizontal.z, 0.0D, horizontal.x);
        double alpha = Math.toRadians((slot - 2) * FAN_ANGLE_DEGREES);
        return new Vec3(0.0D, 1.0D, 0.0D).scale(Math.cos(alpha)).add(right.scale(Math.sin(alpha)));
    }

    private Vec3 fanPivot(Player owner, int slot) {
        Vec3 look = owner.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        horizontal = horizontal.lengthSqr() > 1.0E-6D ? horizontal.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        return owner.position()
                .add(horizontal.scale(-FAN_BACK_OFFSET))
                .add(0.0D, FAN_HEIGHT, 0.0D)
                .add(bladeDir(owner, slot).scale(FAN_SPREAD * Math.abs(slot - 2)));
    }

    /** 剑身局部 +Y 轴对准速度方向（对齐官方 updateSwordRotation） */
    private void updateSwordRotation(Vec3 movement) {
        double horizontal = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        float yRot = (float) (Mth.atan2(movement.x, movement.z) * Mth.RAD_TO_DEG);
        float xRot = (float) (Mth.atan2(horizontal, movement.y) * Mth.RAD_TO_DEG);
        setYRot(yRot);
        setXRot(xRot);
        this.yRotO = yRot;
        this.xRotO = xRot;
    }

    @Nullable
    private Player resolveCaster() {
        UUID id = this.entityData.get(DATA_CASTER_ID).orElse(null);
        if (id == null) {
            return null;
        }
        return level().getPlayerByUUID(id);
    }

    @Nullable
    private LivingEntity resolveTarget() {
        if (targetId == null || !(level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.getEntity(targetId) instanceof LivingEntity living && living.isAlive() ? living : null;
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
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
