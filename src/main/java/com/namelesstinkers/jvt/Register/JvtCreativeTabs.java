package com.namelesstinkers.jvt.Register;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.compat.aetherdragon.AetherDragonCompat;
import com.namelesstinkers.compat.aetherdragon.AetherDragonMetals;
import com.namelesstinkers.compat.jerotes.JerotesCompat;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import slimeknights.mantle.registration.object.MetalItemObject;

/**
 * Nameless Tinkers 专属创造栏（根据已安装的联动模组动态填充金属）。
 */
public class JvtCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NamelessTinkers.MODID);

    /** 本模组专属物品栏 */
    public static final RegistryObject<CreativeModeTab> JVT_TAB = CREATIVE_TABS.register("nameless_tinkers",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nameless_tinkers"))
                    .icon(() -> {
                        if (JerotesCompat.isJerotesLoaded()) {
                            return new ItemStack(JvtMetal.ancient_second_rounder.getIngot());
                        }
                        if (AetherDragonCompat.isLoaded()) {
                            return new ItemStack(AetherDragonMetals.shaday.getIngot());
                        }
                        return new ItemStack(Items.NETHER_STAR);
                    })
                    .displayItems((params, output) -> {
                        if (JerotesCompat.isJerotesLoaded()) {
                            for (MetalItemObject metal : JvtMetal.ALL_METALS) {
                                output.accept(metal.getIngot());
                                output.accept(metal.get());
                                output.accept(metal.getNugget());
                            }
                        }
                        if (AetherDragonCompat.isLoaded()) {
                            output.accept(AetherDragonMetals.shaday.getIngot());
                            output.accept(AetherDragonMetals.shaday.get());
                            output.accept(AetherDragonMetals.shaday.getNugget());
                        }
                    })
                    .build());

    public static void register() {
    }
}
