package com.namelesstinkers.jvt.event;

import com.jerotes.jerotes.util.EntityAndItemFind;
import com.jerotes.jerotesvillage.entity.Shoot.Magic.Breath.CorrosiverBreathEntity;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.namelesstinkers.jvt.Register.JvtModifier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * J村联动服务端战斗事件总线处理器（仅在确认 jerotesvillage 已加载后由 {@code Jvt.init} 手动注册）。
 * <ul>
 *   <li>蚀龙兽远程：沿弹射物飞行轨迹定时生成 {@link CorrosiverBreathEntity}</li>
 *   <li>沉降领主近战：怪物短暂缴械计时恢复（死亡时立刻归还防吞装备）</li>
 *   <li>沉降领主远程：召唤手下的防反噬保护与限时清理</li>
 *   <li>蛇龙护甲：致命伤害消耗 25% 最大耐久免疫本次伤害</li>
 * </ul>
 */
public final class JvtCombatEvents {

    public static final String TAG_SEDIMENT_OWNER = "nt_sediment_owner";
    public static final String TAG_SEDIMENT_EXPIRE = "nt_sediment_expire";

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final List<TrackedBreathProjectile> BREATH_TRACKERS = new ArrayList<>();
    private static final Map<UUID, DisarmRecord> DISARMED_MOBS = new ConcurrentHashMap<>();
    private static final List<MinionRecord> SEDIMENT_MINIONS = new ArrayList<>();
    private static int cleanupCounter = 0;

    private JvtCombatEvents() {
    }

    /* ==================== 蚀龙兽弹道吐息追踪 ==================== */

    public static void trackCorrosiverProjectile(Projectile projectile, LivingEntity shooter, int level) {
        if (!(projectile.level() instanceof ServerLevel serverLevel) || shooter == null) {
            return;
        }
        BREATH_TRACKERS.add(new TrackedBreathProjectile(
                serverLevel,
                projectile.getUUID(),
                shooter.getUUID(),
                Math.max(1, level),
                projectile.position(),
                6 + Math.max(1, level) * 2
        ));
    }

    public static void spawnCorrosiverBreathAt(ServerLevel level, LivingEntity shooter, Vec3 pos, Vec3 velocity, int modLevel) {
        int sl = Math.min(5, Math.max(1, modLevel));
        Vec3 dir = velocity.lengthSqr() > 1.0E-5 ? velocity.normalize() : shooter.getLookAngle();
        CorrosiverBreathEntity breath = new CorrosiverBreathEntity(
                sl, sl, sl, sl, sl, level, shooter,
                dir.x * 0.1, dir.y * 0.1, dir.z * 0.1
        );
        breath.setPos(pos.x, pos.y, pos.z);
        breath.setDeltaMovement(dir.scale(0.35));
        level.addFreshEntity(breath);
    }

    /* ==================== 沉降领主短暂缴械 ==================== */

    public static void scheduleTemporaryDisarm(ServerLevel level, Mob mob, int durationTicks) {
        if (mob == null || !mob.isAlive() || durationTicks <= 0) {
            return;
        }
        ItemStack mainHand = mob.getMainHandItem();
        if (mainHand.isEmpty() || EntityAndItemFind.isUnableDisarm(mob)) {
            return;
        }
        UUID id = mob.getUUID();
        if (DISARMED_MOBS.containsKey(id)) {
            return;
        }
        DISARMED_MOBS.put(id, new DisarmRecord(level, id, mainHand.copy(), level.getGameTime() + durationTicks));
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    /* ==================== 沉降领主召唤手下 ==================== */

    public static void registerMinion(ServerLevel level, Mob minion, UUID ownerId, long expireGameTime) {
        CompoundTag data = minion.getPersistentData();
        data.putUUID(TAG_SEDIMENT_OWNER, ownerId);
        data.putLong(TAG_SEDIMENT_EXPIRE, expireGameTime);
        SEDIMENT_MINIONS.add(new MinionRecord(level, minion.getUUID(), ownerId, expireGameTime));
    }

    public static int countActiveMinions(UUID ownerId) {
        int count = 0;
        for (MinionRecord rec : SEDIMENT_MINIONS) {
            if (rec.ownerId.equals(ownerId)) {
                Entity entity = rec.level.getEntity(rec.minionId);
                if (entity != null && entity.isAlive()) {
                    count++;
                }
            }
        }
        return count;
    }

    /* ==================== Tick 处理 ==================== */

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        // 1. 蚀龙兽路径吐息
        if (!BREATH_TRACKERS.isEmpty()) {
            Iterator<TrackedBreathProjectile> it = BREATH_TRACKERS.iterator();
            while (it.hasNext()) {
                TrackedBreathProjectile entry = it.next();
                Entity projEntity = entry.level.getEntity(entry.projectileId);
                Entity shooterEntity = entry.level.getEntity(entry.shooterId);
                entry.ticksAlive++;
                if (!(projEntity instanceof Projectile proj) || proj.isRemoved() || proj.onGround()
                        || entry.ticksAlive > 200 || entry.spawns >= entry.maxSpawns
                        || !(shooterEntity instanceof LivingEntity shooter) || !shooter.isAlive()) {
                    it.remove();
                    continue;
                }
                if (entry.ticksAlive % 3 == 0 && proj.position().distanceToSqr(entry.lastSpawnPos) >= 4.0) {
                    spawnCorrosiverBreathAt(entry.level, shooter, proj.position(), proj.getDeltaMovement(), entry.levelMod);
                    entry.lastSpawnPos = proj.position();
                    entry.spawns++;
                }
            }
        }

        // 2. 沉降领主缴械恢复
        if (!DISARMED_MOBS.isEmpty()) {
            Iterator<Map.Entry<UUID, DisarmRecord>> it = DISARMED_MOBS.entrySet().iterator();
            while (it.hasNext()) {
                DisarmRecord rec = it.next().getValue();
                Entity entity = rec.level.getEntity(rec.mobId);
                if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                    it.remove();
                    continue;
                }
                if (rec.level.getGameTime() >= rec.restoreGameTime) {
                    if (mob.getMainHandItem().isEmpty()) {
                        mob.setItemSlot(EquipmentSlot.MAINHAND, rec.storedItem);
                    }
                    it.remove();
                }
            }
        }

        // 3. 沉降领主手下过期清理（每秒检查一次）
        cleanupCounter++;
        if (cleanupCounter >= 20 && !SEDIMENT_MINIONS.isEmpty()) {
            cleanupCounter = 0;
            Iterator<MinionRecord> it = SEDIMENT_MINIONS.iterator();
            while (it.hasNext()) {
                MinionRecord rec = it.next();
                Entity entity = rec.level.getEntity(rec.minionId);
                if (entity == null || !entity.isAlive()) {
                    it.remove();
                    continue;
                }
                if (rec.level.getGameTime() >= rec.expireTime) {
                    rec.level.sendParticles(ParticleTypes.POOF,
                            entity.getX(), entity.getY() + 0.8, entity.getZ(),
                            10, 0.3, 0.4, 0.3, 0.02);
                    entity.discard();
                    it.remove();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        DisarmRecord rec = DISARMED_MOBS.remove(event.getEntity().getUUID());
        if (rec != null && event.getEntity() instanceof Mob mob && mob.getMainHandItem().isEmpty()) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, rec.storedItem);
        }
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewTarget();
        if (target == null) {
            return;
        }
        CompoundTag data = event.getEntity().getPersistentData();
        if (data.hasUUID(TAG_SEDIMENT_OWNER) && data.getUUID(TAG_SEDIMENT_OWNER).equals(target.getUUID())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof Mob mob) {
                mob.setTarget(null);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null) {
            return;
        }
        CompoundTag data = attacker.getPersistentData();
        if (data.hasUUID(TAG_SEDIMENT_OWNER) && data.getUUID(TAG_SEDIMENT_OWNER).equals(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    /* ==================== 蛇龙护甲：致命伤害消耗 25% 耐久免疫 ==================== */

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.isCanceled()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || event.getAmount() <= 0.0f) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (event.getAmount() < entity.getHealth()) {
            return;
        }

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty() || !ToolStack.isInitialized(stack)) {
                continue;
            }
            ToolStack tool = ToolStack.from(stack);
            if (tool.isBroken() || tool.getModifierLevel(JvtModifier.serponArmor.getId()) <= 0) {
                continue;
            }
            int maxDur = Math.max(1, tool.getStats().getInt(ToolStats.DURABILITY));
            int cost = Math.max(1, (int) Math.ceil(maxDur * 0.25f));
            if (tool.getCurrentDurability() < cost) {
                continue;
            }

            ToolDamageUtil.directDamage(tool, cost, entity, stack);
            event.setAmount(0.0f);
            event.setCanceled(true);
            entity.setHealth(Math.max(1.0f, entity.getHealth()));
            entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1));
            entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0));
            entity.invulnerableTime = Math.max(entity.invulnerableTime, 30);

            if (entity.level() instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        JerotesVillageSoundEvents.SERPON_COMBAT_EXECUTER_BLOCK,
                        SoundSource.PLAYERS, 1.2f, 1.0f);
                for (int i = 0; i < 16; i++) {
                    double angle = (Math.PI * 2.0 * i) / 16.0;
                    serverLevel.sendParticles(ParticleTypes.FLAME,
                            entity.getX() + Math.cos(angle) * 1.2,
                            entity.getY() + 1.0,
                            entity.getZ() + Math.sin(angle) * 1.2,
                            2, 0.05, 0.1, 0.05, 0.04);
                }
            }
            return;
        }
    }

    /* ==================== 内部追踪记录 ==================== */

    private static final class TrackedBreathProjectile {
        final ServerLevel level;
        final UUID projectileId;
        final UUID shooterId;
        final int levelMod;
        final int maxSpawns;
        Vec3 lastSpawnPos;
        int spawns = 0;
        int ticksAlive = 0;

        TrackedBreathProjectile(ServerLevel level, UUID projectileId, UUID shooterId,
                                int levelMod, Vec3 lastSpawnPos, int maxSpawns) {
            this.level = level;
            this.projectileId = projectileId;
            this.shooterId = shooterId;
            this.levelMod = levelMod;
            this.lastSpawnPos = lastSpawnPos;
            this.maxSpawns = maxSpawns;
        }
    }

    private record DisarmRecord(ServerLevel level, UUID mobId, ItemStack storedItem, long restoreGameTime) {
    }

    private record MinionRecord(ServerLevel level, UUID minionId, UUID ownerId, long expireTime) {
    }
}
