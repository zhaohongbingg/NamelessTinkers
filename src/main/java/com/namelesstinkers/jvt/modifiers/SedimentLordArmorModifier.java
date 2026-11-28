package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * 贵族金属·防御 (sediment_lord_armor)：
 * 摔落伤害降至 1/3；手持武器时按件数概率格挡并开启 5 tick 半伤窗口；常驻按件数提供最高 40% 减伤。
 */
public class SedimentLordArmorModifier extends Modifier
        implements ModifyDamageModifierHook, InventoryTickModifierHook {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private static final String KEY_BLOCK_TICK = "nt_sediment_block_tick";

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MODIFY_HURT, ModifierHooks.INVENTORY_TICK);
    }

    @Override
    public float modifyDamageTaken(IToolStackView tool, ModifierEntry modifier, EquipmentContext context,
                                   EquipmentSlot slotType, DamageSource source, float amount, boolean isDirect) {
        if (amount <= 0.0F) {
            return amount;
        }
        int pieces = 0;
        EquipmentSlot firstSlot = null;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            IToolStackView armor = context.getToolInSlot(slot);
            if (armor == null || armor.isBroken() || armor.getModifierLevel(this) <= 0) {
                continue;
            }
            pieces++;
            if (firstSlot == null) {
                firstSlot = slot;
            }
        }
        if (firstSlot == null || slotType != firstSlot) {
            return amount;
        }
        if (source.is(DamageTypeTags.IS_FALL)) {
            amount /= 3.0F;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }
        LivingEntity entity = context.getEntity();
        CompoundTag data = entity.getPersistentData();
        if (data.getInt(KEY_BLOCK_TICK) > 0) {
            return amount * 0.5F;
        }
        if (!entity.level().isClientSide() && !entity.getMainHandItem().isEmpty()) {
            double attack = entity.getAttribute(Attributes.ATTACK_DAMAGE) != null
                    ? entity.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1.0D;
            int pool = Math.max(2, (int) (attack * 10.0D * (0.25D * pieces)));
            if (pool > 1 && entity.getRandom().nextInt(1, pool) > amount * 3.5D) {
                data.putInt(KEY_BLOCK_TICK, 5);
                entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        JerotesVillageSoundEvents.SEDIMENT_LORD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
                return 0.0F;
            }
        }
        float baseReduction = Math.min(0.4F, 0.1F * pieces);
        return amount * (1.0F - baseReduction);
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry modifier, Level world,
                                LivingEntity holder, int itemSlot, boolean isSelected, boolean isCorrectSlot,
                                ItemStack stack) {
        if (world.isClientSide() || !isCorrectSlot || !holder.isAlive()) {
            return;
        }
        EquipmentSlot firstSlot = null;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack worn = holder.getItemBySlot(slot);
            if (worn.isEmpty() || !ToolStack.isInitialized(worn)) {
                continue;
            }
            ToolStack armor = ToolStack.from(worn);
            if (armor.isBroken() || armor.getModifierLevel(this) <= 0) {
                continue;
            }
            firstSlot = slot;
            break;
        }
        if (firstSlot == null || holder.getItemBySlot(firstSlot) != stack) {
            return;
        }
        CompoundTag data = holder.getPersistentData();
        int blockTick = data.getInt(KEY_BLOCK_TICK);
        if (blockTick > 0) {
            data.putInt(KEY_BLOCK_TICK, blockTick - 1);
        }
    }
}
