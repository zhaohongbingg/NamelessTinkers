package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotesvillage.init.JerotesVillageBiomeTypeTags;
import com.jerotes.jerotesvillage.util.OtherEntityFactionFind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

/**
 * 复刻 J村 {@code SerponCombatExecuterEntity.serponStrengthBase()} 的环境/阵营力量倍率计算。
 */
public final class SerponStrengthHelper {

    private SerponStrengthHelper() {
    }

    public static float computeStrength(LivingEntity entity) {
        if (entity == null) {
            return 1.0f;
        }
        Level level = entity.level();
        float strength = 1.0f;
        BlockPos pos = entity.blockPosition();
        Holder<Biome> biome = level.getBiome(pos);

        if (biome.is(JerotesVillageBiomeTypeTags.SERPON_FIND)) {
            strength += 0.5f;
        } else if (biome.is(BiomeTags.SNOW_GOLEM_MELTS)) {
            strength += 0.25f;
        } else if (biome.is(BiomeTags.SPAWNS_SNOW_FOXES)) {
            strength -= 0.5f;
        }

        if (entity.isOnFire() || level.getFluidState(pos).is(FluidTags.LAVA)) {
            strength += 0.25f;
        }

        if (level.isDay()) {
            strength += 0.25f;
        } else if (level.isNight()) {
            strength += 0.15f;
        }

        List<LivingEntity> nearby = level.getEntitiesOfClass(
                LivingEntity.class, entity.getBoundingBox().inflate(16.0));
        int alliesOrBurning = 0;
        for (LivingEntity other : nearby) {
            if (other == entity || !other.isAlive()) {
                continue;
            }
            if (OtherEntityFactionFind.isFactionSerponCombatTeam(other) || other.isOnFire()) {
                alliesOrBurning++;
            }
        }
        if (alliesOrBurning > 0) {
            strength += Math.min(0.5f, alliesOrBurning / 12.0f);
        }

        return Mth.clamp(strength, 0.5f, 2.5f);
    }
}
