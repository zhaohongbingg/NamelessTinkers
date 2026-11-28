package com.namelesstinkers.compat.lilacboss.modifiers;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.compat.lilacboss.LilacBossEffects;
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
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InteractionSource;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InventoryTickModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

/**
 * 花月·近战 (flower_melee)：
 * <ul>
 *   <li>左键空挥释放剑气（由客户端发包在服务端生成 {@code BladeAuraEntity}）；</li>
 *   <li>Shift + 右键释放五彩飞剑（无铁魔法时自动回退为回旋斩，冷却 6 秒）。</li>
 * </ul>
 */
public class FlowerMeleeModifier extends Modifier
        implements GeneralInteractionModifierHook, InventoryTickModifierHook {

    private static final ResourceLocation KEY_COOLDOWN = NamelessTinkers.loc("flower_sword_cooldown");
    private static final int COOLDOWN_TICKS = 120;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.GENERAL_INTERACT, ModifierHooks.INVENTORY_TICK);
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
            LilacBossEffects.castFiveColorSwords(level, player, traitLevel);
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
