package com.namelesstinkers.compat.bomd.entity;

import com.namelesstinkers.NamelessTinkers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 祸乱鬼魅 联动里用到的实体类型注册位。
 * <p>
 * 目前只有 {@code nameless_tinkers:blazing_beam} —— 祐天寺美汐激光的渲染载体（见 {@link BlazingBeamEntity}）。
 * 由 {@code BomdCompat.init} 在确认装了 BOMD 之后挂到 MOD 总线。
 */
public final class BomdEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, NamelessTinkers.MODID);

    /** 激光渲染载体：小包围盒、近距追踪、每 tick 同步（光束会每 tick 移动/变长） */
    public static final RegistryObject<EntityType<BlazingBeamEntity>> BLAZING_BEAM =
            ENTITIES.register("blazing_beam", () -> EntityType.Builder
                    .of(BlazingBeamEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(false)
                    .build(NamelessTinkers.loc("blazing_beam").toString()));

    private BomdEntities() {
    }
}
