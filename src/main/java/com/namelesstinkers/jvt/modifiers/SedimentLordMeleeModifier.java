package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.init.JerotesMobEffects;
import com.jerotes.jerotes.util.EntityAndItemFind;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.namelesstinkers.jvt.event.JvtCombatEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.combat.MeleeHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

/**
 * 贵族金属·近战 (sediment_lord_melee)：
 * 蓄力近战命中施加震慑（ABACK），并周期性触发眩晕、缓慢、虚弱与短暂缴械。
 */
public class SedimentLordMeleeModifier extends Modifier implements MeleeHitModifierHook {
    private static final String KEY_TARGET_CC_CD = "nt_sediment_cc_cd";
    private static final int TARGET_CC_COOLDOWN = 80;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MELEE_HIT);
    }

    @Override
    public void afterMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageDealt) {
        LivingEntity target = context.getLivingTarget();
        LivingEntity attacker = context.getAttacker();
        if (target == null || attacker == null || !target.isAlive() || !(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!context.isFullyCharged()) {
            return;
        }
        int level = Math.max(1, modifier.getLevel());
        target.addEffect(new MobEffectInstance(JerotesMobEffects.ABACK.get(), 40 + (level - 1) * 20, Math.min(2, level)), attacker);
        long now = serverLevel.getGameTime();
        CompoundTag targetData = target.getPersistentData();
        if (now < targetData.getLong(KEY_TARGET_CC_CD)) {
            return;
        }
        targetData.putLong(KEY_TARGET_CC_CD, now + TARGET_CC_COOLDOWN);
        target.addEffect(new MobEffectInstance(JerotesMobEffects.ENSLAVEMENT.get(), 20, 0), attacker);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 3), attacker);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 2), attacker);
        if (EntityAndItemFind.isUnableDisarm(target)) {
            return;
        }
        int disarmTicks = 40 + (level - 1) * 10;
        boolean disarmed = false;
        if (target instanceof Player targetPlayer) {
            ItemStack mainHand = targetPlayer.getMainHandItem();
            if (!mainHand.isEmpty()) {
                targetPlayer.getCooldowns().addCooldown(mainHand.getItem(), disarmTicks);
                disarmed = true;
            }
        } else if (target instanceof Mob targetMob && !targetMob.getMainHandItem().isEmpty()) {
            JvtCombatEvents.scheduleTemporaryDisarm(serverLevel, targetMob, disarmTicks);
            disarmed = true;
        }
        if (disarmed) {
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    JerotesVillageSoundEvents.SEDIMENT_LORD_DISARMING, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
