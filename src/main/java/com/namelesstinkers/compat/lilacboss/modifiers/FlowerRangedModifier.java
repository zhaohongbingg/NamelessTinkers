package com.namelesstinkers.compat.lilacboss.modifiers;

import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;

/**
 * 花月·远程 (flower_ranged)：
 * 箭矢命中目标或方块后在落点展开 Boss 同款四季领域实体。
 */
public class FlowerRangedModifier extends Modifier implements ProjectileHitModifierHook {

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.PROJECTILE_HIT);
    }

    @Override
    public boolean onProjectileHitEntity(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                         Projectile projectile, EntityHitResult hit,
                                         @Nullable LivingEntity attacker, @Nullable LivingEntity target) {
        if (attacker instanceof Player player && player.level() instanceof ServerLevel level && hit != null) {
            LilacBossEffects.spawnMagicField(level, player, hit.getLocation(), modifier.getLevel());
        }
        return false;
    }

    @Override
    public void onProjectileHitBlock(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                     Projectile projectile, BlockHitResult hit, @Nullable LivingEntity attacker) {
        if (attacker instanceof Player player && player.level() instanceof ServerLevel level && hit != null) {
            LilacBossEffects.spawnMagicField(level, player, hit.getLocation(), modifier.getLevel());
        }
    }
}
