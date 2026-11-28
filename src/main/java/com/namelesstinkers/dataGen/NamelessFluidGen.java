package com.namelesstinkers.dataGen;

import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.compat.aetherdragon.AetherDragonCompat;
import com.namelesstinkers.compat.aetherdragon.AetherDragonFluids;
import com.namelesstinkers.compat.lilacboss.LilacBossCompat;
import com.namelesstinkers.compat.lilacboss.LilacBossFluids;
import com.namelesstinkers.jvt.Register.JvtFluid;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.fluid.texture.AbstractFluidTextureProvider;
import slimeknights.mantle.fluid.texture.FluidTexture;
import slimeknights.mantle.registration.object.FluidObject;

public class NamelessFluidGen extends AbstractFluidTextureProvider {

    public NamelessFluidGen(PackOutput packOutput, @Nullable ExistingFileHelper existingFileHelper) {
        super(packOutput, NamelessTinkers.MODID);
    }

    @Override
    public void addTextures() {
        if (AetherDragonCompat.isLoaded()) {
            this.molten(AetherDragonFluids.molten_shaday, 0xFF2A4A82);
        }

        if (LilacBossCompat.isLilacBossLoaded()) {
            this.texture(LilacBossFluids.moltenOrchid).textures(NamelessTinkers.loc("fluid/molten_orchid/"), false, false);
            this.molten(LilacBossFluids.moltenFlower, 0xFFE4A1BB);
            this.molten(LilacBossFluids.moltenFlowerGod, 0xFF856887);
        }

        this.molten(JvtFluid.molten_villager_metal, 0xFFB06F35);
        this.molten(JvtFluid.molten_qoaiku_metal, 0xFF10AB86);
        this.molten(JvtFluid.molten_serpon_alloy, 0xFFD08405);
        this.molten(JvtFluid.molten_meror, 0xFFC47D89);
        this.molten(JvtFluid.molten_refine_meror, 0xFFCA949D);
        this.molten(JvtFluid.molten_ancient_second_rounder, 0xFF5E9BB0);
        this.molten(JvtFluid.molten_fire_apostle, 0xFFE86A2A);
        this.molten(JvtFluid.molten_mountain_realm, 0xFFC9A227);
        this.molten(JvtFluid.molten_celestial_coilvine, 0xFF4C9A5E);
        this.molten(JvtFluid.molten_sediment_lord, 0xFF9A7534);
        this.molten(JvtFluid.molten_magicka_scale, 0xFF6E5299);
    }

    public FluidTexture.Builder molten(FluidObject<?> fluid, int color) {
        return this.texture(fluid).color(color).textures(NamelessTinkers.loc("fluid/molten/"), false, false);
    }

    @Override
    public String getName() {
        return "Nameless Tinkers Fluid Textures";
    }
}
