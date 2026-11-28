package com.namelesstinkers.compat.lilacboss.client;

import com.namelesstinkers.compat.lilacboss.entity.FlowerGodCloneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 花神冲刺小蝴蝶渲染器：
 * 对齐 {@code ButterflyChargeCloneRenderer}（0.5F 缩放 + {@code butterfly_boss.geo.json} + 半透明发光）。
 */
public class FlowerGodCloneRenderer extends GeoEntityRenderer<FlowerGodCloneEntity> {

    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath("lilac_boss", "geo/butterfly_boss.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/entity/butterfly_boss.png");
    private static final ResourceLocation ANIM = ResourceLocation.fromNamespaceAndPath("lilac_boss", "animations/butterfly_boss.animation.json");

    public FlowerGodCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(FlowerGodCloneEntity animatable) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(FlowerGodCloneEntity animatable) {
                return TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(FlowerGodCloneEntity animatable) {
                return ANIM;
            }
        });
        this.shadowRadius = 0.2F;
    }

    @Override
    public Color getRenderColor(FlowerGodCloneEntity animatable, float partialTick, int packedLight) {
        return Color.ofRGBA(255, 255, 255, 200);
    }

    @Override
    public RenderType getRenderType(FlowerGodCloneEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    protected void applyRotations(FlowerGodCloneEntity animatable, PoseStack poseStack,
                                  float ageInTicks, float rotationYaw, float partialTick) {
        // FlowerGodCloneEntity 是纯 Entity，GeoEntityRenderer.actuallyRender 会传入 lerpBodyRot = 0，
        // 若调用 super.applyRotations 会额外叠加 180° - 0 = 180° 导致朝向反 180°。
        // 此处完全接管 Y 轴朝向旋转（不调用 super），与 ButterflyBossRenderer 保持一致的 180° - yaw。
        float yaw = Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
    }

    @Override
    public void render(FlowerGodCloneEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(0.5F, 0.5F, 0.5F);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0xF000F0);
        poseStack.popPose();
    }
}
