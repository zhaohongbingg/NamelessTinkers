package com.namelesstinkers.jvt.modifiers;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.jvt.event.JvtCombatEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileHitModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;

/**
 * 蚀龙兽·远程 (corrosiver_ranged)：
 * 发射的弹射物沿飞行路径持续生成「蚀龙兽吐息」，命中时在落点再留下一道吐息。
 */
public class CorrosiverRangedModifier extends Modifier
        implements ProjectileLaunchModifierHook, ProjectileHitModifierHook {

    private static final ResourceLocation KEY_HIT_DONE = NamelessTinkers.loc("corrosiver_breath_hit");

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.PROJECTILE_LAUNCH, ModifierHooks.PROJECTILE_HIT);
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
        if (!primary || shooter == null || projectile == null || shooter.level().isClientSide()) {
            return;
        }
        JvtCombatEvents.trackCorrosiverProjectile(projectile, shooter, modifier.getLevel());
    }

    @Override
    public boolean onProjectileHitEntity(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                         Projectile projectile, EntityHitResult hit,
                                         @Nullable LivingEntity attacker, @Nullable LivingEntity target) {
        spawnImpactBreath(persistentData, modifier, projectile, hit != null ? hit.getLocation() : projectile.position(), attacker);
        return false;
    }

    @Override
    public void onProjectileHitBlock(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                     Projectile projectile, BlockHitResult hit, @Nullable LivingEntity attacker) {
        spawnImpactBreath(persistentData, modifier, projectile, hit != null ? hit.getLocation() : projectile.position(), attacker);
    }

    private static void spawnImpactBreath(ModDataNBT persistentData, ModifierEntry modifier,
                                          Projectile projectile, net.minecraft.world.phys.Vec3 pos,
                                          @Nullable LivingEntity attacker) {
        if (attacker == null || !(projectile.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (persistentData.getBoolean(KEY_HIT_DONE)) {
            return;
        }
        persistentData.putBoolean(KEY_HIT_DONE, true);
        JvtCombatEvents.spawnCorrosiverBreathAt(serverLevel, attacker, pos, projectile.getDeltaMovement(), modifier.getLevel());
    }
}
