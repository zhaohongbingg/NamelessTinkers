package com.namelesstinkers.compat.lilacboss;

import com.namelesstinkers.modifiers.TraitLevels;
import com.taobao.liyu.lilacboss.blocks.JadeGrassBlock;
import com.taobao.liyu.lilacboss.entity.PianoShieldEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * 四季花月录软联动服务端事件处理器。
 */
public final class LilacBossEventHandler {

    private static final String TAG_BLADE_AURA_CD = "galtc2_lilac_blade_aura_cd";
    private static final String TAG_FLOWER_GOD_DISABLED = "galtc2_flower_god_aura_disabled";

    private static final List<CloneDashSession> CLONE_DASHES = new ArrayList<>();

    private LilacBossEventHandler() {
    }

    // ==================== 网络请求处理 ====================

    public static void handleBladeAuraRequest(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        int level = TraitLevels.weaponLevel(player, LilacBossModifiers.flowerMelee.getId());
        if (level <= 0) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        if (now < data.getLong(TAG_BLADE_AURA_CD)) {
            return;
        }
        data.putLong(TAG_BLADE_AURA_CD, now + 10L);
        ItemStack weapon = player.getMainHandItem();
        if (player.level() instanceof ServerLevel serverLevel) {
            LilacBossEffects.launchBladeAura(serverLevel, player, weapon, level);
        }
    }

    public static void handleToggleFlowerGodAura(ServerPlayer player) {
        if (TraitLevels.armorLevel(player, LilacBossModifiers.flowerGodArmor.getId()) <= 0) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        boolean disabled = !data.getBoolean(TAG_FLOWER_GOD_DISABLED);
        data.putBoolean(TAG_FLOWER_GOD_DISABLED, disabled);
        player.displayClientMessage(
                Component.translatable(!disabled
                        ? "message.nameless_tinkers.flower_god_aura.on"
                        : "message.nameless_tinkers.flower_god_aura.off"),
                true
        );
    }

    // ==================== 花神多轮分身冲刺 ====================

    public static boolean startFlowerGodCharge(ServerLevel level, Player player, int traitLevel) {
        LivingEntity target = LilacBossEffects.findHighestHealthEnemy(level, player, 24.0D);
        if (target == null) {
            return false;
        }
        // 避免同一玩家重叠开启
        for (CloneDashSession s : CLONE_DASHES) {
            if (s.playerId.equals(player.getUUID())) {
                return false;
            }
        }
        float atk = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float damage = Math.max(10.0F, atk * (1.2F + 0.15F * (traitLevel - 1)));
        int rounds = Math.min(5, 2 + traitLevel);
        CLONE_DASHES.add(new CloneDashSession(level, player, target.getUUID(), damage, rounds));
        if (player instanceof ServerPlayer serverPlayer) {
            LilacBossNetwork.sendDashState(serverPlayer, true);
        }
        return true;
    }

    // ==================== Tick 事件 ====================

    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        // 花神多轮分身冲刺 tick
        Iterator<CloneDashSession> dashIt = CLONE_DASHES.iterator();
        while (dashIt.hasNext()) {
            CloneDashSession session = dashIt.next();
            if (!session.tick()) {
                dashIt.remove();
            }
        }
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        // 1. 蛰兰护甲：自然亲和性（草/植物方块上获得抗性提升与生命恢复）
        if (player.tickCount % 20 == 0) {
            int orchidArmor = TraitLevels.armorLevel(player, LilacBossModifiers.orchidArmor.getId());
            if (orchidArmor > 0 && isStandingOnGrassOrPlant(level, player.blockPosition())) {
                int amp = Math.min(3, orchidArmor - 1);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 35, amp, true, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 35, amp, true, false, true));
            }
        }

        // 2. 花月护甲：每 40 tick 维持 PianoShieldEntity（无需铁魔法）
        if (player.tickCount % 40 == 0) {
            int flowerArmor = TraitLevels.armorLevel(player, LilacBossModifiers.flowerArmor.getId());
            if (flowerArmor > 0) {
                LilacBossEffects.ensurePianoShield(level, player, flowerArmor);
            }
        }

        // 3. 花神凤蝶护甲：默认开启范围星坠/光矛，按 K 键可开关
        if (player.tickCount % 40 == 0) {
            int godArmor = TraitLevels.armorLevel(player, LilacBossModifiers.flowerGodArmor.getId());
            if (godArmor > 0 && !player.getPersistentData().getBoolean(TAG_FLOWER_GOD_DISABLED)) {
                LilacBossEffects.triggerFlowerGodAura(level, player, godArmor);
            }
        }
    }

    private static boolean isStandingOnGrassOrPlant(Level level, BlockPos pos) {
        BlockState atFeet = level.getBlockState(pos);
        BlockState below = level.getBlockState(pos.below());
        return isPlantOrGrass(atFeet) || isPlantOrGrass(below);
    }

    private static boolean isPlantOrGrass(BlockState state) {
        if (state.is(Blocks.GRASS_BLOCK) || state.getBlock() instanceof JadeGrassBlock) {
            return true;
        }
        return state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.SAPLINGS)
                || state.is(BlockTags.LEAVES)
                || state.getBlock() instanceof BushBlock
                || state.getBlock() instanceof IPlantable;
    }

    // ==================== 受击防御事件 ====================

    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();

        // 花神冲刺隐身期间免疫伤害
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            for (CloneDashSession s : CLONE_DASHES) {
                if (s.playerId.equals(player.getUUID())) {
                    event.setCanceled(true);
                    return;
                }
            }
        }

        // 蛰兰护甲：抗倒伏性（免疫超过 30 格的弹射物攻击）
        if (source.is(DamageTypeTags.IS_PROJECTILE)
                && TraitLevels.armorLevel(player, LilacBossModifiers.orchidArmor.getId()) > 0) {
            Entity attacker = source.getEntity();
            if (attacker != null && attacker.distanceToSqr(player) > 900.0D) {
                event.setCanceled(true);
                return;
            }
        }

        // 花月护甲：由 PianoShieldEntity 抵挡伤害并消耗层数（同时给予 20 tick 无敌帧避免连段瞬间抽干全部层数）
        if (!player.isCreative() && !player.isSpectator()
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && TraitLevels.armorLevel(player, LilacBossModifiers.flowerArmor.getId()) > 0) {
            if (tryConsumePianoShieldLayer(player)) {
                event.setCanceled(true);
            }
        }
    }

    private static boolean tryConsumePianoShieldLayer(Player player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        PianoShieldEntity shield = LilacBossEffects.findActivePianoShield(serverLevel, player);
        if (shield == null) {
            return false;
        }
        shield.takeLayer();
        player.invulnerableTime = Math.max(player.invulnerableTime, 20);
        serverLevel.sendParticles(ParticleTypes.NOTE,
                player.getX(), player.getY() + 1.2D, player.getZ(),
                5, 0.4D, 0.3D, 0.4D, 0.05D);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9F, 1.2F);
        return true;
    }

    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        // 兜底：若其他模组绕过 LivingAttackEvent 直接触发 LivingHurtEvent，同样由琴键护盾抵挡
        if (!player.isCreative() && !player.isSpectator()
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && TraitLevels.armorLevel(player, LilacBossModifiers.flowerArmor.getId()) > 0
                && tryConsumePianoShieldLayer(player)) {
            event.setAmount(0.0F);
            event.setCanceled(true);
            return;
        }
        // 蛰兰护甲负面：受到的火焰伤害 ×2
        if (event.getSource().is(DamageTypeTags.IS_FIRE)
                && TraitLevels.armorLevel(player, LilacBossModifiers.orchidArmor.getId()) > 0) {
            event.setAmount(event.getAmount() * 2.0F);
        }
    }

    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        // 花神凤蝶护甲：无敌帧延长至 1.5s（30 ticks）
        if (event.getAmount() > 0.0F
                && TraitLevels.armorLevel(player, LilacBossModifiers.flowerGodArmor.getId()) > 0) {
            player.invulnerableTime = Math.max(player.invulnerableTime, 30);
        }
    }

    // ==================== 内部状态类 ====================

    private static final class CloneDashSession {
        /** 完全对齐 ButterflyBossEntity：开裂隙 12 tick → 飞行 20 tick → 间隔 8 tick */
        private static final int RIFT_OPEN_TICKS = 12;
        private static final int CLONE_FLIGHT_TICKS = 20;
        private static final int ROUND_GAP_TICKS = 8;
        private static final double RIFT_HALF_SPAN = 15.0D;

        private final ServerLevel level;
        private final UUID playerId;
        private final UUID targetId;
        private final Vec3 originPos;
        private final float damage;
        private final int totalRounds;
        private int currentRound = 0;
        private int stage = 0; // 0 = 开裂隙+引导线, 1 = 分身飞行, 2 = 轮间间隔
        private int timer = 0;
        private final double baseAngle;
        private int hueSeed;
        private Vec3 roundStart = Vec3.ZERO;
        private Vec3 roundEnd = Vec3.ZERO;
        private boolean appliedInvisibility = false;

        private CloneDashSession(ServerLevel level, Player player, UUID targetId, float damage, int totalRounds) {
            this.level = level;
            this.playerId = player.getUUID();
            this.targetId = targetId;
            this.originPos = player.position();
            this.damage = damage;
            this.totalRounds = totalRounds;
            this.baseAngle = Math.toRadians(player.getYRot());
            this.hueSeed = level.random.nextInt(240);
        }

        private boolean tick() {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
            if (player == null || !player.isAlive() || player.level() != level) {
                finish(player);
                return false;
            }
            if (!player.hasEffect(MobEffects.INVISIBILITY)) {
                appliedInvisibility = true;
            }
            if (appliedInvisibility) {
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false, false));
            }

            if (stage == 0) {
                if (timer == 0) {
                    Entity target = level.getEntity(targetId);
                    Vec3 center = (target != null && target.isAlive()) ? target.position() : originPos;
                    double angle = baseAngle + currentRound * (Math.PI / 3.0D);
                    Vec3 dir = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
                    this.roundStart = center.add(dir.scale(RIFT_HALF_SPAN));
                    this.roundEnd = center.subtract(dir.scale(RIFT_HALF_SPAN));
                    this.hueSeed = level.random.nextInt(240);
                    LilacBossEffects.spawnChargeRifts(level, roundStart, roundEnd, 20, RIFT_OPEN_TICKS + CLONE_FLIGHT_TICKS);
                }
                if (timer % 3 == 0) {
                    LilacBossEffects.spawnChargeGuideLine(level, roundStart, roundEnd, hueSeed);
                }
                timer++;
                if (timer >= RIFT_OPEN_TICKS) {
                    LilacBossEffects.launchCloneDash(level, player, roundStart, roundEnd, CLONE_FLIGHT_TICKS, damage);
                    stage = 1;
                    timer = 0;
                }
            } else if (stage == 1) {
                timer++;
                if (timer >= CLONE_FLIGHT_TICKS) {
                    currentRound++;
                    if (currentRound >= totalRounds) {
                        finish(player);
                        return false;
                    }
                    stage = 2;
                    timer = 0;
                }
            } else {
                timer++;
                if (timer >= ROUND_GAP_TICKS) {
                    stage = 0;
                    timer = 0;
                }
            }
            return true;
        }

        private void finish(ServerPlayer player) {
            if (player != null) {
                if (appliedInvisibility) {
                    MobEffectInstance inst = player.getEffect(MobEffects.INVISIBILITY);
                    if (inst != null && inst.getDuration() <= 10) {
                        player.removeEffect(MobEffects.INVISIBILITY);
                    }
                }
                LilacBossNetwork.sendDashState(player, false);
            }
        }
    }
}
