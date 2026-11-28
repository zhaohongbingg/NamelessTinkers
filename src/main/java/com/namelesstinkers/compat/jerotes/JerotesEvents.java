package com.namelesstinkers.compat.jerotes;

import com.jerotes.jerotes.util.AttackFind;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * J村联动的事件侧效果。
 * <p>
 * 目前有两块：
 * <ul>
 *   <li>火系亲和的输出侧：攻击者穿戴带火焰亲和特性(如 {@link FireApostleModifier})的护甲时，
 *       按件数提升其造成的火系伤害</li>
 *   <li>清枫虫群的攻击力：不改 J村 虫群的法术等级，只按原版节奏多咬几口，见 {@link #onLevelTick(TickEvent.LevelTickEvent)}</li>
 * </ul>
 * 仅在 J村 存在时由 {@link JerotesCompat} 注册。
 */
public final class JerotesEvents {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    /**
     * 火系亲和加成的扫描范围：手部 + 护甲。
     * <p>
     * 攻防拆条后，攻击侧的 {@code *_melee} 由材料挂到武器件（{@code melee_harvest} 组），
     * 所以必须把手持槽位也纳入扫描，否则武器上的火系加成读不到。
     */
    private static final EquipmentSlot[] FIRE_AFFINITY_SLOTS = {
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    /** 清枫虫群额外撕咬的间隔（tick）：与 J村 原版虫群「每 5 tick 咬一口」对齐 */
    private static final int BITE_INTERVAL = 5;

    private JerotesEvents() {
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        if (attacker.level().isClientSide() || !AttackFind.isFireDamage(event.getSource())) {
            return;
        }
        float bonus = 0.0f;
        for (EquipmentSlot slot : FIRE_AFFINITY_SLOTS) {
            ItemStack stack = attacker.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ToolStack tool = ToolStack.from(stack);
            for (ModifierEntry entry : tool.getModifierList()) {
                if (entry.getModifier() instanceof FireAffinityModifier fire) {
                    bonus += fire.fireDealtBonus() * entry.getLevel();
                }
            }
        }
        if (bonus > 0.0f) {
            event.setAmount(event.getAmount() * (1.0f + bonus));
        }
    }
}
