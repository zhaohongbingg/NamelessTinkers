package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.init.JerotesMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.combat.MeleeHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

/**
 * 蚀龙兽·近战 (corrosiver_melee)：
 * 近战命中附带 J村 腐蚀（{@code jerotes:corrosive}）与霜冻效果。
 */
public class CorrosiverMeleeModifier extends Modifier implements MeleeHitModifierHook {

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MELEE_HIT);
    }

    @Override
    public void afterMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageDealt) {
        LivingEntity target = context.getLivingTarget();
        LivingEntity attacker = context.getAttacker();
        if (target == null || attacker == null || attacker.level().isClientSide() || !target.isAlive()) {
            return;
        }
        int level = Math.max(1, modifier.getLevel());
        int duration = 170 + (level - 1) * 60;
        int amplifier = Math.max(0, level - 1);
        target.addEffect(new MobEffectInstance(JerotesMobEffects.CORROSIVE.get(), duration, amplifier));
        if (target.getTicksFrozen() < 280) {
            target.setTicksFrozen(280);
        }
    }
}
