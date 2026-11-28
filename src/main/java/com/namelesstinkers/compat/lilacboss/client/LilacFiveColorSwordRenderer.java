package com.namelesstinkers.compat.lilacboss.client;

import com.namelesstinkers.compat.lilacboss.entity.LilacFiveColorSwordEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 五彩飞剑渲染器：直接对齐官方 {@code FiveColorSwordRenderer} 的插值旋转与待命滚转。
 */
public class LilacFiveColorSwordRenderer extends GeoEntityRenderer<LilacFiveColorSwordEntity> {

    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath("lilac_boss", "geo/yellow_laser.geo.json");
    private static final ResourceLocation ANIM = ResourceLocation.fromNamespaceAndPath("lilac_boss", "animations/yellow_laser.animation.json");
    private static final ResourceLocation[] TEXTURES = {
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/entity/red_laser.png"),
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/entity/yellow_laser.png"),
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/entity/green_laser.png"),
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/entity/blue_laser.png"),
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/entity/pink_laser.png")
    };

    public LilacFiveColorSwordRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(LilacFiveColorSwordEntity animatable) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(LilacFiveColorSwordEntity animatable) {
                return TEXTURES[Math.floorMod(animatable.getColorIndex(), TEXTURES.length)];
            }

            @Override
            public ResourceLocation getAnimationResource(LilacFiveColorSwordEntity animatable) {
                return ANIM;
            }
        });
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(LilacFiveColorSwordEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    public void render(LilacFiveColorSwordEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float targetYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float targetPitch = Mth.rotLerp(partialTick, entity.xRotO, entity.getXRot());
        if (!entity.smoothRenderRotInit) {
            entity.smoothRenderYaw = targetYaw;
            entity.smoothRenderPitch = targetPitch;
            entity.smoothRenderRotInit = true;
        }
        float alpha = 0.45F;
        entity.smoothRenderYaw = Mth.rotLerp(alpha, entity.smoothRenderYaw, targetYaw);
        entity.smoothRenderPitch = Mth.rotLerp(alpha, entity.smoothRenderPitch, targetPitch);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.smoothRenderYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.smoothRenderPitch));
        if (!entity.hasLaunched()) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0xF000F0);
        poseStack.popPose();
    }
}
