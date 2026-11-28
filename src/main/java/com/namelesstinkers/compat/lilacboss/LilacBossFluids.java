package com.namelesstinkers.compat.lilacboss;

import com.namelesstinkers.NamelessTinkers;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import slimeknights.mantle.registration.deferred.FluidDeferredRegister;
import slimeknights.mantle.registration.object.FlowingFluidObject;
import slimeknights.tconstruct.fluids.block.BurningLiquidBlock;

/**
 * 四季花月录 联动材料的熔融流体。
 * <p>
 * 与 {@link LilacBossCompat} 同一套做法：**只有安装了四季花月录 才注册**。
 * 未安装时这 3 个流体（连同流体方块、桶物品）都不存在，不会留下"没有对应材料的孤儿流体"。
 * 注册入口 {@link #register(IEventBus)} 由 {@link LilacBossCompat#init} 在确认该模组存在后调用，
 * 因此本类里不能出现四季花月录 的类型引用。
 * <p>
 * 温度与 {@code data/galtc2/recipes/{orchid,flower,flower_god}/} 里熔炼 / 材料浇铸的
 * {@code temperature} 保持一致：兰花 1300 / 百花 1400 / 花神 1500。
 * <p>
 * 流体存在与否不影响数据生成的纹理：{@code galtcFluidGen} 里有同样的判断，未装该模组时不会产出
 * 它们的纹理配置，这 3 个 {@code src/generated/resources/assets/galtc2/mantle/fluid_texture/molten_*.json}
 * 是随代码一起提交的固定文件（格式与生成器输出一致，装了四季花月录 再跑 runData 会写出同样的内容）。
 */
public final class LilacBossFluids {

    /** 独立注册器：仅四季花月录 存在时才会挂到 mod 事件总线上 */
    private static final FluidDeferredRegister FLUIDS = new FluidDeferredRegister(NamelessTinkers.MODID);

    /** 三个联动流体的粘度 / 密度（与 galtc2 其它熔融金属同档） */
    private static final int VISCOSITY = 1000;
    private static final int DENSITY = 1400;

    /** 兰花锭（青绿；取自物品贴图主色 #7BB89A） */
    public static final FlowingFluidObject<ForgeFlowingFluid> moltenOrchid =
            create("molten_orchid", 1300, MapColor.COLOR_GREEN, 10, 2.0f);
    /** 百花锭（粉；取自物品贴图主色 #E4A1BB） */
    public static final FlowingFluidObject<ForgeFlowingFluid> moltenFlower =
            create("molten_flower", 1400, MapColor.COLOR_PINK, 10, 2.0f);
    /** 花神锭（紫；取自物品贴图主色 #856887） */
    public static final FlowingFluidObject<ForgeFlowingFluid> moltenFlowerGod =
            create("molten_flower_god", 1500, MapColor.COLOR_PURPLE, 12, 2.5f);

    /** 由 {@link LilacBossCompat#init} 调用（仅四季花月录 存在时） */
    static void register(IEventBus modEventBus) {
        FLUIDS.register(modEventBus);
    }

    private static FluidType.Properties createFluidType(int temperature, int lightLevel, int viscosity, int density) {
        return FluidType.Properties.create()
                .temperature(temperature)
                .lightLevel(lightLevel)
                .viscosity(viscosity)
                .density(density)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
                .canConvertToSource(false)
                .canDrown(true)
                .canExtinguish(false)
                .canHydrate(false)
                .canPushEntity(true)
                .canSwim(true)
                .supportsBoating(false);
    }

    private static FlowingFluidObject<ForgeFlowingFluid> create(String name, int temperature, MapColor mapColor,
                                                                int fireDamage, float damage) {
        return FLUIDS.register(name)
                .type(createFluidType(temperature, 0, VISCOSITY, DENSITY))
                .block(supplier -> new BurningLiquidBlock(supplier,
                        FluidDeferredRegister.createProperties(mapColor, 0), fireDamage, damage))
                .bucket()
                .flowing();
    }

    private LilacBossFluids() {
    }
}
