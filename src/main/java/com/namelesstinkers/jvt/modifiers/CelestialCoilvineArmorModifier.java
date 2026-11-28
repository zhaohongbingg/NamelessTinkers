package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.jerotes.jerotesvillage.spell.OtherSpellList;
import com.namelesstinkers.modifiers.TraitLevels;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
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
 * 盘螺仙蔓·防御 (celestial_coilvine_armor — 枯木逢春与固若金汤)：
 * <ul>
 *   <li>固若金汤：矢弹减伤 75%；受击触发 80% 减伤（{@code / 5}）的固若金汤护体；</li>
 *   <li>枯木逢春：血量跌破阈值时施放 J村「枯木逢春」并附加生命恢复。</li>
 * </ul>
 */
public class CelestialCoilvineArmorModifier extends Modifier
        implements ModifyDamageModifierHook, InventoryTickModifierHook {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };
    private static final String KEY_FORTRESS_TICKS = "nt_coilvine_fortress_ticks";
    private static final String KEY_FORTRESS_CD = "nt_coilvine_fortress_cd";
    private static final String KEY_SPRING_CD = "nt_coilvine_spring_cd";

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MODIFY_HURT, ModifierHooks.INVENTORY_TICK);
    }

    @Override
    public float modifyDamageTaken(IToolStackView tool, ModifierEntry modifier, EquipmentContext context,
                                   EquipmentSlot slotType, DamageSource source, float amount, boolean isDirect) {
        if (amount <= 0) {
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
        CompoundTag data = entity.getPersistentData();
        int totalLevel = Math.max(1, TraitLevels.armorLevel(entity, getId()));

        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (source.getDirectEntity() instanceof AbstractArrow) {
                amount *= 0.25f;
            }

            int fortressTicks = data.getInt(KEY_FORTRESS_TICKS);
            int fortressCd = data.getInt(KEY_FORTRESS_CD);
            if (fortressTicks > 0) {
                amount *= 0.20f;
            } else {
                if (source.getEntity() instanceof Enemy
                        || (source.getEntity() instanceof LivingEntity living && living.getMobType() == MobType.UNDEAD)) {
                    amount *= 0.85f;
                }
                if (!entity.level().isClientSide() && fortressCd <= 0) {
                    data.putInt(KEY_FORTRESS_TICKS, 60 + (totalLevel - 1) * 20);
                    data.putInt(KEY_FORTRESS_CD, 160);
                    amount *= 0.20f;
                    entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                            JerotesVillageSoundEvents.CELESTIAL_COILVINE_BLOCK, SoundSource.PLAYERS, 1.0f, 1.0f);
                    if (entity.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.COMPOSTER,
                                entity.getX(), entity.getY() + 1.0, entity.getZ(),
                                18, 0.5, 0.6, 0.5, 0.05);
                    }
                }
            }
        }

        if (!entity.level().isClientSide()
                && (entity.getHealth() - amount) <= entity.getMaxHealth() * 0.5f
                && data.getInt(KEY_SPRING_CD) <= 0) {
            triggerSpringRejuvenation(entity, data, totalLevel);
        }

        return amount;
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

        CompoundTag data = holder.getPersistentData();
        decrementKey(data, KEY_FORTRESS_TICKS);
        decrementKey(data, KEY_FORTRESS_CD);
        decrementKey(data, KEY_SPRING_CD);

        if (holder.tickCount % 20 == 0
                && holder.getHealth() < holder.getMaxHealth() * 0.7f
                && data.getInt(KEY_SPRING_CD) <= 0) {
            int totalLevel = Math.max(1, TraitLevels.armorLevel(holder, getId()));
            triggerSpringRejuvenation(holder, data, totalLevel);
        }
    }

    private static void triggerSpringRejuvenation(LivingEntity holder, CompoundTag data, int totalLevel) {
        data.putInt(KEY_SPRING_CD, 200);
        int spellLevel = Math.min(6, 3 + totalLevel);
        OtherSpellList.SpringRejuvenation(spellLevel, holder, holder).spellFindUse();
        holder.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
        holder.level().playSound(null, holder.getX(), holder.getY(), holder.getZ(),
                JerotesVillageSoundEvents.CELESTIAL_COILVINE_HEAL, SoundSource.PLAYERS, 1.0f, 1.0f);
        if (holder.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    holder.getX(), holder.getY() + 1.0, holder.getZ(),
                    16, 0.5, 0.6, 0.5, 0.05);
        }
    }

    private static void decrementKey(CompoundTag data, String key) {
        int val = data.getInt(key);
        if (val > 0) {
            data.putInt(key, val - 1);
        }
    }
}
