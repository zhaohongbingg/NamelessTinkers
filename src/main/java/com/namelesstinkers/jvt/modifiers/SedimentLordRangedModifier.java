package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotes.util.Main;
import com.jerotes.jerotes.util.ParticlesUse;
import com.jerotes.jerotesvillage.init.JerotesVillageEntityType;
import com.jerotes.jerotesvillage.init.JerotesVillageSoundEvents;
import com.namelesstinkers.NamelessTinkers;
import com.namelesstinkers.jvt.event.JvtCombatEvents;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;

/**
 * 贵族金属·远程 (sediment_lord_ranged)：
 * 弹射物命中后在目标附近召唤友方沉降守卫协同作战（限时 15 秒，冷却 6 秒）。
 */
public class SedimentLordRangedModifier extends Modifier implements ProjectileHitModifierHook {
    private static final ResourceLocation KEY_ARROW_DONE = NamelessTinkers.loc("sediment_summon_done");
    private static final String KEY_SHOOTER_CD = "nt_sediment_summon_cd";
    private static final int COOLDOWN_TICKS = 120;
    private static final int MINION_LIFETIME_TICKS = 300;
    private static final int MAX_ACTIVE_MINIONS = 4;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.PROJECTILE_HIT);
    }

    @Override
    public boolean onProjectileHitEntity(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                         Projectile projectile, EntityHitResult hit,
                                         @Nullable LivingEntity attacker, @Nullable LivingEntity target) {
        if (attacker == null || target == null || !target.isAlive() || !(projectile.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (target == attacker || attacker.isAlliedTo(target)) {
            return false;
        }
        if (persistentData.getBoolean(KEY_ARROW_DONE)) {
            return false;
        }
        persistentData.putBoolean(KEY_ARROW_DONE, true);
        long now = serverLevel.getGameTime();
        if (now < attacker.getPersistentData().getLong(KEY_SHOOTER_CD)) {
            return false;
        }
        int active = JvtCombatEvents.countActiveMinions(attacker.getUUID());
        if (active >= MAX_ACTIVE_MINIONS) {
            return false;
        }
        int level = Math.max(1, modifier.getLevel());
        int toSpawn = Math.min(MAX_ACTIVE_MINIONS - active, 1 + (level - 1) / 2);
        boolean spawnedAny = false;
        for (int i = 0; i < toSpawn; i++) {
            BlockPos spawnPos = Main.findSpawnPositionNearFillOnBlock(target, 4);
            EntityType<? extends Mob> type = pickMinionType(serverLevel, level);
            Mob minion = type.spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
            if (minion == null) {
                continue;
            }
            Main.conjureAbout(attacker, minion, false);
            Team team = attacker.getTeam();
            if (team instanceof PlayerTeam playerTeam) {
                serverLevel.getScoreboard().addPlayerToTeam(minion.getStringUUID(), playerTeam);
            }
            minion.setTarget(target);
            JvtCombatEvents.registerMinion(serverLevel, minion, attacker.getUUID(), now + MINION_LIFETIME_TICKS);
            ParticlesUse.summonParticle(serverLevel, minion, minion.getX(), minion.getY(), minion.getZ(), 927551, 4416901);
            serverLevel.sendParticles(ParticleTypes.PORTAL, minion.getX(), minion.getY() + 0.8D, minion.getZ(),
                    12, 0.3D, 0.5D, 0.3D, 0.05D);
            spawnedAny = true;
        }
        if (spawnedAny) {
            attacker.getPersistentData().putLong(KEY_SHOOTER_CD, now + COOLDOWN_TICKS);
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    JerotesVillageSoundEvents.SEDIMENT_LORD_LEAD, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return false;
    }

    private static EntityType<? extends Mob> pickMinionType(ServerLevel level, int modLevel) {
        if (modLevel >= 2 && level.getRandom().nextFloat() < 0.25F) {
            return level.getRandom().nextBoolean()
                    ? JerotesVillageEntityType.HEAVY_ARMORED_SEDIMENT_GUARD.get()
                    : JerotesVillageEntityType.SEDIMENT_SOUL_STABILIZER.get();
        }
        return JerotesVillageEntityType.SEDIMENT_GUARD.get();
    }
}
