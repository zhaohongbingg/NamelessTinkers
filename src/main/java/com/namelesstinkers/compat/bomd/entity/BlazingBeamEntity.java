package com.namelesstinkers.compat.bomd.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Optional;
import java.util.UUID;

/**
 * 祐天寺美汐激光的<b>渲染载体实体</b>（{@code nameless_tinkers:blazing_beam}）。
 * <p>
 * 实体位置跟随玩家脚底用于追踪；客户端以发射者为起点，使用 BOMD 原版光束渲染。
 * 两个世界坐标终点编码为同一同步方块坐标加浮点偏移，避免大坐标精度损失，
 * 也不依赖可能尚未跟上元数据的实体移动包。
 * 无碰撞/无重力/不可拾取/不存档；玩家停手后不再刷新，{@value #DEFAULT_LIFETIME} tick 内自然 {@code discard()}。
 */
public class BlazingBeamEntity extends Entity {

    /** 默认存活 tick：服务端每 tick 刷新，停手后 3 tick 内消失 */
    public static final int DEFAULT_LIFETIME = 3;

    private static final EntityDataAccessor<BlockPos> DATA_ANCHOR =
            SynchedEntityData.defineId(BlazingBeamEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Vector3f> DATA_END_OFFSET =
            SynchedEntityData.defineId(BlazingBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_PREV_END_OFFSET =
            SynchedEntityData.defineId(BlazingBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_LIFETIME =
            SynchedEntityData.defineId(BlazingBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_SHOOTER =
            SynchedEntityData.defineId(BlazingBeamEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    public BlazingBeamEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ANCHOR, BlockPos.ZERO);
        this.entityData.define(DATA_END_OFFSET, new Vector3f());
        this.entityData.define(DATA_PREV_END_OFFSET, new Vector3f());
        this.entityData.define(DATA_LIFETIME, DEFAULT_LIFETIME);
        this.entityData.define(DATA_SHOOTER, Optional.empty());
    }

    /**
     * 刷新这一束。
     *
     * @param feetPos 发射者<b>脚底</b>的世界坐标（实体位置；{@code VanillaCopies.renderBeam} 内部会自己抬 eyeHeight）
     * @param end     本 tick 的终点（世界坐标）
     * @param prevEnd 上一 tick 的终点（世界坐标，用于插值；第一 tick 直接传 end）
     * @param shooter 发射者 UUID
     */
    public void refresh(Vec3 feetPos, Vec3 end, Vec3 prevEnd, UUID shooter) {
        this.setPos(feetPos.x, feetPos.y, feetPos.z);
        BlockPos anchor = BlockPos.containing(feetPos);
        this.entityData.set(DATA_ANCHOR, anchor);
        Vec3 origin = Vec3.atLowerCornerOf(anchor);
        Vec3 offset = end.subtract(origin);
        Vec3 prevOffset = prevEnd.subtract(origin);
        this.entityData.set(DATA_END_OFFSET, new Vector3f((float) offset.x, (float) offset.y, (float) offset.z));
        this.entityData.set(DATA_PREV_END_OFFSET,
                new Vector3f((float) prevOffset.x, (float) prevOffset.y, (float) prevOffset.z));
        this.entityData.set(DATA_SHOOTER, Optional.ofNullable(shooter));
        this.entityData.set(DATA_LIFETIME, DEFAULT_LIFETIME);
    }

    /** 本 tick 光束终点的世界坐标 */
    public Vec3 getBeamEnd() {
        return decodeEndpoint(DATA_END_OFFSET);
    }

    /** 上一 tick 光束终点的世界坐标（供渲染端插值） */
    public Vec3 getPrevBeamEnd() {
        return decodeEndpoint(DATA_PREV_END_OFFSET);
    }

    private Vec3 decodeEndpoint(EntityDataAccessor<Vector3f> accessor) {
        Vector3f offset = this.entityData.get(accessor);
        return Vec3.atLowerCornerOf(this.entityData.get(DATA_ANCHOR)).add(offset.x, offset.y, offset.z);
    }

    /** 发射者 UUID（渲染时用它找回施法者 LivingEntity 传给 renderBeam） */
    public Optional<UUID> getShooterId() {
        return this.entityData.get(DATA_SHOOTER);
    }

    /**
     * 视锥剔除用的包围盒：实体本体只有 0.1 格，但实际绘制的是「眼睛 → 终点」一整条光束。
     * 不覆盖这个方法的话，只要实体本体跑出视野，整条光束就会被裁掉。
     */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling()
                .minmax(new AABB(this.position(), getBeamEnd()))
                .minmax(new AABB(this.position(), getPrevBeamEnd()))
                .inflate(2.0D);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // 生命周期以服务端为准，客户端只负责渲染
            return;
        }
        int life = this.entityData.get(DATA_LIFETIME) - 1;
        this.entityData.set(DATA_LIFETIME, life);
        if (life <= 0) {
            this.discard();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        // 纯渲染载体，不参与存档
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        // 纯渲染载体，不参与存档
    }
}
