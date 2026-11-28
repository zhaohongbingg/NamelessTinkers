package com.namelesstinkers.compat.lilacboss.client;

import com.namelesstinkers.compat.lilacboss.entity.LilacMagicFieldEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 四季领域渲染器：直接复用 {@code lilac_boss} 的 {@code purple_field.geo.json} 与四种领域贴图。
 */
public class LilacMagicFieldRenderer extends GeoEntityRenderer<LilacMagicFieldEntity> {

    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "geo/purple_field.geo.json");
    private static final ResourceLocation ANIM =
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "animations/purple_field.animation.json");
    private static final ResourceLocation[] TEXTURES = {
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/effect/purple_field.png"),
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/effect/cyan_field.png"),
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/effect/white_field.png"),
            ResourceLocation.fromNamespaceAndPath("lilac_boss", "textures/effect/magenta_field.png")
    };

    public LilacMagicFieldRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(LilacMagicFieldEntity animatable) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(LilacMagicFieldEntity animatable) {
                return TEXTURES[Math.floorMod(animatable.getColorIndex(), TEXTURES.length)];
            }

            @Override
            public ResourceLocation getAnimationResource(LilacMagicFieldEntity animatable) {
                return ANIM;
            }
        });
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(LilacMagicFieldEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}
