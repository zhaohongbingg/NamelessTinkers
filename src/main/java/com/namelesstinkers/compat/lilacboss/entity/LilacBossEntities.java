package com.namelesstinkers.compat.lilacboss.entity;

import com.namelesstinkers.NamelessTinkers;
import com.taobao.liyu.lilacboss.entity.PianoShieldEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 四季花月录联动实体注册（仅在 {@code lilac_boss} 加载时挂到事件总线）。
 * <p>
 * 把原模组写在 {@code IronsCompat} 里但本体不依赖铁魔法的实体
 * （五彩飞剑、琴键护盾、光矛黄球）以及玩家分身冲刺实体注册到 {@code galtc2} 名下，
 * 让整合包即使不装铁魔法也能召唤原模组 3D 实体。
 */
public final class LilacBossEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, NamelessTinkers.MODID);

    public static final RegistryObject<EntityType<LilacFiveColorSwordEntity>> FIVE_COLOR_SWORD =
            ENTITIES.register("lilac_five_color_sword", () -> EntityType.Builder
                    .of(LilacFiveColorSwordEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(NamelessTinkers.loc("lilac_five_color_sword").toString()));

    public static final RegistryObject<EntityType<PianoShieldEntity>> PIANO_SHIELD =
            ENTITIES.register("lilac_piano_shield", () -> EntityType.Builder
                    .of(PianoShieldEntity::new, MobCategory.MISC)
                    .sized(1.6F, 2.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(NamelessTinkers.loc("lilac_piano_shield").toString()));

    public static final RegistryObject<EntityType<LilacYellowCondenseOrbEntity>> YELLOW_CONDENSE_ORB =
            ENTITIES.register("lilac_yellow_condense_orb", () -> EntityType.Builder
                    .of(LilacYellowCondenseOrbEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(NamelessTinkers.loc("lilac_yellow_condense_orb").toString()));

    public static final RegistryObject<EntityType<FlowerGodCloneEntity>> FLOWER_GOD_CLONE =
            ENTITIES.register("flower_god_clone", () -> EntityType.Builder
                    .of(FlowerGodCloneEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build(NamelessTinkers.loc("flower_god_clone").toString()));

    public static final RegistryObject<EntityType<LilacMagicFieldEntity>> MAGIC_FIELD =
            ENTITIES.register("lilac_magic_field", () -> EntityType.Builder
                    .of(LilacMagicFieldEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.2F)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build(NamelessTinkers.loc("lilac_magic_field").toString()));

    private LilacBossEntities() {
    }
}
