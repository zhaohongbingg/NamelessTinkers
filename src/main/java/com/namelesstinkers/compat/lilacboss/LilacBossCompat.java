package com.namelesstinkers.compat.lilacboss;

import com.namelesstinkers.compat.lilacboss.entity.LilacBossEntities;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

/**
 * 四季花月录(Four Seasons: Chronicle of Huayue) 软联动入口。
 * <p>
 * 这是"联动而非依赖"：只通过 {@link ModList#isLoaded(String)} 判断，未安装该模组时
 * galtc2 照常运行，也不会留下孤儿流体。
 * <p>
 * 该联动目前只有材料（数据侧）与熔融流体（代码侧）：
 * <ul>
 *   <li>{@code 兰花锭 / 百花锭 / 花神锭} 三个锭属于四季花月录，galtc2 只把它们注册成匠魂材料
 *       （{@code data/galtc2/tinkering/materials/**}）；材料定义带
 *       {@code forge:mod_loaded = lilac_boss}，未装该模组时材料与配方都不会加载。</li>
 *   <li>熔融流体必须由代码注册，未装该模组时注册它们会变成没有对应材料的孤儿流体，
 *       所以和 {@code compat/jerotes/JerotesFluids} 一样，挪到只在该模组存在时才挂到事件总线上的
 *       {@link LilacBossFluids} 里。</li>
 * </ul>
 * 注意：本类与 {@link LilacBossFluids} 都不引用四季花月录的任何类型，所以可以直接加载。
 * 以后若要引用它的类（事件、伤害类型、实体），只能从 {@link #init(IEventBus)} 内部按需加载，
 * 禁止添加 {@code @Mod.EventBusSubscriber} 自动注册。
 */
public final class LilacBossCompat {

    /** 四季花月录主模组 ID */
    public static final String LILAC_BOSS_MOD_ID = "lilac_boss";

    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean active = false;

    private LilacBossCompat() {
    }

    /** 运行环境是否安装了四季花月录 */
    public static boolean isLilacBossLoaded() {
        return ModList.get().isLoaded(LILAC_BOSS_MOD_ID);
    }

    /** 联动是否已经启用（已安装四季花月录 且 init 执行成功） */
    public static boolean isActive() {
        return active;
    }

    /**
     * 在模组构造阶段调用。未安装四季花月录 时直接返回，不注册任何联动内容。
     */
    public static void init(IEventBus modEventBus) {
        if (!isLilacBossLoaded()) {
            LOGGER.info("[nameless_tinkers] 未检测到 四季花月录({})，跳过联动内容。", LILAC_BOSS_MOD_ID);
            return;
        }
        active = true;

        // 注册 兰花 / 百花 / 花神 三个联动材料的熔融流体（未装该模组时不注册，避免孤儿流体）
        LilacBossFluids.register(modEventBus);
        // 注册 9 个联动材料特性、联动实体、网络通道与服务端/客户端事件
        LilacBossModifiers.MODIFIERS.register(modEventBus);
        LilacBossEntities.ENTITIES.register(modEventBus);
        LilacBossNetwork.init();

        MinecraftForge.EVENT_BUS.addListener(LilacBossEventHandler::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(LilacBossEventHandler::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(LilacBossEventHandler::onLivingAttack);
        MinecraftForge.EVENT_BUS.addListener(LilacBossEventHandler::onLivingHurt);
        MinecraftForge.EVENT_BUS.addListener(LilacBossEventHandler::onLivingDamage);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> LilacBossClientEvents.init(modEventBus));

        LOGGER.info("[nameless_tinkers] 已启用 四季花月录 联动：兰花 / 百花 / 花神 三个匠魂材料、熔融流体与 9 项材料特性。");
    }
}
