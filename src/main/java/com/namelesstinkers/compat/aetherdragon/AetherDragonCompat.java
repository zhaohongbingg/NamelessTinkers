package com.namelesstinkers.compat.aetherdragon;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;

/**
 * 天境巨龙(Aether Dragon) 软联动入口 —— 天镜龙魂 (shaday) 材料、流体与龙系特性。
 */
public final class AetherDragonCompat {

    /** 天境巨龙 modid */
    public static final String MOD_ID = "aether_dragon";

    private AetherDragonCompat() {
    }

    /** 运行环境是否装了天境巨龙 */
    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    public static void init(IEventBus modEventBus) {
        if (!isLoaded()) {
            return;
        }
        AetherDragonMetals.BLOCKS.register(modEventBus);
        AetherDragonFluids.FLUIDS.register(modEventBus);
        AetherDragonModifiers.MODIFIERS.register(modEventBus);
    }
}
