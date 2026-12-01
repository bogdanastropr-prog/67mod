package net.bogdanastro.hollowbeta;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.advancement.Advancement;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.UnloadChunkS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.chunk.WorldChunk;

/** Общие «кирпичики» для событий: звук вокруг игрока, скримеры, тонировка, чанки, достижения, Колосс. */
public final class Prim {
    private Prim() {}

    /** Громкость с учётом настройки «громкие звуки». */
    public static float v(float base) {
        return HollowConfig.get().loudSounds ? base : base * 0.4f;
    }

    public static void grant(ServerPlayerEntity p, String id) {
        try {
            Advancement adv = p.getServer().getAdvancementLoader().get(HollowBeta.id(id));
            if (adv != null) p.getAdvancementTracker().grantCriterion(adv, "x");
        } catch (Throwable ignored) {
        }
    }

    /** Позиция относительно игрока: left, right, behind, front, far (случайная далеко), side (слева или справа). */
    public static Vec3d rel(ServerPlayerEntity p, String where, double dist) {
        double yaw = Math.toRadians(p.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double lx = fz, lz = -fx;
        Random r = p.getRandom();
        if (where.equals("side")) where = r.nextBoolean() ? "left" : "right";
        double x = p.getX(), z = p.getZ();
        switch (where) {
            case "left" -> { x += lx * dist; z += lz * dist; }
            case "right" -> { x -= lx * dist; z -= lz * dist; }
            case "behind" -> { x -= fx * dist; z -= fz * dist; }
            case "front" -> { x += fx * dist; z += fz * dist; }
            default -> { double a = r.nextDouble() * Math.PI * 2; x += Math.cos(a) * dist; z += Math.sin(a) * dist; }
        }
        return new Vec3d(x, p.getY() + 1.0, z);
    }

    /** Звук в заданном месте + тихое эхо. */
    public static void snd(ServerPlayerEntity p, SoundEvent s, String where, double dist, float vol, boolean echo) {
        Vec3d at = rel(p, where, dist);
        float pitch = 0.85f + p.getRandom().nextFloat() * 0.3f;
        DreadManager.playTo(p, s, at.x, at.y, at.z, v(vol), pitch);
        if (echo) {
            Vec3d at2 = rel(p, where, dist * 1.7);
            DreadManager.later(10, () -> DreadManager.playTo(p, s, at2.x, at2.y, at2.z, v(vol * 0.4f), pitch * 0.85f));
        }
    }

    public static void tint(ServerPlayerEntity p, int rgb, int ticks) {
        if (HollowConfig.get().tintEffects) Fx.fx(p, Fx.TINT, ticks, rgb);
    }

    /** Скример: картинка + крик + удар. idx = -1 — случайная картинка. */
    public static void jump(ServerPlayerEntity p, int idx, boolean harsh) {
        HollowConfig c = HollowConfig.get();
        SoundEvent[] screams = {ModSounds.SCREAM, ModSounds.SCREAM2, ModSounds.SCREAM3};
        DreadManager.playTo(p, screams[p.getRandom().nextInt(3)], p.getX(), p.getY(), p.getZ(), v(harsh ? 1.0f : 0.7f), 1.0f);
        DreadManager.playTo(p, ModSounds.STINGER, p.getX(), p.getY(), p.getZ(), v(1.0f), 1.0f);
        if (harsh) DreadManager.playTo(p, ModSounds.IMPACT, p.getX(), p.getY(), p.getZ(), v(1.0f), 0.8f);
        if (c.jumpscares) Fx.fx(p, Fx.JUMPSCARE, harsh ? 44 : 28, idx);
    }

    public static void shake(ServerPlayerEntity p, double k) {
        Random r = p.getRandom();
        p.addVelocity((r.nextDouble() - 0.5) * 0.25 * k, 0.10 * k, (r.nextDouble() - 0.5) * 0.25 * k);
        p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
    }

    // ------------------------------------------------------------------ чанки: пропадают только на экране игрока

    public static void vanishChunks(ServerPlayerEntity p, int count, int minD, int maxD, int restoreTicks) {
        if (!HollowConfig.get().chunkVanish || Dimensions.inDimension(p)) return;
        ServerWorld w = p.getServerWorld();
        ChunkPos pc = p.getChunkPos();
        Random r = p.getRandom();
        List<ChunkPos> hidden = new ArrayList<>();
        for (int i = 0; i < count * 3 && hidden.size() < count; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = (minD + r.nextDouble() * (maxD - minD)) / 16.0;
            ChunkPos cp = new ChunkPos(pc.x + (int) Math.round(Math.cos(a) * d), pc.z + (int) Math.round(Math.sin(a) * d));
            if (Math.abs(cp.x - pc.x) <= 2 && Math.abs(cp.z - pc.z) <= 2) continue;
            if (!w.isChunkLoaded(cp.x, cp.z) || hidden.contains(cp)) continue;
            p.networkHandler.sendPacket(new UnloadChunkS2CPacket(cp.x, cp.z));
            hidden.add(cp);
        }
        if (hidden.isEmpty()) return;
        Prim.grant(p, "lost_chunk");
        DreadManager.laterPlayer(restoreTicks, p.getUuid(), pl -> {
            ServerWorld w2 = pl.getServerWorld();
            if (w2 != w) return;
            for (ChunkPos cp : hidden) {
                WorldChunk ch = w2.getChunk(cp.x, cp.z);
                pl.networkHandler.sendPacket(new ChunkDataS2CPacket(ch, w2.getLightingProvider(), null, null));
            }
        });
    }

    // ------------------------------------------------------------------ создание существ

    public static boolean spawnKind(ServerPlayerEntity p, AnomalyEntity.Kind k, double min, double max, boolean behind) {
        if (!HollowConfig.get().anomalyEntities) return false;
        BlockPos at = DreadManager.spawnSpot(p, min, max, behind);
        if (at == null) return false;
        ServerWorld w = p.getServerWorld();
        EntityType<AnomalyEntity> t = ModEntities.ANOMALY.get(k);
        AnomalyEntity e = t.create(w);
        if (e == null) return false;
        e.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getRandom().nextFloat() * 360f, 0f);
        if (k == AnomalyEntity.Kind.NAMELESS) {
            e.setCustomName(Text.literal("Безымянный"));
            e.setCustomNameVisible(false);
        }
        w.spawnEntity(e);
        e.setTarget(p);
        return true;
    }

    public static void joinMessage(ServerPlayerEntity p, String name) {
        p.getServer().getPlayerManager().broadcast(Text.literal(name + " вошёл в игру").formatted(Formatting.YELLOW), false);
    }

    // ------------------------------------------------------------------ МЕГА-событие: Колосс

    public static void colossus(ServerPlayerEntity p) {
        HollowConfig c = HollowConfig.get();
        if (!c.anomalyEntities) return;
        ServerWorld w = p.getServerWorld();
        if (!spawnKind(p, AnomalyEntity.Kind.COLOSSUS, 38, 55, false)) return;
        for (ServerPlayerEntity pl : p.getServer().getPlayerManager().getPlayerList()) {
            if (pl.getServerWorld() != w || pl.squaredDistanceTo(p) > 150.0 * 150.0) continue;
            DreadManager.playTo(pl, ModSounds.MEGA_MUSIC, pl.getX(), pl.getY(), pl.getZ(), v(1.0f), 1.0f);
            DreadManager.playTo(pl, ModSounds.RUMBLE, pl.getX(), pl.getY(), pl.getZ(), v(2.0f), 0.6f);
            tint(pl, 0x8a0000, 700);
            Fx.fx(pl, Fx.GLITCH, 140);
            Fx.fx(pl, Fx.TEXT, 60, 1);
            Fx.title(pl, "ОН ПРОСНУЛСЯ", "земля дрожит", 5, 80, 40);
            pl.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 240, 0, false, false, false));
            Fx.pc(pl, Fx.PC_SHAKE, "");
            Fx.pc(pl, Fx.PC_TITLE, "ОН ПРОСНУЛСЯ");
            grant(pl, "giant");
            for (int i = 0; i < 12; i++) {
                final int k = i;
                DreadManager.laterPlayer(20 + i * 40, pl.getUuid(), q -> {
                    shake(q, 1.0);
                    if (k % 3 == 0) DreadManager.playTo(q, ModSounds.IMPACT, q.getX(), q.getY(), q.getZ(), v(1.4f), 0.5f);
                    if (k % 4 == 0) Fx.fx(q, Fx.PULSE, 30);
                });
            }
        }
        w.setWeather(0, 3600, true, true);
        long t = w.getTimeOfDay() % 24000L;
        if (t < 12500L) w.setTimeOfDay(w.getTimeOfDay() - t + 14000L);
        for (int i = 0; i < 4; i++) {
            final int k = i;
            DreadManager.later(30 + i * 50, () -> {
                double a = Math.random() * Math.PI * 2;
                BlockPos g = Blk.findGround(w, (int) (p.getX() + Math.cos(a) * 40), (int) (p.getZ() + Math.sin(a) * 40));
                if (g == null || !w.isChunkLoaded(g)) return;
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(g.getX() + 0.5, g.getY() + 1, g.getZ() + 0.5);
                    bolt.setCosmetic(true);
                    w.spawnEntity(bolt);
                }
            });
        }
    }
}
