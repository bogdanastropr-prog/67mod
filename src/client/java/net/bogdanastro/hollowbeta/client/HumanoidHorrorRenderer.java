package net.bogdanastro.hollowbeta.client;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

/** Общий рендерер для гуманоидных существ мода. */
public class HumanoidHorrorRenderer<T extends MobEntity> extends MobEntityRenderer<T, HorrorBipedModel<T>> {
    private final Identifier texture;
    private final float sx, sy, sz, lift;

    public HumanoidHorrorRenderer(EntityRendererFactory.Context ctx, Identifier texture, float sx, float sy, float sz, float headRoll, float armRoll) {
        this(ctx, texture, sx, sy, sz, headRoll, armRoll, 0.0f);
    }

    public HumanoidHorrorRenderer(EntityRendererFactory.Context ctx, Identifier texture, float sx, float sy, float sz, float headRoll, float armRoll, float lift) {
        super(ctx, new HorrorBipedModel<T>(ctx.getPart(EntityModelLayers.ZOMBIE), headRoll, armRoll), 0.0f);
        this.texture = texture;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.lift = lift;
    }

    @Override
    public Identifier getTexture(T entity) {
        return texture;
    }

    @Override
    protected void scale(T entity, MatrixStack matrices, float amount) {
        matrices.scale(sx, sy, sz);
        if (lift != 0.0f) matrices.translate(0.0, lift, 0.0);
    }
}
