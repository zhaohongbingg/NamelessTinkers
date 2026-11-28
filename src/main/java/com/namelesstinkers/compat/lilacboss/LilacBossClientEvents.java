package com.namelesstinkers.compat.lilacboss;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.compat.lilacboss.client.FlowerGodCloneRenderer;
import com.namelesstinkers.compat.lilacboss.client.LilacFiveColorSwordRenderer;
import com.namelesstinkers.compat.lilacboss.client.LilacMagicFieldRenderer;
import com.namelesstinkers.compat.lilacboss.client.LilacYellowCondenseOrbRenderer;
import com.namelesstinkers.compat.lilacboss.entity.LilacBossEntities;
import com.namelesstinkers.modifiers.TraitLevels;
import com.mojang.blaze3d.platform.InputConstants;
import com.taobao.liyu.lilacboss.client.render.entity.PianoShieldRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.lwjgl.glfw.GLFW;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 四季花月录软联动客户端事件（仅在 {@code Dist.CLIENT} 且 {@code lilac_boss} 加载时注册）。
 * <ul>
 *   <li>实体渲染器：注册五彩飞剑、琴键护盾、光矛黄球与玩家分身渲染器；</li>
 *   <li>左键空挥：手持「花月」近战武器时发送 {@link LilacBossNetwork#sendBladeAura()}；</li>
 *   <li>按键切换：穿戴「花神凤蝶」护甲时按 {@code K} 键切换范围星坠/光矛开关；</li>
 *   <li>花神冲刺隐身：分身冲刺期间隐藏玩家本体与盔甲模型。</li>
 * </ul>
 */
public final class LilacBossClientEvents {

    public static final KeyMapping TOGGLE_FLOWER_GOD_AURA = new KeyMapping(
            "key." + NamelessTinkers.MODID + ".toggle_flower_god_aura",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories." + NamelessTinkers.MODID
    );

    private static final Set<UUID> DASHING_PLAYERS = ConcurrentHashMap.newKeySet();

    private LilacBossClientEvents() {
    }

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(LilacBossClientEvents::onRegisterKeyMappings);
        modEventBus.addListener(LilacBossClientEvents::onRegisterRenderers);
        MinecraftForge.EVENT_BUS.addListener(LilacBossClientEvents::onLeftClickEmpty);
        MinecraftForge.EVENT_BUS.addListener(LilacBossClientEvents::onKeyInput);
        MinecraftForge.EVENT_BUS.addListener(LilacBossClientEvents::onRenderPlayerPre);
        MinecraftForge.EVENT_BUS.addListener(LilacBossClientEvents::onClientLoggingOut);
    }

    public static void setPlayerDashing(UUID playerId, boolean dashing) {
        if (dashing) {
            DASHING_PLAYERS.add(playerId);
        } else {
            DASHING_PLAYERS.remove(playerId);
        }
    }

    private static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        DASHING_PLAYERS.clear();
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_FLOWER_GOD_AURA);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LilacBossEntities.FIVE_COLOR_SWORD.get(), LilacFiveColorSwordRenderer::new);
        event.registerEntityRenderer(LilacBossEntities.PIANO_SHIELD.get(), PianoShieldRenderer::new);
        event.registerEntityRenderer(LilacBossEntities.YELLOW_CONDENSE_ORB.get(), LilacYellowCondenseOrbRenderer::new);
        event.registerEntityRenderer(LilacBossEntities.FLOWER_GOD_CLONE.get(), FlowerGodCloneRenderer::new);
        event.registerEntityRenderer(LilacBossEntities.MAGIC_FIELD.get(), LilacMagicFieldRenderer::new);
    }

    private static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        Player player = event.getEntity();
        if (player == null || !player.level().isClientSide()) {
            return;
        }
        if (TraitLevels.heldLevel(player, LilacBossModifiers.flowerMelee.getId()) > 0) {
            LilacBossNetwork.sendBladeAura();
        }
    }

    private static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }
        if (TOGGLE_FLOWER_GOD_AURA.consumeClick()) {
            if (TraitLevels.armorLevel(mc.player, LilacBossModifiers.flowerGodArmor.getId()) > 0) {
                LilacBossNetwork.sendToggleFlowerGodAura();
            }
        }
    }

    private static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (DASHING_PLAYERS.contains(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }
}
