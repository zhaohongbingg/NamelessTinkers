package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.util.AttackFind;
import com.jerotes.jerotes.util.Main;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.jerotes.jerotesvillage.spell.OtherSpellList;
import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.modifiers.TraitLevels;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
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
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

/**
 * 镇山大王·近战 (mountain_realm_melee)：
 * Shift + 右键释放 J村「荆棘之刺」（冷却 5 秒）。
 */
public class MountainRealmMeleeModifier extends Modifier
        implements GeneralInteractionModifierHook, InventoryTickModifierHook {

    private static final ResourceLocation KEY_COOLDOWN = NamelessTinkers.loc("mountain_thorn_cd");
    private static final int COOLDOWN_TICKS = 100;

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
        if (player.level() instanceof ServerLevel serverLevel) {
            ModDataNBT data = tool.getPersistentData();
            if (data.getInt(KEY_COOLDOWN) > 0) {
                return InteractionResult.PASS;
            }
            Entity looked = Main.getTargetedEntity(player, 32.0, false, false);
            LivingEntity spellTarget = (looked instanceof LivingEntity living
                    && living != player
                    && !AttackFind.FindCanNotAttack(player, living))
                    ? living : player;
            int level = Math.max(1, TraitLevels.weaponLevel(player, getId()));
            int spellLevel = Math.min(6, 3 + level);
            OtherSpellList.ThornSpike(spellLevel, player, spellTarget).spellFindUse();
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    JerotesVillageSoundEvents.MAGIC_THORN_SPIKE, SoundSource.PLAYERS, 1.0f, 1.0f);
            data.putInt(KEY_COOLDOWN, COOLDOWN_TICKS);
            player.swing(hand, true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry modifier, Level world, LivingEntity holder,
                                int itemSlot, boolean isSelected, boolean isCorrectSlot, ItemStack stack) {
        if (!world.isClientSide() && holder != null) {
            ModDataNBT data = tool.getPersistentData();
            int cd = data.getInt(KEY_COOLDOWN);
            if (cd > 0) {
                data.putInt(KEY_COOLDOWN, cd - 1);
            }
        }
    }
}
