package com.namelesstinkers.compat.aetherdragon;

import com.namelesstinkers.NamelessTinkers;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import slimeknights.mantle.registration.deferred.FluidDeferredRegister;
import slimeknights.mantle.registration.object.FlowingFluidObject;
import slimeknights.tconstruct.fluids.block.BurningLiquidBlock;

/**
 * 天境巨龙联动流体注册（仅在装了 aether_dragon 时注册）。
 */
public final class AetherDragonFluids {

    public static final FluidDeferredRegister FLUIDS = new FluidDeferredRegister(NamelessTinkers.MODID);

    public static final FlowingFluidObject<ForgeFlowingFluid> molten_shaday =
            FLUIDS.register("molten_shaday")
                    .type(FluidType.Properties.create()
                            .temperature(1400)
                            .lightLevel(0)
                            .viscosity(1000)
                            .density(1400)
                            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
                            .canConvertToSource(false)
                            .canDrown(true)
                            .canExtinguish(false)
                            .canHydrate(false)
                            .canPushEntity(true)
                            .canSwim(true)
                            .supportsBoating(false))
                    .block(supplier -> new BurningLiquidBlock(supplier,
                            FluidDeferredRegister.createProperties(MapColor.COLOR_BLUE, 0), 10, 2.0f))
                    .bucket()
                    .flowing();

    private AetherDragonFluids() {
    }
}
