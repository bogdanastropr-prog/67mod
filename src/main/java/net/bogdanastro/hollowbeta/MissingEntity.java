package net.bogdanastro.hollowbeta;

import java.util.EnumSet;

import net.minecraft.block.AbstractCandleBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.TorchBlock;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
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
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Отсутствующий: сущность-«дыра» с лицом-текстурой-пропуском.
 * Правило: двигается ТОЛЬКО пока на него не смотрят.
 * Режимы: STALKER — охотится; WATCHER — стоит вдали и пропадает, если подойти/смотреть;
 * BEHIND — возникает за спиной и исчезает, как только обернёшься.
 */
public class MissingEntity extends HostileEntity {
    public static final int STALKER = 0, WATCHER = 1, BEHIND = 2;

    private int mode = STALKER;
    private int watchedTicks = 0;
    private int life = 0;

    public MissingEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 60.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 80.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    public void setMode(int mode) {
        this.mode = mode;
    }

    public int getMode() {
        return mode;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new StalkGoal(this));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 80.0f));
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, false));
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

    /** Смотрит ли viewer на сущность (конус ~55° и прямая видимость). */
    public boolean isWatchedBy(LivingEntity viewer) {
        Vec3d look = viewer.getRotationVec(1.0f).normalize();
        Vec3d to = new Vec3d(getX() - viewer.getX(), getEyeY() - viewer.getEyeY(), getZ() - viewer.getZ());
        double dist = to.length();
        if (dist < 0.001) return true;
        return look.dotProduct(to.multiply(1.0 / dist)) > 0.55 && viewer.canSee(this);
    }

    /** Кооператив: пока на него смотрит хоть один игрок рядом, он замирает. */
    public boolean isWatchedByAnyone() {
        for (PlayerEntity pl : getWorld().getPlayers()) {
            if (pl.isSpectator() || !pl.isAlive() || squaredDistanceTo(pl) > 6400.0) continue;
            if (isWatchedBy(pl)) return true;
        }
        return false;
    }

    public void vanish(SoundEvent sound) {
        World w = getWorld();
        if (!w.isClient) {
            w.playSound(null, getBlockPos(), sound, SoundCategory.HOSTILE, 1.0f, 0.8f);
            discard();
        }
    }

    public void vanish() {
        vanish(ModSounds.STATIC);
    }

    @Override
    public void tick() {
        super.tick();
        World w = getWorld();
        if (w.isClient) return;
        life++;
        LivingEntity target = getTarget();

        if (mode == WATCHER) {
            getNavigation().stop();
            setVelocity(0.0, getVelocity().y, 0.0);
            if (target != null) {
                double d = squaredDistanceTo(target);
                if (isWatchedBy(target)) watchedTicks++;
                if (watchedTicks > 60 || d < 144.0 || life > 600) vanish();
            } else if (life > 100) {
                discard();
            }
        } else if (mode == BEHIND) {
            getNavigation().stop();
            setVelocity(0.0, getVelocity().y, 0.0);
            if (target != null && isWatchedBy(target)) {
                vanish(ModSounds.STINGER);
            } else if (life > 160) {
                discard();
            }
        } else if (age % 30 == 0) {
            snuffLightsAround(5);
        }
    }

    private void snuffLightsAround(int r) {
        World w = getWorld();
        BlockPos c = getBlockPos();
        for (BlockPos p : BlockPos.iterate(c.add(-r, -2, -r), c.add(r, 3, r))) {
            if (w.random.nextFloat() > 0.3f) continue;
            BlockState s = w.getBlockState(p);
            if (s.getBlock() instanceof TorchBlock || s.isOf(Blocks.WALL_TORCH) || s.isOf(Blocks.SOUL_WALL_TORCH)) {
                w.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
                w.playSound(null, p, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.6f, 1.0f);
            } else if (s.getBlock() instanceof AbstractCandleBlock && s.contains(Properties.LIT) && s.get(Properties.LIT)) {
                w.setBlockState(p, s.with(Properties.LIT, false), 3);
            }
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hurt = super.damage(source, amount);
        if (hurt && !getWorld().isClient && source.getAttacker() instanceof PlayerEntity) vanish();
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

    @Override
    protected SoundEvent getAmbientSound() {
        return mode == STALKER ? ModSounds.BREATH : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STATIC;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SCREAM;
    }

    @Override
    protected float getActiveEyeHeight(EntityPose pose, EntityDimensions dimensions) {
        return 2.1f;
    }

    /** Замирает под взглядом, крадётся когда не смотрят, бьёт вплотную. */
    static class StalkGoal extends Goal {
        private final MissingEntity mob;

        StalkGoal(MissingEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            return mob.mode == STALKER && mob.getTarget() != null;
        }

        @Override
        public boolean shouldContinue() {
            return mob.mode == STALKER && mob.getTarget() != null && mob.getTarget().isAlive();
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            double distSq = mob.squaredDistanceTo(target);
            int vanishAfter = Math.max(2, HollowConfig.get().stareVanishSec) * 20;

            if (mob.isWatchedByAnyone()) {
                mob.getNavigation().stop();
                Vec3d v = mob.getVelocity();
                mob.setVelocity(0.0, v.y, 0.0);
                mob.watchedTicks++;
                if (mob.watchedTicks > vanishAfter && distSq > 36.0) mob.vanish();
                return;
            }
            mob.watchedTicks = Math.max(0, mob.watchedTicks - 2);
            mob.getNavigation().startMovingTo(target, distSq > 400.0 ? 1.0 : 1.35);
            if (distSq < 6.25 && target instanceof ServerPlayerEntity sp) {
                DreadManager.onScare(sp, mob);
            }
        }
    }
}
