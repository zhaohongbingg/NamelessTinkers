package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.init.JerotesMobEffects;
import com.jerotes.jerotes.init.JerotesParticleTypes;
import com.jerotes.jerotes.util.EntityFactionFind;
import com.namelesstinkers.NamelessTinkers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.combat.MeleeHitModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;

/**
 * 繁兴使者 (prosperous_envoy)：
 * 近战与远程命中时附加 J村 麻醉（可叠加时长）、反胃与缓慢效果。
 */
public class ProsperousEnvoyModifier extends Modifier implements MeleeHitModifierHook, ProjectileHitModifierHook {

    private static final ResourceLocation KEY_ARROW_PREFIX = NamelessTinkers.loc("prosperous_envoy_hit");
    private static final int MAX_ANESTHESIA_TICKS = 2400;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MELEE_HIT, ModifierHooks.PROJECTILE_HIT);
    }

    @Override
    public void afterMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageDealt) {
        LivingEntity target = context.getLivingTarget();
        LivingEntity attacker = context.getAttacker();
        if (target == null || attacker == null || !target.isAlive()
                || !(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        applyEnvoyEffects(serverLevel, target, attacker, Math.max(1, modifier.getLevel()));
    }

    @Override
    public boolean onProjectileHitEntity(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                         Projectile projectile, EntityHitResult hit,
                                         @Nullable LivingEntity attacker, @Nullable LivingEntity target) {
        if (target == null || attacker == null || !target.isAlive()
                || !(projectile.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath(
                NamelessTinkers.MODID, KEY_ARROW_PREFIX.getPath() + "_" + target.getId());
        if (persistentData.getBoolean(key)) {
            return false;
        }
        persistentData.putBoolean(key, true);
        applyEnvoyEffects(serverLevel, target, attacker, Math.max(1, modifier.getLevel()));
        return false;
    }

    private static void applyEnvoyEffects(ServerLevel level, LivingEntity target, LivingEntity attacker, int modLevel) {
        if (!EntityFactionFind.isMachine(target) && !EntityFactionFind.isConstruct(target)) {
            MobEffect anesthetized = JerotesMobEffects.ANESTHETIZED.get();
            MobEffectInstance existing = target.getEffect(anesthetized);
            int existingDuration = existing != null ? existing.getDuration() : 0;
            int newDuration = Math.min(MAX_ANESTHESIA_TICKS, existingDuration + 100 + 60 * modLevel);
            target.addEffect(new MobEffectInstance(
                    anesthetized, newDuration, Math.max(0, modLevel - 1), false, true, true), attacker);
            level.sendParticles(JerotesParticleTypes.ANESTHETIZED_VIII.get(),
                    target.getRandomX(0.5), target.getRandomY(), target.getRandomZ(0.5),
                    3, 0.0, 0.0, 0.0, 0.0);
        }

        int debuffDuration = 60 + 20 * (modLevel - 1);
        int debuffAmp = Math.min(2, modLevel);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, debuffDuration, debuffAmp), attacker);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, debuffDuration, debuffAmp), attacker);
    }
}
