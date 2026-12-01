package net.bogdanastro.hollowbeta;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Искажённый тестировщик — «обычный игрок», с которым что-то не так.
 * STAND: стоит спиной к игроку; подойдёшь — медленно оборачивается и исчезает с криком.
 * MIMIC: идёт по твоим следам с задержкой в несколько секунд; смотришь на него — исчезает;
 *        подпустишь вплотную — резкий скример (без урона).
 */
public class TesterEntity extends HostileEntity {
    public static final int STAND = 0, MIMIC = 1;

    private int mode = STAND;
    private int life = 0;
    private int turnTicks = 0;
    private int watchedTicks = 0;

    public TesterEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0);
    }

    public void setMode(int m) {
        this.mode = m;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 24.0f));
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Mode", mode);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        mode = nbt.getInt("Mode");
    }

    private void poof(SoundEvent s) {
        getWorld().playSound(null, getBlockPos(), s, SoundCategory.HOSTILE, 1.0f, 0.9f);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        World w = getWorld();
        if (w.isClient) return;
        life++;
        PlayerEntity near = w.getClosestPlayer(this, 40.0);
        if (near == null) {
            if (life > 200) discard();
            return;
        }
        if (mode == STAND) {
            getNavigation().stop();
            if (squaredDistanceTo(near) < 36.0) {
                turnTicks++;
                if (turnTicks > 50) {
                    if (near instanceof ServerPlayerEntity sp) {
                        DreadManager.playTo(sp, ModSounds.SCREAM, getX(), getY() + 1, getZ(), 0.6f, 0.7f);
                        Fx.fx(sp, Fx.GLITCH, 30);
                    }
                    poof(ModSounds.STATIC);
                }
            } else {
                // пока далеко — не смотрит на игрока
                setHeadYaw(getBodyYaw());
            }
            if (life > 1800) discard();
        } else {
            Vec3d tp = DreadManager.trailPoint(near.getUuid(), 100);
            if (tp != null) getNavigation().startMovingTo(tp.x, tp.y, tp.z, 1.0);
            if (near instanceof ServerPlayerEntity sp) {
                double d = squaredDistanceTo(sp);
                boolean seen = seenBy(sp);
                if (seen) watchedTicks++; else watchedTicks = Math.max(0, watchedTicks - 1);
                if (watchedTicks > 40) poof(ModSounds.STATIC);
                if (d < 6.0) {
                    DreadManager.jumpscare(sp, false);
                    poof(ModSounds.STINGER);
                }
            }
            if (life > 1500) discard();
        }
    }

    private boolean seenBy(PlayerEntity p) {
        Vec3d l = p.getRotationVec(1.0f).normalize();
        Vec3d t = new Vec3d(getX() - p.getX(), getEyeY() - p.getEyeY(), getZ() - p.getZ());
        double d = t.length();
        return d > 0.01 && l.dotProduct(t.multiply(1.0 / d)) > 0.6 && p.canSee(this);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hurt = super.damage(source, amount);
        if (hurt && !getWorld().isClient) poof(ModSounds.GLITCH);
        return hurt;
    }

    @Override
    public void checkDespawn() {
        if (getWorld().getClosestPlayer(this, 128.0) == null) discard();
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}
}
