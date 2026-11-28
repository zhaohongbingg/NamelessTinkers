package com.namelesstinkers.compat.lilacboss.modifiers;

import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

/**
 * 花神凤蝶·远程 (flower_god_ranged)：
 * 将弓箭替换为追踪星星（{@code StarCrownProjectileEntity}）。
 */
public class FlowerGodRangedModifier extends Modifier implements ProjectileLaunchModifierHook {

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.PROJECTILE_LAUNCH);
    }

    @Override
    @Deprecated
    public void onProjectileLaunch(IToolStackView tool, ModifierEntry modifier, LivingEntity shooter,
                                   Projectile projectile, @Nullable AbstractArrow arrow,
                                   ModDataNBT persistentData, boolean primary) {
    }

    @Override
    public void onProjectileLaunch(IToolStackView tool, ModifierEntry modifier, LivingEntity shooter,
                                   ItemStack ammo, Projectile projectile, @Nullable AbstractArrow arrow,
                                   ModDataNBT persistentData, boolean primary) {
        if (!primary || !(shooter instanceof Player player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (projectile == null) {
            return;
        }
        float damage = arrow != null
                ? (float) (arrow.getBaseDamage() * Math.max(1.0D, projectile.getDeltaMovement().length()))
                : 10.0F;
        damage += 2.0F * Math.max(0, modifier.getLevel() - 1);
        LilacBossEffects.launchHomingStar(level, player, projectile.getDeltaMovement(), damage);
        projectile.discard();
    }
}
