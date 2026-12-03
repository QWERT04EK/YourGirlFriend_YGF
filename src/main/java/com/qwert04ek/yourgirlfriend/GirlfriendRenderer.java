package com.qwert04ek.yourgirlfriend;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GirlfriendRenderer extends HumanoidMobRenderer<GirlfriendEntity, PlayerModel<GirlfriendEntity>> {
    private static final ResourceLocation DEFAULT_SKIN = new ResourceLocation(YourGirlFriendMod.MOD_ID, "textures/entity/girlfriend.png");

    public GirlfriendRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(GirlfriendEntity entity) {
        return DEFAULT_SKIN;
    }
}
