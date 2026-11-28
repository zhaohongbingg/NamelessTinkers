package com.namelesstinkers.jvt.modifiers;

import com.jerotes.jerotesvillage.entity.Other.OtherSpell.BiteVinesEntity;
import com.jerotes.jerotesvillage.init.JerotesVillageEntityType;
import com.namelesstinkers.NamelessTinkers;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileHitModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;

/**
 * 镇山大王·远程 (mountain_realm_ranged)：
 * 弹射物命中实体或方块后，在落点周围地面召唤「撕咬藤蔓」（{@link BiteVinesEntity}）。
 */
public class MountainRealmRangedModifier extends Modifier implements ProjectileHitModifierHook {

    private static final ResourceLocation KEY_DONE = NamelessTinkers.loc("mountain_bite_vines_done");

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.PROJECTILE_HIT);
    }

    @Override
    public boolean onProjectileHitEntity(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                         Projectile projectile, EntityHitResult hit,
                                         @Nullable LivingEntity attacker, @Nullable LivingEntity target) {
        Vec3 center = target != null ? target.position()
                : (hit != null ? hit.getLocation() : projectile.position());
        spawnBiteVines(persistentData, modifier, projectile, attacker, center);
        return false;
    }

    @Override
    public void onProjectileHitBlock(ModifierNBT modifiers, ModDataNBT persistentData, ModifierEntry modifier,
                                     Projectile projectile, BlockHitResult hit, @Nullable LivingEntity attacker) {
        Vec3 center = hit != null ? hit.getLocation() : projectile.position();
        spawnBiteVines(persistentData, modifier, projectile, attacker, center);
    }

    private static void spawnBiteVines(ModDataNBT persistentData, ModifierEntry modifier, Projectile projectile,
                                       @Nullable LivingEntity attacker, Vec3 center) {
        if (attacker == null || !(projectile.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (persistentData.getBoolean(KEY_DONE)) {
            return;
        }
        persistentData.putBoolean(KEY_DONE, true);

        int level = Math.max(1, modifier.getLevel());
        int count = 3 + level;
        int spellLevelDamage = 3 + level * 2;
        int baseY = Mth.floor(center.y);

        for (int i = 0; i < count; i++) {
            double x = center.x;
            double z = center.z;
            if (i > 0) {
                double angle = (Math.PI * 2.0 * (i - 1)) / (count - 1)
                        + serverLevel.getRandom().nextDouble() * 0.4;
                double radius = 1.2 + serverLevel.getRandom().nextDouble() * 1.3;
                x += Math.cos(angle) * radius;
                z += Math.sin(angle) * radius;
            }
            double groundY = findGroundY(serverLevel, Mth.floor(x), baseY, Mth.floor(z), center.y);
            BiteVinesEntity vine = JerotesVillageEntityType.BITE_VINES.get().create(serverLevel);
            if (vine == null) {
                continue;
            }
            vine.setOwner(attacker);
            vine.setSpellLevelDamage(spellLevelDamage);
            vine.moveTo(x, groundY, z, serverLevel.getRandom().nextFloat() * 360.0f, 0.0f);
            serverLevel.addFreshEntity(vine);
        }
    }

    private static double findGroundY(ServerLevel level, int x, int startY, int z, double fallbackY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, startY + 2, z);
        for (int dy = 2; dy >= -4; dy--) {
            pos.setY(startY + dy);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                return pos.getY() + 1.0;
            }
        }
        return fallbackY;
    }
}
