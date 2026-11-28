package com.namelesstinkers.compat.lilacboss.modifiers;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
import com.namelesstinkers.modifiers.TraitLevels;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

/**
 * 蛰兰·近战 (orchid_melee)：
 * <ul>
 *   <li>近战命中附加 5 秒凋零与 5 秒中毒；</li>
 *   <li>Shift + 右键以自身为圆心召唤一圈地刺（冷却 8 秒）。</li>
 * </ul>
 */
public class OrchidMeleeModifier extends Modifier
        implements MeleeHitModifierHook, GeneralInteractionModifierHook, InventoryTickModifierHook {

    private static final ResourceLocation KEY_COOLDOWN = NamelessTinkers.loc("orchid_spike_cooldown");
    private static final int COOLDOWN_TICKS = 160;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MELEE_HIT, ModifierHooks.GENERAL_INTERACT, ModifierHooks.INVENTORY_TICK);
    }

    @Override
    public void afterMeleeHit(IToolStackView tool, ModifierEntry modifier, ToolAttackContext context, float damageDealt) {
        LivingEntity attacker = context.getAttacker();
        LivingEntity target = context.getLivingTarget();
        if (target == null || !target.isAlive() || attacker.level().isClientSide()) {
            return;
        }
        int level = TraitLevels.weaponLevel(attacker, getId());
        if (level <= 0) {
            return;
        }
        int amp = Math.min(2, level - 1);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, amp));
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, amp));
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
            float atk = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            float damage = Math.max(6.0F, atk * (0.9F + 0.15F * traitLevel));
            LilacBossEffects.summonOrchidSpikeRing(level, player, 8 + (traitLevel - 1) * 2, 3.0D, damage);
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
