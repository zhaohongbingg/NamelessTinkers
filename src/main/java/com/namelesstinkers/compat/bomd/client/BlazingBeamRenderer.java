package com.namelesstinkers.compat.bomd.client;

import com.cerbon.bosses_of_mass_destruction.util.VanillaCopies;
import com.cerbon.cerbons_api.api.static_utilities.Vec3Colors;
import com.namelesstinkers.compat.bomd.entity.BlazingBeamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Uses the same geometry, texture, render type and tint as BOMD's Gauntlet laser. */
public class BlazingBeamRenderer extends EntityRenderer<BlazingBeamEntity> {
    private static final ResourceLocation LASER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("bosses_of_mass_destruction", "textures/entity/gauntlet_beam.png");
    private static final RenderType LASER_TYPE = RenderType.entityCutoutNoCull(LASER_TEXTURE);

    public BlazingBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BlazingBeamEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Player shooter = entity.getShooterId().map(entity.level()::getPlayerByUUID).orElse(null);
        if (shooter == null) {
            return;
        }

        // The dispatcher positions the pose at the carrier, but BOMD expects it at the shooter.
        // They can be out of sync when the shooter moves, especially on the local client.
        Vec3 shooterFeet = VanillaCopies.fromLerpedPosition(shooter, 0.0D, partialTick);
        Vec3 carrierPos = new Vec3(
                Mth.lerp(partialTick, entity.xOld, entity.getX()),
                Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ()));
        Vec3 swordOffset = getSwordOffset(shooter, partialTick);
        Vec3 offset = shooterFeet.subtract(carrierPos).add(swordOffset);
        poseStack.pushPose();
        try {
            poseStack.translate(offset.x, offset.y, offset.z);
            // BOMD computes direction from the eyes. Compensate for the moved origin so
            // the rendered beam still ends at the actual hit point.
            VanillaCopies.renderBeam(shooter, entity.getBeamEnd().subtract(swordOffset),
                    entity.getPrevBeamEnd().subtract(swordOffset), partialTick,
                    Vec3Colors.LASER_RED, poseStack, buffer, LASER_TYPE);
        } finally {
            poseStack.popPose();
        }
    }

    /** Approximate the blade origin in the active hand; no dependency on a specific item model. */
    private static Vec3 getSwordOffset(Player shooter, float partialTick) {
        HumanoidArm arm = shooter.getMainArm();
        if (shooter.getUsedItemHand() == InteractionHand.OFF_HAND) {
            arm = arm.getOpposite();
        }
        double side = arm == HumanoidArm.RIGHT ? 1.0D : -1.0D;
        Vec3 forward = shooter.getViewVector(partialTick);
        Vec3 right = Vec3.directionFromRotation(0.0F, shooter.getViewYRot(partialTick) + 90.0F);
        Vec3 up = right.cross(forward);
        return forward.scale(0.85D).add(right.scale(0.42D * side)).subtract(up.scale(0.38D));
    }

    @Override
    public ResourceLocation getTextureLocation(BlazingBeamEntity entity) {
        return LASER_TEXTURE;
    }
}
