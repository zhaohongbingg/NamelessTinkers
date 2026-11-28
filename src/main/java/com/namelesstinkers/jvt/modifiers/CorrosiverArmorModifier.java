package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.init.JerotesMobEffects;
import com.jerotes.jerotes.util.AttackFind;
import com.jerotes.jerotes.util.EntityAndItemFind;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.namelesstinkers.modifiers.TraitLevels;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

import java.util.List;

/**
 * 蚀龙兽·防御 (corrosiver_armor — 苦寒旋风)：
 * <ul>
 *   <li>常驻免疫冰冻伤害与一定比例魔法抗性；</li>
 *   <li>受击触发「苦寒旋风」：缓降、抗性提升、持续回血、免疫摔落与着火，并每 5 tick 击退周围敌人并施加腐蚀。</li>
 * </ul>
 */
public class CorrosiverArmorModifier extends Modifier
        implements ModifyDamageModifierHook, InventoryTickModifierHook {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };
    private static final String KEY_WIND_TICKS = "nt_corrosiver_wind_ticks";
    private static final String KEY_WIND_CD = "nt_corrosiver_wind_cd";

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MODIFY_HURT, ModifierHooks.INVENTORY_TICK);
    }

    private EquipmentSlot findFirstArmorSlot(EquipmentContext context) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            IToolStackView armor = context.getToolInSlot(slot);
            if (armor != null && !armor.isBroken() && armor.getModifierLevel(this) > 0) {
                return slot;
            }
        }
        return null;
    }

    private EquipmentSlot findFirstArmorSlot(LivingEntity holder) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = holder.getItemBySlot(slot);
            if (!stack.isEmpty() && slimeknights.tconstruct.library.tools.nbt.ToolStack.isInitialized(stack)) {
                slimeknights.tconstruct.library.tools.nbt.ToolStack armor =
                        slimeknights.tconstruct.library.tools.nbt.ToolStack.from(stack);
                if (!armor.isBroken() && armor.getModifierLevel(this) > 0) {
                    return slot;
                }
            }
        }
        return null;
    }

    @Override
    public float modifyDamageTaken(IToolStackView tool, ModifierEntry modifier, EquipmentContext context,
                                   EquipmentSlot slotType, DamageSource source, float amount, boolean isDirect) {
        if (amount <= 0) {
            return amount;
        }
        EquipmentSlot firstSlot = findFirstArmorSlot(context);
        if (firstSlot == null || slotType != firstSlot) {
            return amount;
        }

        LivingEntity entity = context.getEntity();
        if (AttackFind.isColdDamage(source)) {
            return 0.0f;
        }

        CompoundTag data = entity.getPersistentData();
        int windTicks = data.getInt(KEY_WIND_TICKS);
        int cd = data.getInt(KEY_WIND_CD);
        int totalLevel = Math.max(1, TraitLevels.armorLevel(entity, getId()));

        if (windTicks > 0) {
            if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.ON_FIRE)) {
                return 0.0f;
            }
            if (EntityAndItemFind.canSelfResistMagic(source, amount, entity)) {
                amount *= 0.7f;
            }
        } else if (EntityAndItemFind.canSelfResistMagic(source, amount, entity)) {
            amount *= Math.max(0.7f, 1.0f - 0.1f * totalLevel);
        }

        if (!entity.level().isClientSide() && windTicks <= 0 && cd <= 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            data.putInt(KEY_WIND_TICKS, 100 + (totalLevel - 1) * 20);
            data.putInt(KEY_WIND_CD, 240);
            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    JerotesVillageSoundEvents.CORROSIVER_WIND, SoundSource.PLAYERS, 1.2f, 0.9f);
        }
        return amount;
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry modifier, Level world, LivingEntity holder,
                                int itemSlot, boolean isSelected, boolean isCorrectSlot, ItemStack stack) {
        if (world.isClientSide() || !isCorrectSlot || !holder.isAlive()) {
            return;
        }
        if (findFirstArmorSlot(holder) == null) {
            return;
        }
        // 只在对应第一件盔甲的槽位执行一次 tick
        EquipmentSlot first = findFirstArmorSlot(holder);
        if (holder.getItemBySlot(first) != stack) {
            return;
        }

        CompoundTag data = holder.getPersistentData();
        int cd = data.getInt(KEY_WIND_CD);
        if (cd > 0) {
            data.putInt(KEY_WIND_CD, cd - 1);
        }
        int windTicks = data.getInt(KEY_WIND_TICKS);
        if (windTicks <= 0) {
            return;
        }
        data.putInt(KEY_WIND_TICKS, windTicks - 1);

        // 缓降与免疫摔落积蓄
        if (!holder.onGround() && holder.getDeltaMovement().y < 0) {
            holder.setDeltaMovement(holder.getDeltaMovement().multiply(1.0, 0.6, 1.0));
            holder.resetFallDistance();
        }
        holder.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 25, 0, true, false, true));

        if (windTicks % 30 == 0) {
            holder.heal(Math.min(2.0f, holder.getMaxHealth() * 0.05f));
        }

        if (windTicks % 5 == 0 && world instanceof ServerLevel serverLevel) {
            int totalLevel = Math.max(1, TraitLevels.armorLevel(holder, getId()));
            for (int i = 0; i < 16; i++) {
                double angle = (Math.PI * 2.0 * i) / 16.0;
                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                        holder.getX() + Math.cos(angle) * 2.5,
                        holder.getY() + 0.8,
                        holder.getZ() + Math.sin(angle) * 2.5,
                        1, 0.1, 0.2, 0.1, 0.03);
            }

            List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
                    LivingEntity.class, holder.getBoundingBox().inflate(4.5));
            for (LivingEntity living : nearby) {
                if (living == holder || !living.isAlive()
                        || AttackFind.FindCanNotAttack(holder, living)
                        || holder.isAlliedTo(living)) {
                    continue;
                }
                living.addEffect(new MobEffectInstance(
                        JerotesMobEffects.CORROSIVE.get(), 100, Math.min(2, totalLevel - 1)), holder);

                if (!EntityAndItemFind.isNoSpecialKnockback(living.getType())) {
                    double kbRes = living.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null
                            ? living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0.0;
                    double scale = Math.max(0.3, 1.3 - kbRes) / 3.0;
                    living.setOnGround(false);
                    living.setDeltaMovement(living.getDeltaMovement().add(
                            (living.getX() - holder.getX()) * scale * 0.5,
                            0.25 * scale,
                            (living.getZ() - holder.getZ()) * scale * 0.5
                    ));
                    living.hurtMarked = true;
                }
            }
        }
    }
}
