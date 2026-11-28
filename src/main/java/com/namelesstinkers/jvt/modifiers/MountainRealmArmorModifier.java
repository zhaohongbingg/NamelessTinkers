package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.util.AttackFind;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.ModifyDamageModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InventoryTickModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 镇山大王·防御 (mountain_realm_armor)：
 * <ul>
 *   <li>常驻清除自身缓慢与虚弱；</li>
 *   <li>免疫弹射物伤害；</li>
 *   <li>1/2 概率直接免疫伤害；</li>
 *   <li>未免疫时套用镇山大王同款元素 1/3 减伤与 {@code hurtAbout} 阶梯伤害压缩。</li>
 * </ul>
 */
public class MountainRealmArmorModifier extends Modifier
        implements ModifyDamageModifierHook, InventoryTickModifierHook {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MODIFY_HURT, ModifierHooks.INVENTORY_TICK);
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry modifier, Level world, LivingEntity holder,
                                int itemSlot, boolean isSelected, boolean isCorrectSlot, ItemStack stack) {
        if (world.isClientSide() || !isCorrectSlot || !holder.isAlive()) {
            return;
        }
        EquipmentSlot firstSlot = null;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack s = holder.getItemBySlot(slot);
            if (!s.isEmpty() && ToolStack.isInitialized(s)) {
                ToolStack armor = ToolStack.from(s);
                if (!armor.isBroken() && armor.getModifierLevel(this) > 0) {
                    firstSlot = slot;
                    break;
                }
            }
        }
        if (firstSlot == null || holder.getItemBySlot(firstSlot) != stack) {
            return;
        }
        holder.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        holder.removeEffect(MobEffects.WEAKNESS);
    }

    @Override
    public float modifyDamageTaken(IToolStackView tool, ModifierEntry modifier, EquipmentContext context,
                                   EquipmentSlot slotType, DamageSource source, float amount, boolean isDirect) {
        if (amount <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }
        EquipmentSlot firstSlot = null;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            IToolStackView armor = context.getToolInSlot(slot);
            if (armor != null && !armor.isBroken() && armor.getModifierLevel(this) > 0) {
                firstSlot = slot;
                break;
            }
        }
        if (firstSlot == null || slotType != firstSlot) {
            return amount;
        }

        LivingEntity entity = context.getEntity();
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            if (!entity.level().isClientSide()) {
                entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        JerotesVillageSoundEvents.TYRANT_OF_THE_MOUNTAIN_REALM_BLOCK, SoundSource.PLAYERS, 0.8f, 1.0f);
            }
            return 0.0f;
        }

        if (!entity.level().isClientSide() && entity.getRandom().nextBoolean()) {
            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    JerotesVillageSoundEvents.TYRANT_OF_THE_MOUNTAIN_REALM_BLOCK, SoundSource.PLAYERS, 0.8f, 1.0f);
            return 0.0f;
        }

        if (AttackFind.isFireDamage(source)
                || AttackFind.isColdDamage(source)
                || AttackFind.isLightningDamage(source)
                || AttackFind.isWaterDamage(source)
                || source.is(DamageTypeTags.IS_EXPLOSION)) {
            amount /= 3.0f;
        }

        return hurtAbout(amount, Math.max(1.0f, entity.getMaxHealth()));
    }

    private static float hurtAbout(float dmg, float maxHp) {
        if (dmg < 0.5f) return 0.0f;
        if (dmg < maxHp / 45.0f) return 0.5f;
        if (dmg < maxHp / 18.0f) return maxHp / 45.0f;
        if (dmg < maxHp / 8.0f) return maxHp / 18.0f;
        if (dmg < maxHp / 5.0f) return maxHp / 8.0f;
        if (dmg < maxHp / 3.0f) return maxHp / 5.0f;
        if (dmg < maxHp / 2.0f) return maxHp / 3.0f;
        if (dmg < maxHp / 1.5f) return maxHp / 2.0f;
        return Math.min(dmg * 0.9f, maxHp / 1.5f);
    }
}
