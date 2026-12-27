package com.stormlight.mod.client;

import com.stormlight.mod.StormlightMod;
import com.stormlight.mod.entity.IllusionDecoyEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Renders the Lightweaver's Illumination decoy as a glowing, translucent Stormlight apparition.
 */
public class IllusionDecoyRenderer extends HumanoidMobRenderer<IllusionDecoyEntity, HumanoidModel<IllusionDecoyEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(StormlightMod.MODID, "textures/entity/illusion_decoy.png");

    public IllusionDecoyRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.45f);
    }

    @Override
    public ResourceLocation getTextureLocation(IllusionDecoyEntity entity) {
        return TEXTURE;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(IllusionDecoyEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(TEXTURE);
    }
}
