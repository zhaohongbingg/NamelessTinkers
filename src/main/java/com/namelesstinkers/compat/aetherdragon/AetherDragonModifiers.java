package com.namelesstinkers.compat.aetherdragon;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.compat.aetherdragon.modifiers.ShadayArmor;
import com.namelesstinkers.compat.aetherdragon.modifiers.ShadayModifier;
import com.namelesstinkers.compat.aetherdragon.modifiers.ShadayRangedModifier;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;
import slimeknights.tconstruct.library.modifiers.util.StaticModifier;

/**
 * 天境巨龙联动特性注册（仅在装了 aether_dragon 时注册）。
 */
public final class AetherDragonModifiers {

    public static final ModifierDeferredRegister MODIFIERS =
            ModifierDeferredRegister.create(NamelessTinkers.MODID);

    public static final StaticModifier<ShadayModifier> shaday =
            MODIFIERS.register("shaday", ShadayModifier::new);
    public static final StaticModifier<ShadayRangedModifier> shaday_ranged =
            MODIFIERS.register("shaday_ranged", ShadayRangedModifier::new);
    public static final StaticModifier<ShadayArmor> shaday_armor =
            MODIFIERS.register("shaday_armor", ShadayArmor::new);

    private AetherDragonModifiers() {
    }
}
