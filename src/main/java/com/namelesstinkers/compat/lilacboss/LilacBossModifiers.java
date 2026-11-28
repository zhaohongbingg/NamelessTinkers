package com.namelesstinkers.compat.lilacboss;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.compat.lilacboss.modifiers.FlowerArmorModifier;
import com.namelesstinkers.compat.lilacboss.modifiers.FlowerGodArmorModifier;
import com.namelesstinkers.compat.lilacboss.modifiers.FlowerGodMeleeModifier;
import com.namelesstinkers.compat.lilacboss.modifiers.FlowerGodRangedModifier;
import com.namelesstinkers.compat.lilacboss.modifiers.FlowerMeleeModifier;
import com.namelesstinkers.compat.lilacboss.modifiers.FlowerRangedModifier;
import com.namelesstinkers.compat.lilacboss.modifiers.OrchidArmorModifier;
import com.namelesstinkers.compat.lilacboss.modifiers.OrchidMeleeModifier;
import com.namelesstinkers.compat.lilacboss.modifiers.OrchidRangedModifier;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;
import slimeknights.tconstruct.library.modifiers.util.StaticModifier;

/**
 * 四季花月录(Four Seasons: Chronicle of Huayue) 联动材料特性注册表。
 * 仅在 {@code lilac_boss} 加载时由 {@link LilacBossCompat#init} 注册。
 */
public final class LilacBossModifiers {

    public static final ModifierDeferredRegister MODIFIERS = ModifierDeferredRegister.create(NamelessTinkers.MODID);

    // 蛰兰 (orchid)
    public static final StaticModifier<OrchidMeleeModifier> orchidMelee =
            MODIFIERS.register("orchid_melee", OrchidMeleeModifier::new);
    public static final StaticModifier<OrchidRangedModifier> orchidRanged =
            MODIFIERS.register("orchid_ranged", OrchidRangedModifier::new);
    public static final StaticModifier<OrchidArmorModifier> orchidArmor =
            MODIFIERS.register("orchid_armor", OrchidArmorModifier::new);

    // 花月 (flower)
    public static final StaticModifier<FlowerMeleeModifier> flowerMelee =
            MODIFIERS.register("flower_melee", FlowerMeleeModifier::new);
    public static final StaticModifier<FlowerRangedModifier> flowerRanged =
            MODIFIERS.register("flower_ranged", FlowerRangedModifier::new);
    public static final StaticModifier<FlowerArmorModifier> flowerArmor =
            MODIFIERS.register("flower_armor", FlowerArmorModifier::new);

    // 花神凤蝶 (flower_god)
    public static final StaticModifier<FlowerGodMeleeModifier> flowerGodMelee =
            MODIFIERS.register("flower_god_melee", FlowerGodMeleeModifier::new);
    public static final StaticModifier<FlowerGodRangedModifier> flowerGodRanged =
            MODIFIERS.register("flower_god_ranged", FlowerGodRangedModifier::new);
    public static final StaticModifier<FlowerGodArmorModifier> flowerGodArmor =
            MODIFIERS.register("flower_god_armor", FlowerGodArmorModifier::new);

    private LilacBossModifiers() {
    }
}
