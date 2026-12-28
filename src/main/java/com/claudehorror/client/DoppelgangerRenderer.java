package com.claudehorror.client;

import com.claudehorror.HorrorMod;
import com.claudehorror.entity.DoppelgangerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** Draws the monster with the skin of its victim and glowing white eyes. */
public class DoppelgangerRenderer extends HumanoidMobRenderer<DoppelgangerEntity, PlayerModel<DoppelgangerEntity>> {
    private static final ResourceLocation EYES = new ResourceLocation(HorrorMod.ID, "textures/entity/eyes.png");

    public DoppelgangerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        addLayer(new Eyes(this));
    }

    @Override
    public ResourceLocation getTextureLocation(DoppelgangerEntity entity) {
        UUID id = entity.getVictim() != null ? entity.getVictim() : entity.getUUID();
        if (Minecraft.getInstance().getConnection() != null) {
            PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(id);
            if (info != null) return info.getSkinLocation();
        }
        return DefaultPlayerSkin.getDefaultSkin(id);
    }

    private static class Eyes extends EyesLayer<DoppelgangerEntity, PlayerModel<DoppelgangerEntity>> {
        Eyes(RenderLayerParent<DoppelgangerEntity, PlayerModel<DoppelgangerEntity>> parent) {
            super(parent);
        }

        @Override
        public RenderType renderType() {
            return RenderType.eyes(EYES);
        }
    }
}
