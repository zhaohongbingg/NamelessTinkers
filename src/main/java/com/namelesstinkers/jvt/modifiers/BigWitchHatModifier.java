package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.init.JerotesSoundEvents;
import com.jerotes.jerotes.spell.SpellList;
import com.jerotes.jerotes.util.EntityFactionFind;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.ModifyDamageModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

/**
 * 大巫婆之帽(big_witchs_hat)
 * <ul>
 *   <li>受到女巫攻击或魔法伤害（{@code WITCH_RESISTANT_TO}）时减伤 30%；</li>
 *   <li>受击时有概率触发 J村 的「魔法吸收」（基础 35%，每级 +15%，上限 85%）。</li>
 * </ul>
 * 占用升级槽。
 */
public class BigWitchHatModifier extends Modifier implements ModifyDamageModifierHook {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };
    private static final float WITCH_DAMAGE_REDUCTION = 0.3f;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MODIFY_HURT);
    }

    private static boolean isWitchAttacker(Entity entity) {
        return entity instanceof Witch
                || (entity instanceof LivingEntity living && EntityFactionFind.isWitch(living));
    }

    @Override
    public float modifyDamageTaken(IToolStackView tool, ModifierEntry modifier, EquipmentContext context,
                                   EquipmentSlot slotType, DamageSource source, float amount, boolean isDirect) {
        if (amount <= 0) {
            return amount;
        }
        boolean isWitchDamage = source.is(DamageTypeTags.WITCH_RESISTANT_TO)
                || isWitchAttacker(source.getEntity())
                || isWitchAttacker(source.getDirectEntity());
        if (!isWitchDamage) {
            return amount;
        }

        // 只在第一件带此强化的护甲上结算一次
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
        if (!entity.level().isClientSide()) {
            float chance = Math.min(0.85f, 0.35f + 0.15f * Math.max(0, modifier.getLevel() - 1));
            if (entity.getRandom().nextFloat() < chance) {
                if (SpellList.MagicAbsorption(3, entity, entity).spellFindUse()) {
                    entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                            JerotesSoundEvents.MAGIC_MAGIC_ABSORPTION, SoundSource.PLAYERS, 0.8f, 1.0f);
                }
            }
        }
        return amount * (1.0f - WITCH_DAMAGE_REDUCTION);
    }
}
