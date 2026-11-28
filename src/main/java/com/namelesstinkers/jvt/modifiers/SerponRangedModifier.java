package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.jerotes.jerotesvillage.spell.OtherSpellFind;
import com.namelesstinkers.NamelessTinkers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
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
 * 蛇龙·远程 (serpon_ranged)：
 * 弹射物命中目标后在目标上方降下「蛇龙刺枪之雨」。
 */
public class SerponRangedModifier extends Modifier implements ProjectileHitModifierHook {

    private static final ResourceLocation KEY_ARROW_DONE = NamelessTinkers.loc("serpon_javelin_rain_done");
    private static final String KEY_SHOOTER_CD = "nt_serpon_javelin_rain_cd";
    private static final int COOLDOWN_TICKS = 80;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.PROJECTILE_HIT);
    }

    @Override
    public boolean onProjectileHitEntity(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                         Projectile projectile, EntityHitResult hit,
                                         @Nullable LivingEntity attacker, @Nullable LivingEntity target) {
        if (attacker == null || target == null || !target.isAlive()
                || !(projectile.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (target == attacker || attacker.isAlliedTo(target)) {
            return false;
        }
        if (persistentData.getBoolean(KEY_ARROW_DONE)) {
            return false;
        }
        persistentData.putBoolean(KEY_ARROW_DONE, true);

        long now = serverLevel.getGameTime();
        if (now < attacker.getPersistentData().getLong(KEY_SHOOTER_CD)) {
            return false;
        }

        int level = Math.max(1, modifier.getLevel());
        int minCount = 3 + level * 2;
        int maxCount = 5 + level * 3;
        if (OtherSpellFind.RainofSerponPike(attacker, target, minCount, maxCount, 4, 12)) {
            attacker.getPersistentData().putLong(KEY_SHOOTER_CD, now + COOLDOWN_TICKS);
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    JerotesVillageSoundEvents.SERPON_COMBAT_EXECUTER_JAVELIN, SoundSource.PLAYERS, 1.2f, 1.0f);
        }
        return false;
    }
}
