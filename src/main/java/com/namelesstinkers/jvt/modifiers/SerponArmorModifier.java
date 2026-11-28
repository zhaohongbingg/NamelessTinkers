package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.util.AttackFind;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.ModifyDamageModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

/**
 * 蛇龙·防御 (serpon_armor)：
 * <ul>
 *   <li>蛇龙同款防御机制：火系减伤 + 随蛇龙力量提升的减伤 + 概率格挡减半（低血量狂暴格挡概率更高）；</li>
 *   <li>致命伤害免疫（由 {@code JvtCombatEvents.onLivingDamage} 结算）：消耗该护甲 25% 耐久免疫致命一击。</li>
 * </ul>
 */
public class SerponArmorModifier extends Modifier implements ModifyDamageModifierHook {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MODIFY_HURT);
    }

    @Override
    public float modifyDamageTaken(IToolStackView tool, ModifierEntry modifier, EquipmentContext context,
                                   EquipmentSlot slotType, DamageSource source, float amount, boolean isDirect) {
        if (amount <= 0) {
            return amount;
        }
        int pieces = 0;
        EquipmentSlot firstSlot = null;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            IToolStackView armor = context.getToolInSlot(slot);
            if (armor != null && !armor.isBroken() && armor.getModifierLevel(this) > 0) {
                pieces++;
                if (firstSlot == null) {
                    firstSlot = slot;
                }
            }
        }
        if (firstSlot == null || slotType != firstSlot) {
            return amount;
        }

        if (AttackFind.isFireDamage(source)) {
            amount *= Math.max(0.2f, 1.0f - 0.10f * pieces);
        }

        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }

        LivingEntity entity = context.getEntity();
        float strength = SerponStrengthHelper.computeStrength(entity);
        float reduction = Math.min(0.45f, 0.08f * pieces * strength);
        amount *= (1.0f - reduction);

        if (!entity.level().isClientSide()) {
            float parryChance = Math.min(0.35f, 0.06f * pieces * strength);
            if (entity.getHealth() <= entity.getMaxHealth() * 0.5f) {
                parryChance = Math.min(0.50f, parryChance * 1.5f);
            }
            if (entity.getRandom().nextFloat() < parryChance) {
                amount *= 0.5f;
                entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        JerotesVillageSoundEvents.SERPON_COMBAT_EXECUTER_BLOCK, SoundSource.PLAYERS, 0.9f, 1.0f);
            }
        }

        return amount;
    }
}
