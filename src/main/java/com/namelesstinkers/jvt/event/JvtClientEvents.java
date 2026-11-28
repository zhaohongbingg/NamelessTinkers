package com.namelesstinkers.jvt.event;

import com.namelesstinkers.jvt.Register.JvtModifier;
import com.namelesstinkers.jvt.network.JvtNetwork;
import com.namelesstinkers.modifiers.TraitLevels;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * J村联动客户端交互事件（仅在 {@code Dist.CLIENT} 且 {@code jerotesvillage} 加载时注册）。
 * <p>
 * 盘螺仙蔓近战特性：左键空挥时向服务端发包触发大范围连斩叶片横扫。
 */
public final class JvtClientEvents {

    private JvtClientEvents() {
    }

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        Player player = event.getEntity();
        if (player == null || !player.level().isClientSide()) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.isEmpty() || !ToolStack.isInitialized(mainHand)) {
            return;
        }
        ToolStack tool = ToolStack.from(mainHand);
        if (tool.isBroken()) {
            return;
        }
        if (TraitLevels.heldLevel(player, JvtModifier.celestialCoilvineMelee.getId()) > 0) {
            JvtNetwork.sendCoilvineSweep();
        }
    }
}
