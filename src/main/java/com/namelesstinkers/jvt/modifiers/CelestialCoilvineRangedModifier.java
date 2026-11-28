package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.jerotes.jerotesvillage.spell.OtherSpellList;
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
 * 盘螺仙蔓·远程 (celestial_coilvine_ranged)：
 * 弹射物命中目标后，在目标处释放「喝茅成剑」与「盘根错节」。
 */
public class CelestialCoilvineRangedModifier extends Modifier implements ProjectileHitModifierHook {

    private static final ResourceLocation KEY_ARROW_DONE = NamelessTinkers.loc("coilvine_spell_done");
    private static final String KEY_SHOOTER_CD = "nt_coilvine_ranged_cd";
    private static final int COOLDOWN_TICKS = 60;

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
        attacker.getPersistentData().putLong(KEY_SHOOTER_CD, now + COOLDOWN_TICKS);

        int spellLevel = Math.min(6, 2 + Math.max(1, modifier.getLevel()));
        OtherSpellList.CogonSword(spellLevel, attacker, target).spellFindUse();
        OtherSpellList.ImprisonVine(spellLevel, attacker, target).spellFindUse();

        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                JerotesVillageSoundEvents.CELESTIAL_COILVINE_SWORD, SoundSource.PLAYERS, 1.0f, 1.0f);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                JerotesVillageSoundEvents.CELESTIAL_COILVINE_IMPRISON, SoundSource.PLAYERS, 1.0f, 1.0f);
        return false;
    }
}
