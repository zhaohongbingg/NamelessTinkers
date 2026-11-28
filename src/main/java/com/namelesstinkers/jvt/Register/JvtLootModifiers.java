package com.namelesstinkers.jvt.Register;

import com.mojang.serialization.Codec;
import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.jvt.loot.EntityExtraDropModifier;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 全局掉落修饰器注册（BOSS 额外掉落等）。 */
public class JvtLootModifiers {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, NamelessTinkers.MODID);

    public static final RegistryObject<Codec<? extends IGlobalLootModifier>> ENTITY_EXTRA_DROP =
            LOOT_MODIFIERS.register("entity_extra_drop", EntityExtraDropModifier.CODEC);
}
