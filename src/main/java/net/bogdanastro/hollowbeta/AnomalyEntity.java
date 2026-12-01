package net.bogdanastro.hollowbeta;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/**
 * Одно общее тело для 14 разных чудовищ и искажённых игроков. Поведение задаёт Kind.
 * Кооператив: «замирание под взглядом» работает от взгляда любого игрока рядом.
 */
public class AnomalyEntity extends HostileEntity {
    public enum Model { BIPED, VILLAGER, SPIDER }
    public enum Behavior { COLOSSUS, FREEZE_STALK, CHARGER, HANGED, DARTER, SOUND_HUNTER, MIRROR, CIRCLER, SHAMBLER, LURK_DARK, STAND_PERSONA }

    public enum Kind {
        COLOSSUS("colossus", "Колосс", Model.BIPED, 3.4f, 3.6f, 3.4f, 1.6f, 6.0f, 400, 0.27, 14, Behavior.COLOSSUS, 0.10f, 0.15f),
        STRETCHED("stretched", "Долговязый", Model.BIPED, 0.8f, 1.95f, 0.8f, 0.6f, 3.7f, 60, 0.30, 8, Behavior.FREEZE_STALK, 0.05f, 0.02f),
        SCREAMER("screamer", "Кричащий", Model.BIPED, 1.0f, 1.05f, 1.0f, 0.6f, 1.95f, 40, 0.42, 9, Behavior.CHARGER, 0.20f, 0.10f),
        HANGED("hanged", "Висельник", Model.BIPED, 1.0f, 1.0f, 1.0f, 0.6f, 1.95f, 20, 0.20, 0, Behavior.HANGED, 0.50f, 0.05f),
        SHADOW("shadow", "Тень", Model.BIPED, 1.0f, 1.1f, 1.0f, 0.6f, 2.0f, 20, 0.50, 0, Behavior.DARTER, 0.0f, 0.0f),
        BLIND("blind", "Слепой", Model.BIPED, 1.0f, 1.0f, 1.0f, 0.6f, 1.95f, 50, 0.38, 8, Behavior.SOUND_HUNTER, 0.35f, 0.10f),
        MIRROR("mirror", "Двойник", Model.BIPED, 1.0f, 1.0f, 1.0f, 0.6f, 1.95f, 20, 0.25, 0, Behavior.MIRROR, 0.0f, 0.0f),
        KID("kid", "Ребёнок", Model.BIPED, 0.62f, 0.62f, 0.62f, 0.4f, 1.2f, 20, 0.40, 0, Behavior.CIRCLER, 0.15f, 0.05f),
        FLESHBAG("fleshbag", "Мясной", Model.VILLAGER, 1.2f, 1.2f, 1.2f, 0.8f, 2.1f, 80, 0.20, 6, Behavior.SHAMBLER, 0.0f, 0.0f),
        CRAWLER("crawler", "Ползун", Model.SPIDER, 1.5f, 1.0f, 1.5f, 1.4f, 0.9f, 30, 0.40, 5, Behavior.LURK_DARK, 0.0f, 0.0f),
        NAMELESS("nameless", "Безымянный", Model.BIPED, 1.0f, 1.0f, 1.0f, 0.6f, 1.95f, 20, 0.25, 0, Behavior.STAND_PERSONA, 0.08f, 0.03f),
        BURNED("burned", "Сожжённый", Model.BIPED, 1.0f, 1.0f, 1.0f, 0.6f, 1.95f, 30, 0.40, 7, Behavior.CHARGER, 0.25f, 0.12f),
        STITCHED("stitched", "Зашитый", Model.BIPED, 1.0f, 1.0f, 1.0f, 0.6f, 1.95f, 20, 0.30, 0, Behavior.CIRCLER, 0.12f, 0.0f),
        DROWNED("drowned", "Утонувший", Model.BIPED, 1.0f, 1.0f, 1.0f, 0.6f, 1.95f, 40, 0.20, 7, Behavior.FREEZE_STALK, 0.30f, 0.15f);

        public final String id, ru;
        public final Model model;
        public final float sx, sy, sz, w, h;
        public final int hp, dmg;
        public final double speed;
        public final Behavior behavior;
        public final float headRoll, armRoll;

        Kind(String id, String ru, Model model, float sx, float sy, float sz, float w, float h, int hp, double speed, int dmg, Behavior b, float headRoll, float armRoll) {
            this.id = id; this.ru = ru; this.model = model; this.sx = sx; this.sy = sy; this.sz = sz; this.w = w; this.h = h;
            this.hp = hp; this.speed = speed; this.dmg = dmg; this.behavior = b; this.headRoll = headRoll; this.armRoll = armRoll;
        }
    }

    private final Kind kind;
    private int life = 0;
    private int watched = 0;
    private int cooldown = 0;
    private int phase = 0;

    public AnomalyEntity(EntityType<? extends HostileEntity> type, World world, Kind kind) {
        super(type, world);
        this.kind = kind;
        this.experiencePoints = 0;
        getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(kind.hp);
        getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(kind.speed);
        setHealth(kind.hp);
    }

    public Kind getKind() {
        return kind;
    }

    public static DefaultAttributeContainer.Builder createAttributes(Kind k) {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, k.hp)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, k.speed)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 90.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, Math.max(1, k.dmg))
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    // ------------------------------------------------------------------ помощники

    private ServerPlayerEntity nearestPlayer(double r) {
        PlayerEntity p = getWorld().getClosestPlayer(this, r);
        return p instanceof ServerPlayerEntity sp && !sp.isSpectator() ? sp : null;
    }

    private boolean viewedBy(PlayerEntity viewer) {
        Vec3d look = viewer.getRotationVec(1.0f).normalize();
        Vec3d to = new Vec3d(getX() - viewer.getX(), getEyeY() - viewer.getEyeY(), getZ() - viewer.getZ());
        double d = to.length();
        return d > 0.01 && look.dotProduct(to.multiply(1.0 / d)) > 0.55 && viewer.canSee(this);
    }

    private boolean viewedByAnyone() {
        for (PlayerEntity pl : getWorld().getPlayers()) {
            if (pl.isSpectator() || !pl.isAlive() || squaredDistanceTo(pl) > 6400.0) continue;
            if (viewedBy(pl)) return true;
        }
        return false;
    }

    private void snd(SoundEvent s, float vol, float pitch) {
        getWorld().playSound(null, getBlockPos(), s, SoundCategory.HOSTILE, Prim.v(vol), pitch);
    }

    private void poof(SoundEvent s) {
        snd(s, 1.0f, 0.9f);
        discard();
    }

    private void hit(ServerPlayerEntity t) {
        if (cooldown > 0 || kind.dmg <= 0) return;
        cooldown = 25;
        t.damage(getDamageSources().mobAttack(this), kind.dmg);
        t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
        Prim.jump(t, kind == Kind.COLOSSUS ? 4 : -1, false);
    }

    private void faceTarget(ServerPlayerEntity t) {
        getLookControl().lookAt(t, 40f, 40f);
    }

    // ------------------------------------------------------------------ поведение

    @Override
    public void tick() {
        super.tick();
        World w = getWorld();
        if (w.isClient) return;
        life++;
        if (cooldown > 0) cooldown--;
        ServerPlayerEntity t = nearestPlayer(90);
        if (t == null) {
            if (life > 200) discard();
            return;
        }
        setTarget(t);
        double d2 = squaredDistanceTo(t);
        switch (kind.behavior) {
            case COLOSSUS -> {
                getNavigation().startMovingTo(t, 1.0);
                if (life % 20 == 0) {
                    snd(ModSounds.RUMBLE, 2.0f, 0.7f);
                    for (PlayerEntity pl : w.getPlayers()) if (pl instanceof ServerPlayerEntity sp && squaredDistanceTo(sp) < 4900.0) Prim.shake(sp, 0.6);
                }
                if (d2 < 60.0) hit(t);
                if (life > 2400) poof(ModSounds.STATIC);
            }
            case FREEZE_STALK -> {
                if (viewedByAnyone()) {
                    getNavigation().stop();
                    setVelocity(0.0, getVelocity().y, 0.0);
                    watched++;
                    if (watched > Math.max(2, HollowConfig.get().stareVanishSec) * 20 && d2 > 36.0) poof(ModSounds.STATIC);
                } else {
                    watched = Math.max(0, watched - 2);
                    getNavigation().startMovingTo(t, d2 > 400 ? 1.0 : 1.3);
                    if (d2 < 5.5) {
                        hit(t);
                        Prim.jump(t, -1, true);
                        discard();
                    }
                }
            }
            case CHARGER -> {
                if (phase == 0) {
                    faceTarget(t);
                    if (d2 < 900.0 && canSee(t)) {
                        phase = 1;
                        snd(ModSounds.SCREAM2, 1.5f, kind == Kind.BURNED ? 0.7f : 1.0f);
                    }
                } else {
                    getNavigation().startMovingTo(t, 1.5);
                    if (d2 < 4.0) hit(t);
                }
                if (life > 1200) poof(ModSounds.STATIC);
            }
            case HANGED -> {
                getNavigation().stop();
                faceTarget(t);
                if (d2 < 49.0 && viewedBy(t)) watched++; else watched = Math.max(0, watched - 1);
                if (watched > 40) {
                    Prim.jump(t, -1, false);
                    poof(ModSounds.SCREECH);
                } else if (d2 < 12.0) poof(ModSounds.STATIC);
                if (life > 1500) discard();
            }
            case DARTER -> {
                if (phase == 0) {
                    phase = 1;
                    Vec3d side = new Vec3d(-(t.getZ() - getZ()), 0, t.getX() - getX()).normalize().multiply(24.0);
                    getNavigation().startMovingTo(getX() + side.x, getY(), getZ() + side.z, 2.4);
                    snd(ModSounds.STATIC, 0.5f, 1.4f);
                }
                if (life > 50) discard();
            }
            case SOUND_HUNTER -> {
                faceTarget(t);
                if (t.isSprinting() && d2 < 3600.0) {
                    getNavigation().startMovingTo(t, 1.8);
                    if (d2 < 4.0) hit(t);
                } else {
                    getNavigation().stop();
                    if (life % 70 == 0) snd(ModSounds.BREATH, 1.0f, 0.8f);
                }
                if (life > 2400) poof(ModSounds.STATIC);
            }
            case MIRROR -> {
                getNavigation().stop();
                faceTarget(t);
                if (d2 < 36.0 || life > 700) poof(ModSounds.GLITCH);
            }
            case CIRCLER -> {
                double ang = Math.atan2(getZ() - t.getZ(), getX() - t.getX()) + 0.45;
                double r = 7.0;
                getNavigation().startMovingTo(t.getX() + Math.cos(ang) * r, t.getY(), t.getZ() + Math.sin(ang) * r, 1.3);
                if (life % 60 == 0) snd(ModSounds.LAUGH, 1.2f, kind == Kind.KID ? 1.1f : 0.8f);
                if (d2 < 9.0) {
                    Prim.jump(t, -1, false);
                    poof(ModSounds.LAUGH);
                }
                if (life > 1200) discard();
            }
            case SHAMBLER -> {
                getNavigation().startMovingTo(t, 0.9);
                if (life % 80 == 0) snd(ModSounds.BREATH, 1.2f, 0.5f);
                if (d2 < 4.0) hit(t);
                if (life > 2400) poof(ModSounds.STATIC);
            }
            case LURK_DARK -> {
                boolean dark = w.getLightLevel(LightType.BLOCK, t.getBlockPos()) < 6;
                boolean lit = w.getLightLevel(LightType.BLOCK, getBlockPos()) >= 8;
                if (!dark || lit) {
                    Vec3d away = getPos().subtract(t.getPos()).normalize().multiply(8.0).add(getPos());
                    getNavigation().startMovingTo(away.x, away.y, away.z, 1.3);
                } else {
                    getNavigation().startMovingTo(t, 1.6);
                    if (d2 < 3.0) hit(t);
                }
                if (life > 1500) discard();
            }
            case STAND_PERSONA -> {
                getNavigation().stop();
                faceTarget(t);
                if (d2 < 9.0) {
                    Prim.jump(t, -1, false);
                    poof(ModSounds.STATIC);
                }
                if (life > 6000) poof(ModSounds.STATIC);
            }
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (kind == Kind.COLOSSUS) return source.isOf(net.minecraft.entity.damage.DamageTypes.GENERIC_KILL) && super.damage(source, amount);
        boolean hurt = super.damage(source, amount);
        if (hurt && !getWorld().isClient && source.getAttacker() instanceof PlayerEntity pl) {
            if (pl instanceof ServerPlayerEntity sp) Prim.jump(sp, -1, false);
            poof(ModSounds.GLITCH);
        }
        return hurt;
    }

    @Override
    public void checkDespawn() {
        if (getWorld().getClosestPlayer(this, 140.0) == null) discard();
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (kind == Kind.COLOSSUS) return;
    }

    @Override
    protected float getActiveEyeHeight(EntityPose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.9f;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return kind == Kind.COLOSSUS && !source.isOf(net.minecraft.entity.damage.DamageTypes.GENERIC_KILL) ? true : super.isInvulnerableTo(source);
    }
}
