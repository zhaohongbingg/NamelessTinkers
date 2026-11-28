package com.namelesstinkers.compat.lilacboss;

import com.namelesstinkers.compat.lilacboss.entity.FlowerGodCloneEntity;
import com.namelesstinkers.compat.lilacboss.entity.LilacBossEntities;
import com.namelesstinkers.compat.lilacboss.entity.LilacFiveColorSwordEntity;
import com.namelesstinkers.compat.lilacboss.entity.LilacMagicFieldEntity;
import com.namelesstinkers.compat.lilacboss.entity.LilacYellowCondenseOrbEntity;
import com.taobao.liyu.lilacboss.compat.irons.IronsCompat;
import com.taobao.liyu.lilacboss.entity.BladeAuraEntity;
import com.taobao.liyu.lilacboss.entity.ButterflyBossEntity;
import com.taobao.liyu.lilacboss.entity.OrchidRootSpikeEntity;
import com.taobao.liyu.lilacboss.entity.PianoShieldEntity;
import com.taobao.liyu.lilacboss.entity.StarCrownProjectileEntity;
import com.taobao.liyu.lilacboss.init.ModEffects;
import com.taobao.liyu.lilacboss.init.ModEntities;
import com.taobao.liyu.lilacboss.items.StarBladeItem;
import com.taobao.liyu.lilacboss.particle.ChargeGuideParticleOptions;
import com.taobao.liyu.lilacboss.particle.RiftParticleOptions;
import com.taobao.liyu.lilacboss.util.TrueDamageHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * 四季花月录实体与效果调用封装。
 * <p>
 * 五彩飞剑、琴键护盾、光矛黄球已通过 {@link LilacBossEntities} 直接注册到 {@code galtc2}，
 * 无需铁魔法即可召唤原模组的 3D 实体与渲染效果。
 */
public final class LilacBossEffects {

    private static final String IRONS_MOD_ID = "irons_spellbooks";
    private static final String TAG_PIANO_SHIELD_UUID = "galtc2_piano_shield_uuid";

    private LilacBossEffects() {
    }

    public static boolean hasIronsSpellbooks() {
        return ModList.get().isLoaded(IRONS_MOD_ID);
    }

    public static boolean isEnemy(Player player, LivingEntity target) {
        if (target == null || target == player || !target.isAlive() || target.isSpectator()) {
            return false;
        }
        if (target.isAlliedTo(player)) {
            return false;
        }
        if (target instanceof TamableAnimal tamable && tamable.isOwnedBy(player)) {
            return false;
        }
        return true;
    }

    @Nullable
    public static LivingEntity findNearestEnemy(ServerLevel level, Player player, Vec3 center, double range) {
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(range),
                e -> isEnemy(player, e) && e.distanceToSqr(center) <= range * range
        );
        return candidates.stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(center)))
                .orElse(null);
    }

    /** 查找距离玩家准星射线最近的敌人（优先准星夹角/垂直距离最小） */
    @Nullable
    public static LivingEntity findNearestToCrosshairEnemy(ServerLevel level, Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(range),
                e -> isEnemy(player, e) && e.distanceToSqr(player) <= range * range
        );
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            Vec3 toTarget = candidate.getEyePosition().subtract(eye);
            double dist = toTarget.length();
            if (dist < 1.0E-4) {
                continue;
            }
            Vec3 dir = toTarget.scale(1.0D / dist);
            double dot = dir.dot(look);
            if (dot <= 0.25D) {
                continue;
            }
            // 垂直于准星射线的距离，越小越贴近准星
            double perpDist = toTarget.subtract(look.scale(toTarget.dot(look))).length();
            double score = perpDist + dist * 0.05D;
            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    @Nullable
    public static LivingEntity findHighestHealthEnemy(ServerLevel level, Player player, double range) {
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(range),
                e -> isEnemy(player, e) && e.distanceToSqr(player) <= range * range
        );
        return candidates.stream()
                .max(Comparator.comparingDouble(LivingEntity::getHealth)
                        .thenComparingDouble(e -> -e.distanceToSqr(player)))
                .orElse(null);
    }

    // ==================== 蛰兰 ====================

    /** 蛰兰：以自身为圆心召唤一圈地刺（OrchidRootSpikeEntity） */
    public static void summonOrchidSpikeRing(ServerLevel level, Player player, int count, double radius, float damage) {
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0 * i) / count;
            double x = player.getX() + Math.cos(angle) * radius;
            double z = player.getZ() + Math.sin(angle) * radius;
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, player.getY(), z));
            double y = Math.abs(surface.getY() - player.getY()) <= 4.0 ? surface.getY() : player.getY();

            OrchidRootSpikeEntity spike = ModEntities.ORCHID_ROOT_SPIKE.get().create(level);
            if (spike != null) {
                spike.setPos(x, y, z);
                spike.setYRot((float) Math.toDegrees(angle));
                spike.configure(player, damage);
                level.addFreshEntity(spike);
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 0.9F, 1.0F);
    }

    /** 蛰兰远程：施加兰香蚀智（拉近敌人）+ 兰花毒素（中毒 + 凋零 + 回血） */
    public static void applyOrchidRangedEffects(LivingEntity attacker, LivingEntity target, int level) {
        Vec3 pull = attacker.position().add(0, 0.5, 0).subtract(target.position());
        double dist = pull.length();
        if (dist > 0.5) {
            Vec3 vel = pull.normalize().scale(Math.min(1.35, 0.45 + 0.15 * level));
            target.setDeltaMovement(target.getDeltaMovement().add(vel.x, Math.max(0.15, vel.y), vel.z));
            target.hurtMarked = true;
        }
        target.addEffect(new MobEffectInstance(ModEffects.ORCHID_FRAGRANCE.get(), 60, Math.max(0, level - 1)));
        target.addEffect(new MobEffectInstance(ModEffects.ORCHID_TOXIN.get(), 100, Math.max(0, level - 1)));
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, Math.max(0, level - 1)));
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, Math.max(0, level - 1)));
        attacker.heal(1.0F + 0.5F * level);
    }

    // ==================== 花月 ====================

    /** 花月近战：释放剑气（BladeAuraEntity） */
    public static void launchBladeAura(ServerLevel level, Player player, ItemStack weapon, int traitLevel) {
        BladeAuraEntity aura = new BladeAuraEntity(level, player);
        float atk = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float damage = Math.max(6.0F, atk * (0.85F + 0.15F * traitLevel));
        aura.setPlayerWeaponSnapshot(weapon, damage);
        Vec3 look = player.getLookAngle();
        aura.setPos(player.getX() + look.x * 0.8, player.getEyeY() - 0.2 + look.y * 0.8, player.getZ() + look.z * 0.8);
        aura.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.8F, 1.0F);
        level.addFreshEntity(aura);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.25F);
    }

    /** 花月 Shift+右键：直接召唤 5 把五彩飞剑（不再依赖铁魔法） */
    public static void castFiveColorSwords(ServerLevel level, Player player, int traitLevel) {
        LivingEntity target = findNearestEnemy(level, player, player.position(), 18.0D);
        Vec3 look = player.getLookAngle();
        float damage = 12.0F + 3.0F * traitLevel;
        for (int i = 0; i < 5; i++) {
            LilacFiveColorSwordEntity sword = LilacBossEntities.FIVE_COLOR_SWORD.get().create(level);
            if (sword == null) {
                continue;
            }
            sword.configure(player, i, i, damage, look, target);
            sword.setPos(player.getX(), player.getEyeY() + 0.5, player.getZ());
            level.addFreshEntity(sword);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    /** 花月远程：在命中点生成 Boss 同款 3D 四季领域实体 */
    public static void spawnMagicField(ServerLevel level, Player player, Vec3 center, int traitLevel) {
        LilacMagicFieldEntity field = LilacBossEntities.MAGIC_FIELD.get().create(level);
        if (field == null) {
            return;
        }
        int colorIdx = level.random.nextInt(4);
        field.configure(player, colorIdx, 100, 2.5F + 1.0F * traitLevel, 5.0D);
        field.setPos(center.x, center.y + 0.04D, center.z);
        level.addFreshEntity(field);
    }

    /** 查找玩家当前绑定的有效琴键护盾实体（优先 O(1) UUID 查找，缺失时回退范围搜索并缓存） */
    @Nullable
    public static PianoShieldEntity findActivePianoShield(ServerLevel level, Player player) {
        var data = player.getPersistentData();
        if (data.hasUUID(TAG_PIANO_SHIELD_UUID)) {
            Entity tracked = level.getEntity(data.getUUID(TAG_PIANO_SHIELD_UUID));
            if (tracked instanceof PianoShieldEntity shield && shield.isAlive()
                    && !shield.isBreaking() && shield.getLayers() > 0) {
                return shield;
            }
        }
        List<PianoShieldEntity> existing = level.getEntitiesOfClass(
                PianoShieldEntity.class,
                player.getBoundingBox().inflate(8.0D),
                shield -> shield.isAlive() && !shield.isBreaking() && shield.getLayers() > 0
                        && player.equals(shield.getOwner())
        );
        if (!existing.isEmpty()) {
            PianoShieldEntity shield = existing.get(0);
            data.putUUID(TAG_PIANO_SHIELD_UUID, shield.getUUID());
            return shield;
        }
        return null;
    }

    /** 花月防御：召唤或查找玩家身上的琴键护盾实体（无需铁魔法） */
    public static void ensurePianoShield(ServerLevel level, Player player, int armorLevel) {
        var data = player.getPersistentData();
        if (data.hasUUID(TAG_PIANO_SHIELD_UUID)) {
            Entity tracked = level.getEntity(data.getUUID(TAG_PIANO_SHIELD_UUID));
            // 若护盾仍存活（含正在播放破碎动画的 40 tick），等待其结束后再重新生成，避免实体重叠
            if (tracked instanceof PianoShieldEntity shield && shield.isAlive()) {
                return;
            }
        }
        if (findActivePianoShield(level, player) != null) {
            return;
        }
        PianoShieldEntity shield = LilacBossEntities.PIANO_SHIELD.get().create(level);
        if (shield == null) {
            return;
        }
        shield.setOwner(player);
        shield.setLayers(Math.min(7, 3 + armorLevel));
        shield.setPos(player.getX(), player.getY() + 0.25, player.getZ());
        if (level.addFreshEntity(shield)) {
            data.putUUID(TAG_PIANO_SHIELD_UUID, shield.getUUID());
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    // ==================== 花神凤蝶 ====================

    public static final float FLOWER_GOD_EXECUTE_THRESHOLD = 0.25F;
    private static final ResourceKey<DamageType> TRUE_MAGIC_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(LilacBossCompat.LILAC_BOSS_MOD_ID, "true_magic"));
    private static final ThreadLocal<Boolean> APPLYING_TRUE_DAMAGE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static boolean canAffectTrueDamageTarget(LivingEntity attacker, LivingEntity target) {
        if (attacker == null || target == null || attacker == target
                || attacker.level().isClientSide()
                || !target.isAlive() || target.isDeadOrDying()) {
            return false;
        }
        if (target instanceof Player targetPlayer && (targetPlayer.isCreative() || targetPlayer.isSpectator())) {
            return false;
        }
        return true;
    }

    private static DamageSource createTrueDamageSource(LivingEntity attacker) {
        Holder.Reference<DamageType> holder = attacker.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolder(TRUE_MAGIC_DAMAGE)
                .orElse(null);
        if (holder != null) {
            return new DamageSource(holder, attacker, attacker);
        }
        return attacker instanceof Player player
                ? attacker.damageSources().playerAttack(player)
                : attacker.damageSources().mobAttack(attacker);
    }

    /** 花神近战真实伤害（对齐 {@code ButterflyBossEntity#applySharedTrueDamage} 穿透护甲/限伤/无敌逻辑） */
    public static void applyFlowerGodTrueDamage(LivingEntity attacker, LivingEntity target, float amount) {
        if (!Float.isFinite(amount) || amount <= 0.0F
                || !canAffectTrueDamageTarget(attacker, target)
                || Boolean.TRUE.equals(APPLYING_TRUE_DAMAGE.get())) {
            return;
        }
        APPLYING_TRUE_DAMAGE.set(Boolean.TRUE);
        try {
            if (attacker instanceof Player player) {
                target.setLastHurtByPlayer(player);
            }
            ButterflyBossEntity.applySharedTrueDamage(target, amount, createTrueDamageSource(attacker));
        } finally {
            APPLYING_TRUE_DAMAGE.set(Boolean.FALSE);
        }
    }

    /** 花神近战 25% 斩杀（清空无敌帧后以真实伤害直接击杀不高于 25% 生命值的目标） */
    public static boolean tryExecuteFlowerGodTarget(LivingEntity attacker, LivingEntity target) {
        if (!canAffectTrueDamageTarget(attacker, target)
                || Boolean.TRUE.equals(APPLYING_TRUE_DAMAGE.get())) {
            return false;
        }
        float maxHealth = target.getMaxHealth();
        float health = target.getHealth();
        if (maxHealth <= 0.0F || health <= 0.0F || health > maxHealth * FLOWER_GOD_EXECUTE_THRESHOLD) {
            return false;
        }
        APPLYING_TRUE_DAMAGE.set(Boolean.TRUE);
        try {
            if (attacker instanceof Player player) {
                target.setLastHurtByPlayer(player);
            }
            TrueDamageHelper.clearInvulnerableState(target);
            ButterflyBossEntity.applySharedTrueDamage(target, Math.max(health, 1.0F), createTrueDamageSource(attacker));
            target.level().playSound(null, target.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6F, 1.6F);
            if (target.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                        12, 0.35D, 0.35D, 0.35D, 0.15D);
            }
        } finally {
            APPLYING_TRUE_DAMAGE.set(Boolean.FALSE);
        }
        return true;
    }

    /** 花神凤蝶裂隙与引导线（对齐 ButterflyBossEntity 原版角度度数、颜色与高度偏移） */
    public static void spawnChargeRifts(ServerLevel level, Vec3 start, Vec3 end, int entryHoldTicks, int exitHoldTicks) {
        level.sendParticles(new RiftParticleOptions(0, entryHoldTicks, 1.0F),
                start.x, start.y + 1.2, start.z, 1, 0, 0, 0, 0);
        level.sendParticles(new RiftParticleOptions(0, exitHoldTicks, 1.0F),
                end.x, end.y + 1.2, end.z, 1, 0, 0, 0, 0);
        level.playSound(null, start.x, start.y, start.z,
                SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.PLAYERS, 0.9F, 0.6F);
    }

    public static void spawnChargeGuideLine(ServerLevel level, Vec3 start, Vec3 end, int hueSeed) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 0.001D) {
            return;
        }
        Vec3 dir = diff.scale(1.0D / len);
        float yawDegrees = (float) Math.toDegrees(Math.atan2(dir.z, dir.x));
        float hue = ((level.getGameTime() + hueSeed) % 180L) / 180.0F;
        int rgb = Mth.hsvToRgb(hue, 0.8F, 0.75F);
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        Vec3 mid = start.lerp(end, 0.5);
        level.sendParticles(new ChargeGuideParticleOptions(r, g, b, yawDegrees, (float) len),
                mid.x, mid.y + 0.08, mid.z, 1, 0, 0, 0, 0);
    }

    public static void launchCloneDash(ServerLevel level, Player player, Vec3 start, Vec3 end,
                                       int flightTicks, float damage) {
        FlowerGodCloneEntity clone = LilacBossEntities.FLOWER_GOD_CLONE.get().create(level);
        if (clone != null) {
            clone.configure(player, start, end, flightTicks, damage);
            level.addFreshEntity(clone);
        }
        level.playSound(null, start.x, start.y, start.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.75F, 1.35F);
    }

    /** 花神凤蝶远程：发射追踪星星（锁定射出时距离准星最近的目标） */
    public static void launchHomingStar(ServerLevel level, Player player, Vec3 velocity, float damage) {
        Vec3 look = player.getLookAngle();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(0.8));
        LivingEntity target = findNearestToCrosshairEnemy(level, player, 32.0D);
        Vec3 vel = velocity.lengthSqr() > 1.0E-4 ? velocity.normalize().scale(1.5D) : look.normalize().scale(1.5D);
        StarCrownProjectileEntity star = new StarCrownProjectileEntity(level, player, target, vel);
        star.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        star.setStarDamage(damage);
        level.addFreshEntity(star);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    /** 花神凤蝶防御：按等级开启范围星坠（<3级）或光矛（>=3级，直接生成 LilacYellowCondenseOrbEntity） */
    public static void triggerFlowerGodAura(ServerLevel level, Player player, int armorLevel) {
        double range = 10.0D + armorLevel * 2.0D;
        List<LivingEntity> enemies = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(range),
                e -> isEnemy(player, e) && e.distanceToSqr(player) <= range * range
        );
        if (enemies.isEmpty()) {
            return;
        }
        enemies.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));

        if (armorLevel < 3) {
            if (hasIronsSpellbooks()) {
                LivingEntity primary = enemies.get(0);
                IronsCompat.startStarfall(level, player.getUUID(), primary.position(), 8.0F + 2.0F * armorLevel);
            } else {
                int count = Math.min(3, enemies.size());
                for (int i = 0; i < count; i++) {
                    LivingEntity target = enemies.get(i);
                    StarBladeItem.spawnStars(level, player, target.getX(), target.getY(), target.getZ(),
                            6.0F + 2.0F * armorLevel);
                }
            }
        } else {
            int count = Math.min(2, enemies.size());
            for (int i = 0; i < count; i++) {
                LivingEntity target = enemies.get(i);
                LilacYellowCondenseOrbEntity orb = LilacBossEntities.YELLOW_CONDENSE_ORB.get().create(level);
                if (orb == null) {
                    continue;
                }
                orb.configure(player, target, target.getEyePosition(), 10.0F + 2.5F * armorLevel);
                orb.setPos(player.getX(), player.getEyeY() + 0.5, player.getZ());
                level.addFreshEntity(orb);
            }
        }
    }
}
