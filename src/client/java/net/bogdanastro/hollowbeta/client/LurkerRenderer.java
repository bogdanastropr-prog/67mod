package net.bogdanastro.hollowbeta.client;

import net.bogdanastro.hollowbeta.HollowBeta;
import net.bogdanastro.hollowbeta.LurkerEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.SpiderEntityModel;
import net.minecraft.util.Identifier;

public class LurkerRenderer extends MobEntityRenderer<LurkerEntity, SpiderEntityModel<LurkerEntity>> {
    private static final Identifier TEXTURE = HollowBeta.id("textures/entity/lurker.png");

    public LurkerRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new SpiderEntityModel<LurkerEntity>(ctx.getPart(EntityModelLayers.SPIDER)), 0.6f);
    }

    @Override
    public Identifier getTexture(LurkerEntity entity) {
        return TEXTURE;
    }
}
