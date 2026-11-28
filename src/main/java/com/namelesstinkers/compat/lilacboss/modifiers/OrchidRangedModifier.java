package com.namelesstinkers.compat.lilacboss.modifiers;

import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;

import javax.annotation.Nullable;

/**
 * 蛰兰·远程 (orchid_ranged)：
 * 命中敌人时施加兰香蚀智（拉近敌人）并附带兰花毒素（中毒 + 凋零 + 为射手回复生命）。
 */
public class OrchidRangedModifier extends Modifier implements ProjectileHitModifierHook {

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.PROJECTILE_HIT);
    }

    @Override
    public boolean onProjectileHitEntity(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                         Projectile projectile, EntityHitResult hit,
                                         @Nullable LivingEntity attacker, @Nullable LivingEntity target) {
        if (attacker == null || target == null || attacker.level().isClientSide() || !target.isAlive()) {
            return false;
        }
        LilacBossEffects.applyOrchidRangedEffects(attacker, target, modifier.getLevel());
        return false;
    }
}
