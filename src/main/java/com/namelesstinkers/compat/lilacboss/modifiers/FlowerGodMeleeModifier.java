package com.namelesstinkers.compat.lilacboss.modifiers;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import com.namelesstinkers.compat.lilacboss.LilacBossEventHandler;
import com.namelesstinkers.modifiers.TraitLevels;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.combat.MeleeHitModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InteractionSource;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InventoryTickModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/**
 * 花神凤蝶·近战 (flower_god_melee)：
 * <ul>
 *   <li>近战造成真实伤害，并对生命值不高于 25% 的目标直接斩杀；</li>
 *   <li>生命值低于一半时吸血（回复造成伤害的一半）；</li>
 *   <li>Shift + 右键触发花神多轮分身冲刺（冷却 6 秒）。</li>
 * </ul>
 */
public class FlowerGodMeleeModifier extends Modifier
        implements MeleeHitModifierHook, GeneralInteractionModifierHook, InventoryTickModifierHook {

    private static final ResourceLocation KEY_COOLDOWN = NamelessTinkers.loc("flower_god_laser_cooldown");
    private static final int COOLDOWN_TICKS = 120;

    private record PendingMeleeHit(UUID targetId, float intendedDamage, float preHitHealth, boolean wasInvulnerable) {
    }

    private static final ThreadLocal<Deque<PendingMeleeHit>> PENDING_HITS = ThreadLocal.withInitial(ArrayDeque::new);

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MELEE_HIT, ModifierHooks.GENERAL_INTERACT, ModifierHooks.INVENTORY_TICK);
    }

    private static PendingMeleeHit popMatching(UUID targetId) {
        Deque<PendingMeleeHit> deque = PENDING_HITS.get();
        PendingMeleeHit top = deque.peek();
        if (top != null && targetId.equals(top.targetId())) {
            deque.pop();
            return top;
        }
        if (deque.size() > 8) {
            deque.clear();
        }
        return null;
    }

    @Override
    public float beforeMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context,
                                float damage, float baseKnockback, float knockback) {
        LivingEntity attacker = context.getAttacker();
        LivingEntity target = context.getLivingTarget();
        if (!attacker.level().isClientSide() && target != null && target.isAlive()
                && damage > 0.0F && TraitLevels.weaponLevel(attacker, getId()) > 0) {
            PENDING_HITS.get().push(new PendingMeleeHit(
                    target.getUUID(),
                    damage,
                    target.getHealth(),
                    target.invulnerableTime > 10
            ));
        }
        return knockback;
    }

    @Override
    public void afterMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageDealt) {
        LivingEntity attacker = context.getAttacker();
        if (attacker.level().isClientSide()) {
            return;
        }
        LivingEntity target = context.getLivingTarget();
        PendingMeleeHit pending = target != null ? popMatching(target.getUUID()) : null;
        if (TraitLevels.weaponLevel(attacker, getId()) <= 0) {
            return;
        }
        if (target != null && pending != null) {
            if (!pending.wasInvulnerable() && target.isAlive() && !target.isDeadOrDying()) {
                float actualHpLost = Math.max(0.0F, pending.preHitHealth() - target.getHealth());
                float remainingTrueDamage = pending.intendedDamage() - actualHpLost;
                if (remainingTrueDamage > 0.001F) {
                    LilacBossEffects.applyFlowerGodTrueDamage(attacker, target, remainingTrueDamage);
                }
            }
            float totalDealt = Math.max(damageDealt, Math.max(0.0F, pending.preHitHealth() - target.getHealth()));
            if (totalDealt > 0.0F && attacker.getHealth() < attacker.getMaxHealth() * 0.5F) {
                attacker.heal(totalDealt * 0.5F);
            }
            LilacBossEffects.tryExecuteFlowerGodTarget(attacker, target);
        } else if (damageDealt > 0.0F && attacker.getHealth() < attacker.getMaxHealth() * 0.5F) {
            attacker.heal(damageDealt * 0.5F);
        }
    }

    @Override
    public void failedMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageAttempted) {
        LivingEntity attacker = context.getAttacker();
        LivingEntity target = context.getLivingTarget();
        if (attacker.level().isClientSide() || target == null) {
            return;
        }
        PendingMeleeHit pending = popMatching(target.getUUID());
        if (pending == null || pending.wasInvulnerable() || TraitLevels.weaponLevel(attacker, getId()) <= 0) {
            return;
        }
        float actualHpLost = Math.max(0.0F, pending.preHitHealth() - target.getHealth());
        float remainingTrueDamage = pending.intendedDamage() - actualHpLost;
        if (remainingTrueDamage > 0.001F) {
            LilacBossEffects.applyFlowerGodTrueDamage(attacker, target, remainingTrueDamage);
        }
        float totalDealt = Math.max(0.0F, pending.preHitHealth() - target.getHealth());
        if (totalDealt > 0.0F && attacker.getHealth() < attacker.getMaxHealth() * 0.5F) {
            attacker.heal(totalDealt * 0.5F);
        }
        LilacBossEffects.tryExecuteFlowerGodTarget(attacker, target);
    }

    @Override
    public InteractionResult onToolUse(IToolStackView tool, ModifierEntry modifier, Player player,
                                       InteractionHand hand, InteractionSource source) {
        if (source != InteractionSource.RIGHT_CLICK || !player.isShiftKeyDown() || tool.isBroken()) {
            return InteractionResult.PASS;
        }
        if (player.level() instanceof ServerLevel level) {
            if (tool.getPersistentData().getInt(KEY_COOLDOWN) > 0) {
                return InteractionResult.PASS;
            }
            int traitLevel = Math.max(1, TraitLevels.weaponLevel(player, getId()));
            if (!LilacBossEventHandler.startFlowerGodCharge(level, player, traitLevel)) {
                return InteractionResult.PASS;
            }
            tool.getPersistentData().putInt(KEY_COOLDOWN, COOLDOWN_TICKS);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry modifier, Level world, LivingEntity holder,
                                int itemSlot, boolean isSelected, boolean isCorrectSlot, ItemStack stack) {
        if (!world.isClientSide() && holder != null) {
            int cd = tool.getPersistentData().getInt(KEY_COOLDOWN);
            if (cd > 0) {
                tool.getPersistentData().putInt(KEY_COOLDOWN, cd - 1);
            }
        }
    }
}
