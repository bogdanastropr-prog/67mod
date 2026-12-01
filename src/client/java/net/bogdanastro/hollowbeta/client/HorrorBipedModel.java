package net.bogdanastro.hollowbeta.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;

/** Гуманоидная модель с перекошенной головой и «не такими» руками. */
public class HorrorBipedModel<T extends LivingEntity> extends BipedEntityModel<T> {
    private final float headRoll;
    private final float armRoll;

    public HorrorBipedModel(ModelPart root, float headRoll, float armRoll) {
        super(root);
        this.headRoll = headRoll;
        this.armRoll = armRoll;
    }

    @Override
    public void setAngles(T e, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        super.setAngles(e, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
        this.head.roll = headRoll;
        this.rightArm.roll = armRoll;
        this.leftArm.roll = -armRoll;
        this.rightArm.pitch *= 0.2f;
        this.leftArm.pitch *= 0.2f;
    }
}
