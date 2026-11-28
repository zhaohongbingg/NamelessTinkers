package com.namelesstinkers.compat.aetherdragon;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.jvt.Register.JvtMetal;
import net.minecraft.world.level.material.MapColor;
import slimeknights.mantle.registration.deferred.BlockDeferredRegister;
import slimeknights.mantle.registration.object.MetalItemObject;

/**
 * 天境巨龙联动金属注册（仅在装了 aether_dragon 时注册）。
 */
public final class AetherDragonMetals {

    public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(NamelessTinkers.MODID);

    /** 天镜龙魂（海军蓝 + 琥珀金） */
    public static final MetalItemObject shaday =
            BLOCKS.registerMetal("shaday", JvtMetal.metalBuilder(MapColor.COLOR_BLUE),
                    JvtMetal.BLOCK_ITEM, JvtMetal.ITEM_PROPS);

    private AetherDragonMetals() {
    }
}
