package net.bogdanastro.hollowbeta.client;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

/** Рендерер для существ на ванильных моделях (деревенский житель, паук) с нашей текстурой и масштабом. */
public class SimpleMobRenderer<T extends MobEntity, M extends EntityModel<T>> extends MobEntityRenderer<T, M> {
    private final Identifier texture;
    private final float sx, sy, sz;

    public SimpleMobRenderer(EntityRendererFactory.Context ctx, M model, float shadow, Identifier texture, float sx, float sy, float sz) {
        super(ctx, model, shadow);
        this.texture = texture;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
    }

    @Override
    public Identifier getTexture(T entity) {
        return texture;
    }

    @Override
    protected void scale(T entity, MatrixStack matrices, float amount) {
        matrices.scale(sx, sy, sz);
    }
}
