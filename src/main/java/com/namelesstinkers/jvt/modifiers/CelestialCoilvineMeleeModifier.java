package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.util.AttackFind;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.combat.MeleeHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import java.util.List;

/**
 * 盘螺仙蔓·近战 (celestial_coilvine_melee — 连斩叶片)：
 * 攻击替换为 5+ 格大范围叶片横扫；命中实体与左键空挥均可触发。
 */
public class CelestialCoilvineMeleeModifier extends Modifier implements MeleeHitModifierHook {

    private static final String KEY_SWEEP_CD = "nt_coilvine_sweep_cd";
    private static final int SWEEP_COOLDOWN_TICKS = 10;
    private static final ThreadLocal<Boolean> SWEEPING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MELEE_HIT);
    }

    @Override
    public void afterMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageDealt) {
        if (SWEEPING.get()) {
            return;
        }
        LivingEntity attacker = context.getAttacker();
        if (attacker == null || !(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        performLeafSweep(serverLevel, attacker, attacker.getMainHandItem(),
                Math.max(1, modifier.getLevel()), context.getLivingTarget());
    }

    public static void performLeafSweep(ServerLevel level, LivingEntity attacker, ItemStack weapon,
                                      int modLevel, @Nullable LivingEntity primaryTarget) {
        if (SWEEPING.get()) {
            return;
        }
        long now = level.getGameTime();
        if (now < attacker.getPersistentData().getLong(KEY_SWEEP_CD)) {
            return;
        }
        attacker.getPersistentData().putLong(KEY_SWEEP_CD, now + SWEEP_COOLDOWN_TICKS);

        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                JerotesVillageSoundEvents.CONTINUOUS_CUT_LEAF_ATTACK, SoundSource.PLAYERS, 1.0f, 1.0f);

        double reach = 5.0 + Math.max(0, modLevel - 1) * 1.0;
        double baseAtk = attacker.getAttribute(Attributes.ATTACK_DAMAGE) != null
                ? attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) : 6.0;
        float strengthScale = attacker instanceof Player p ? Math.max(0.4f, p.getAttackStrengthScale(0.5f)) : 1.0f;
        float sweepDamage = Math.max(4.0f, (float) baseAtk * strengthScale);

        // 释放前方弧形叶片横扫粒子
        Vec3 look = attacker.getLookAngle();
        double baseAngle = Math.atan2(look.z, look.x);
        for (int i = -4; i <= 4; i++) {
            double angle = baseAngle + i * (Math.PI / 9.0);
            double px = attacker.getX() + Math.cos(angle) * (reach * 0.65);
            double py = attacker.getY() + attacker.getEyeHeight() * 0.7;
            double pz = attacker.getZ() + Math.sin(angle) * (reach * 0.65);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, px, py, pz, 2, 0.2, 0.15, 0.2, 0.02);
        }

        DamageSource source = attacker instanceof Player p
                ? attacker.damageSources().playerAttack(p)
                : attacker.damageSources().mobAttack(attacker);

        List<LivingEntity> nearby = level.getEntitiesOfClass(
                LivingEntity.class, attacker.getBoundingBox().inflate(reach));
        SWEEPING.set(Boolean.TRUE);
        try {
            for (LivingEntity living : nearby) {
                if (living == attacker || living == primaryTarget || !living.isAlive()) {
                    continue;
                }
                if (living.distanceTo(attacker) > reach || AttackFind.FindCanNotAttack(attacker, living)) {
                    continue;
                }
                living.hurt(source, sweepDamage);
            }
        } finally {
            SWEEPING.set(Boolean.FALSE);
        }
    }
}
