package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.init.JerotesDamageTypes;
import com.jerotes.jerotes.util.AttackFind;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.namelesstinkers.NamelessTinkers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.combat.MeleeDamageModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.combat.MeleeHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

import java.util.List;

/**
 * 蛇龙·近战 (serpon_melee)：
 * <ul>
 *   <li>蛇龙同款力量机制：按群系、昼夜、火焰/熔岩及附近蛇龙阵营/燃烧生物数量增减近战伤害；</li>
 *   <li>蓄力近战命中时有概率触发「火焰斩」或「旋风斩」范围斩击。</li>
 * </ul>
 */
public class SerponMeleeModifier extends Modifier implements MeleeDamageModifierHook, MeleeHitModifierHook {

    private static final ResourceLocation KEY_SLASH_CD = NamelessTinkers.loc("serpon_slash_cd");
    private static final int SLASH_COOLDOWN_TICKS = 30;
    private static final ThreadLocal<Boolean> IN_SLASH = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MELEE_DAMAGE, ModifierHooks.MELEE_HIT);
    }

    @Override
    public float getMeleeDamage(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context,
                                float baseDamage, float damage) {
        LivingEntity attacker = context.getAttacker();
        if (attacker == null || attacker.level().isClientSide()) {
            return damage;
        }
        float strength = SerponStrengthHelper.computeStrength(attacker);
        float mult = Math.max(0.75f, 1.0f + (strength - 1.0f) * 0.4f * Math.max(1, modifier.getLevel()));
        return damage * mult;
    }

    @Override
    public void afterMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageDealt) {
        if (IN_SLASH.get()) {
            return;
        }
        LivingEntity attacker = context.getAttacker();
        if (attacker == null || !(attacker.level() instanceof ServerLevel serverLevel) || !context.isFullyCharged()) {
            return;
        }

        int now = (int) (serverLevel.getGameTime() & 0x7FFFFFFF);
        ModDataNBT data = tool.getPersistentData();
        if (data.contains(KEY_SLASH_CD) && now < data.getInt(KEY_SLASH_CD)) {
            return;
        }

        int modLevel = Math.max(1, modifier.getLevel());
        float chance = Math.min(0.75f, 0.30f + 0.10f * (modLevel - 1));
        if (serverLevel.getRandom().nextFloat() >= chance) {
            return;
        }
        data.putInt(KEY_SLASH_CD, now + SLASH_COOLDOWN_TICKS);

        float strength = SerponStrengthHelper.computeStrength(attacker);
        boolean flameSlash = serverLevel.getRandom().nextBoolean();

        IN_SLASH.set(Boolean.TRUE);
        try {
            if (flameSlash) {
                performFlameSlash(serverLevel, attacker, damageDealt, strength);
            } else {
                performWindSlash(serverLevel, attacker, damageDealt, strength);
            }
        } finally {
            IN_SLASH.set(Boolean.FALSE);
        }
    }

    private static void performFlameSlash(ServerLevel level, LivingEntity attacker, float baseHitDamage, float strength) {
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                JerotesVillageSoundEvents.SERPON_COMBAT_EXECUTER_ATTACK, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                JerotesVillageSoundEvents.SERPON_COMBAT_EXECUTER_FLAME, SoundSource.PLAYERS, 1.2f, 1.0f);

        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0 * i) / 24.0;
            level.sendParticles(ParticleTypes.FLAME,
                    attacker.getX() + Math.cos(angle) * 4.0,
                    attacker.getY() + 0.6,
                    attacker.getZ() + Math.sin(angle) * 4.0,
                    2, 0.1, 0.15, 0.1, 0.04);
        }

        float dmg = Math.max(4.0f, baseHitDamage * (0.60f + 0.15f * strength));
        DamageSource fireSource = AttackFind.findDamageType(attacker, JerotesDamageTypes.FIRE_MELEE, attacker);

        List<LivingEntity> targets = level.getEntitiesOfClass(
                LivingEntity.class, attacker.getBoundingBox().inflate(4.5));
        for (LivingEntity living : targets) {
            if (living == attacker || !living.isAlive()
                    || AttackFind.FindCanNotAttack(attacker, living)
                    || !attacker.hasLineOfSight(living)) {
                continue;
            }
            living.hurt(fireSource, dmg);
            living.setSecondsOnFire(4);
        }
    }

    private static void performWindSlash(ServerLevel level, LivingEntity attacker, float baseHitDamage, float strength) {
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                JerotesVillageSoundEvents.SERPON_COMBAT_EXECUTER_ATTACK, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                JerotesVillageSoundEvents.SERPON_COMBAT_EXECUTER_WIND, SoundSource.PLAYERS, 1.2f, 1.0f);

        for (int i = 0; i < 16; i++) {
            double angle = (Math.PI * 2.0 * i) / 16.0;
            level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    attacker.getX() + Math.cos(angle) * 3.2,
                    attacker.getY() + 1.0,
                    attacker.getZ() + Math.sin(angle) * 3.2,
                    1, 0.0, 0.0, 0.0, 0.0);
        }

        float dmg = Math.max(4.0f, baseHitDamage * (0.50f + 0.10f * strength));
        DamageSource physSource = attacker instanceof Player p
                ? attacker.damageSources().playerAttack(p)
                : attacker.damageSources().mobAttack(attacker);

        List<LivingEntity> targets = level.getEntitiesOfClass(
                LivingEntity.class, attacker.getBoundingBox().inflate(5.0));
        for (LivingEntity living : targets) {
            if (living == attacker || !living.isAlive()
                    || AttackFind.FindCanNotAttack(attacker, living)
                    || !attacker.hasLineOfSight(living)) {
                continue;
            }
            living.hurt(physSource, dmg);
            living.knockback(1.2, attacker.getX() - living.getX(), attacker.getZ() - living.getZ());
        }
    }
}
