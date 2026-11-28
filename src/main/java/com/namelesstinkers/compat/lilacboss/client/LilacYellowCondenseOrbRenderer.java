package com.namelesstinkers.compat.lilacboss.client;

import com.namelesstinkers.compat.lilacboss.entity.LilacYellowCondenseOrbEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 光矛/凝光球渲染器：直接复用 {@code lilac_boss} 的 {@code condense.geo.json} 与 {@code condense2.png}。
 */
public class LilacYellowCondenseOrbRenderer extends GeoEntityRenderer<LilacYellowCondenseOrbEntity> {

    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath("lilac_boss", "geo/condense.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/entity/condense2.png");
    private static final ResourceLocation ANIM = ResourceLocation.fromNamespaceAndPath("lilac_boss", "animations/condense.animation.json");

    public LilacYellowCondenseOrbRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(LilacYellowCondenseOrbEntity animatable) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(LilacYellowCondenseOrbEntity animatable) {
                return TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(LilacYellowCondenseOrbEntity animatable) {
                return ANIM;
            }
        });
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(LilacYellowCondenseOrbEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}
