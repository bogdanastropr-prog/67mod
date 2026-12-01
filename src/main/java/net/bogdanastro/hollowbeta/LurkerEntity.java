package net.bogdanastro.hollowbeta;

import java.util.EnumSet;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/**
 * Притаившийся — тварь, живущая в темноте. Нападает только на тех, кто стоит в тени,
 * и отступает от света. Факелы, фонари и лампы — твоя защита.
 */
public class LurkerEntity extends HostileEntity {
    private int life = 0;
    private int cooldown = 0;

    public LurkerEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 22.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.36)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new LurkGoal(this));
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, false));
    }

    private int lightAt(BlockPos p) {
        return getWorld().getLightLevel(LightType.BLOCK, p);
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        life++;
        if (cooldown > 0) cooldown--;
        if (life > 1500) discard();
    }

    @Override
    public void checkDespawn() {
        if (getWorld().getClosestPlayer(this, 96.0) == null) discard();
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.BREATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.GLITCH;
    }

    static class LurkGoal extends Goal {
        private final LurkerEntity mob;

        LurkGoal(LurkerEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            return mob.getTarget() != null;
        }

        @Override
        public boolean shouldContinue() {
            return mob.getTarget() != null && mob.getTarget().isAlive();
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            boolean playerInDark = mob.lightAt(t.getBlockPos()) < 6;
            boolean meLit = mob.lightAt(mob.getBlockPos()) >= 8;
            double d = mob.squaredDistanceTo(t);
            if (!playerInDark || meLit) {
                // свет рядом — отступает
                Vec3d away = mob.getPos().subtract(t.getPos()).normalize().multiply(8.0).add(mob.getPos());
                mob.getNavigation().startMovingTo(away.x, away.y, away.z, 1.3);
                return;
            }
            mob.getNavigation().startMovingTo(t, 1.6);
            if (d < 3.0 && mob.cooldown == 0) {
                mob.cooldown = 25;
                t.damage(mob.getDamageSources().mobAttack(mob), 4.0f);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
            }
        }
    }
}
