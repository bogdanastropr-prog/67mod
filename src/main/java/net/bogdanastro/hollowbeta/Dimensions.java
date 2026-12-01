package net.bogdanastro.hollowbeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/** Переходы между мирами, подбедрочная бесконечность, амбиент измерений и сценарий библиотеки. */
public final class Dimensions {
    private Dimensions() {}

    private record Return(RegistryKey<World> world, double x, double y, double z) {}

    private static final Map<UUID, Return> RETURN = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();
    private static final Map<UUID, Integer> LIB_TICKS = new HashMap<>();
    private static final Map<UUID, BlockPos> DOOR = new HashMap<>();
    private static final Map<UUID, Integer> DEPTH = new HashMap<>();
    private static final Map<UUID, Boolean> SCARING = new HashMap<>();

    public static void init() {
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            DimSpec s = specOf(world);
            if (s == null) return;
            try {
                Painters.paint(chunk, s);
            } catch (Throwable t) {
                System.err.println("[HollowBeta] ошибка при рисовании чанка в " + s.id + ": " + t);
            }
        });
    }

    public static DimSpec specOf(World w) {
        Identifier id = w.getRegistryKey().getValue();
        if (!HollowBeta.MOD_ID.equals(id.getNamespace())) return null;
        return DimSpecs.byId(id.getPath());
    }

    public static boolean inDimension(ServerPlayerEntity p) {
        return specOf(p.getServerWorld()) != null;
    }

    // ------------------------------------------------------------------ переходы

    private static int[] arrivalBase(DimSpec s) {
        return s.pattern == DimSpec.Pattern.CITY ? new int[]{2, 2} : new int[]{8, 8};
    }

    private static double arrivalY(ServerWorld w, DimSpec s, int[] xz) {
        if (s.pattern == DimSpec.Pattern.CAVE) return s.floorY + s.h - 2;
        int top = s.indoor ? s.floorY + Math.max(s.h - 1, 2) : s.floorY + 40;
        for (int y = top; y > 1; y--) {
            BlockState b = w.getBlockState(new BlockPos(xz[0], y, xz[1]));
            if (!b.isAir()) return y + 1;
        }
        return s.floorY + 1;
    }

    /** Подбирает свободную колонну рядом с базовой точкой появления. */
    private static double[] findArrival(ServerWorld w, DimSpec s) {
        int[] base = arrivalBase(s);
        if (s.pattern == DimSpec.Pattern.CAVE) return new double[]{8.5, s.floorY + s.h - 2, 8.5};
        int top = s.indoor ? s.floorY + Math.max(s.h - 1, 2) : s.floorY + 40;
        for (int r = 0; r <= 6; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                int x = base[0] + dx, z = base[1] + dz;
                if (x < 1 || x > 14 || z < 1 || z > 14) continue;
                for (int y = top; y > 1; y--) {
                    BlockState b = w.getBlockState(new BlockPos(x, y, z));
                    if (b.isAir()) continue;
                    if (!b.getFluidState().isEmpty()) return new double[]{x + 0.5, y + 1, z + 0.5};   // поверхность воды
                    if (w.getBlockState(new BlockPos(x, y + 1, z)).isAir() && w.getBlockState(new BlockPos(x, y + 2, z)).isAir()) {
                        return new double[]{x + 0.5, y + 1, z + 0.5};
                    }
                    break;
                }
            }
        }
        return new double[]{base[0] + 0.5, arrivalY(w, s, base), base[1] + 0.5};
    }

    private static ServerWorld worldOf(MinecraftServer server, String id) {
        return server.getWorld(RegistryKey.of(RegistryKeys.WORLD, HollowBeta.id(id)));
    }

    /** from == null — переход без запоминания места возврата (падение под бедрок). */
    public static boolean enter(ServerPlayerEntity p, DimSpec spec, BlockPos from) {
        HollowConfig cfg = HollowConfig.get();
        if (!cfg.enabled || !cfg.dimensions) return false;
        long now = System.currentTimeMillis();
        Long cd = COOLDOWN.get(p.getUuid());
        if (cd != null && now < cd) return false;
        MinecraftServer server = p.getServer();
        ServerWorld target = worldOf(server, spec.id);
        if (target == null) {
            p.sendMessage(Text.literal("Измерение «" + spec.name + "» не загрузилось.").formatted(Formatting.DARK_GRAY));
            return false;
        }
        COOLDOWN.put(p.getUuid(), now + 6000);
        if (from != null && !inDimension(p)) {
            RETURN.put(p.getUuid(), new Return(p.getServerWorld().getRegistryKey(), p.getX(), p.getY(), p.getZ()));
        }
        target.getChunk(0, 0);
        double[] a = findArrival(target, spec);
        p.teleport(target, a[0], a[1], a[2], p.getYaw(), 0f);
        p.fallDistance = 0f;
        if (spec.isUnder()) p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 400, 0, false, false, false));
        Fx.title(p, spec.name, spec.isUnder() ? "глубина " + depthText(p) : "", 10, 60, 25);
        DreadManager.playTo(p, ModSounds.DRONE, a[0], a[1], a[2], 0.8f, 0.8f);
        if (spec.isLibrary()) {
            LIB_TICKS.put(p.getUuid(), 0);
            DOOR.remove(p.getUuid());
            Prim.grant(p, "library");
        }
        switch (spec.id) {
            case "yellow" -> Prim.grant(p, "yellow");
            case "pool" -> Prim.grant(p, "pool");
            case "under_2" -> Prim.grant(p, "deeper");
            default -> {}
        }
        return true;
    }

    private static String depthText(ServerPlayerEntity p) {
        return "-" + (64 + DEPTH.getOrDefault(p.getUuid(), 0) * 196 + p.getRandom().nextInt(90));
    }

    public static void leave(ServerPlayerEntity p) {
        long now = System.currentTimeMillis();
        Long cd = COOLDOWN.get(p.getUuid());
        if (cd != null && now < cd) return;
        COOLDOWN.put(p.getUuid(), now + 6000);
        MinecraftServer server = p.getServer();
        Return r = RETURN.remove(p.getUuid());
        ServerWorld w = r != null ? server.getWorld(r.world()) : null;
        double x, y, z;
        if (r != null && w != null) {
            x = r.x(); y = r.y() + 0.2; z = r.z();
        } else {
            w = server.getOverworld();
            BlockPos sp = w.getSpawnPos();
            w.getChunk(sp.getX() >> 4, sp.getZ() >> 4);
            x = sp.getX() + 0.5;
            z = sp.getZ() + 0.5;
            y = w.getTopY(Heightmap.Type.MOTION_BLOCKING, sp.getX(), sp.getZ()) + 0.5;
        }
        p.teleport(w, x, y, z, p.getYaw(), 0f);
        p.fallDistance = 0f;
        LIB_TICKS.remove(p.getUuid());
        DOOR.remove(p.getUuid());
        Prim.grant(p, "exit");
        DreadManager.playTo(p, ModSounds.BELL, x, y, z, 1.0f, 0.5f);
        p.sendMessage(Text.literal("Ты вышел. Но не весь.").formatted(Formatting.DARK_GRAY));
    }

    // ------------------------------------------------------------------ каждый тик

    public static void tickFast(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        DimSpec s = specOf(w);
        if (s == null) {
            if (w.getRegistryKey() == World.OVERWORLD && p.getY() < w.getBottomY() - 3 && !p.isCreative() && !p.isSpectator()) {
                fall(p, -1);
            }
            return;
        }
        if (p.getY() < -3) {
            if (s.isUnder()) fall(p, Integer.parseInt(s.id.substring(6)) - 1);
            else {
                double[] a = findArrival(w, s);
                p.teleport(w, a[0], a[1], a[2], p.getYaw(), 0f);
            }
            return;
        }
        BlockPos door = DOOR.get(p.getUuid());
        if (door != null && !SCARING.containsKey(p.getUuid())) {
            Vec3d eye = p.getEyePos();
            Vec3d to = new Vec3d(door.getX() + 0.5 - eye.x, door.getY() + 1.0 - eye.y, door.getZ() + 0.5 - eye.z);
            double d = to.length();
            if (d < 18 && d > 0.5 && p.getRotationVec(1.0f).dotProduct(to.multiply(1.0 / d)) > 0.72) doorScare(p);
        }
    }

    /** Падение: level — индекс подбедрочного уровня (0..5), -1 — из обычного мира. */
    private static void fall(ServerPlayerEntity p, int level) {
        int next = level + 1;
        if (next >= 6) {
            next = 0;
            DEPTH.merge(p.getUuid(), 1, Integer::sum);
        }
        DimSpec s = DimSpecs.byId("under_" + (next + 1));
        if (s == null) return;
        COOLDOWN.remove(p.getUuid());
        if (enter(p, s, null)) {
            p.sendMessage(Text.literal("Глубина: " + depthText(p) + ". Под бедроком тоже есть пол.").formatted(Formatting.DARK_GRAY), true);
            if (DEPTH.getOrDefault(p.getUuid(), 0) >= 1) Prim.grant(p, "deeper");
        }
    }

    // ------------------------------------------------------------------ каждую секунду

    private static SoundEvent ambSound(DimSpec.Amb a) {
        return switch (a) {
            case BUZZ -> ModSounds.BUZZ;
            case DRIP -> ModSounds.DRIP;
            case HUM, DRONE -> ModSounds.DRONE;
            case RADIO -> ModSounds.RADIO;
            case BELLS -> ModSounds.BELL;
            case WIND -> ModSounds.WIND;
            case TINNITUS -> ModSounds.TINNITUS;
            case WHISPERS -> ModSounds.WHISPER;
            case HEART -> ModSounds.HEARTBEAT;
            case MUZAK, MUSICBOX -> ModSounds.MUSICBOX;
            case CREAK -> ModSounds.CREAK;
            case KNOCKS -> ModSounds.KNOCK;
            case BREATHING -> ModSounds.BREATH;
            case GLITCH -> ModSounds.GLITCH;
            case RUMBLE -> ModSounds.RUMBLE;
            default -> ModSounds.DRONE;
        };
    }

    public static void tickSecond(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        DimSpec s = specOf(w);
        if (s == null) return;
        Random r = p.getRandom();
        double a = r.nextDouble() * Math.PI * 2;
        double d = 6 + r.nextDouble() * 16;
        if (r.nextInt(5) == 0) {
            DreadManager.playTo(p, ambSound(s.amb), p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d, Prim.v(1.2f), 0.8f + r.nextFloat() * 0.3f);
        }
        if (s.amb == DimSpec.Amb.ECHO || s.amb == DimSpec.Amb.KNOCKS || s.amb == DimSpec.Amb.LIBRARY || s.amb == DimSpec.Amb.CREAK) {
            if (r.nextInt(s.isLibrary() ? 3 : 8) == 0) footsteps(p, 3 + r.nextInt(6));
        }
        if (s.indoor && r.nextInt(30) == 0) {
            DreadManager.playTo(p, ModSounds.SHELF, p.getX() + Math.cos(a) * 30, p.getY(), p.getZ() + Math.sin(a) * 30, Prim.v(1.6f), 0.7f);
        }
        if (s.isLibrary()) libraryTick(p, s);
    }

    // ------------------------------------------------------------------ библиотека

    private static void libraryTick(ServerPlayerEntity p, DimSpec s) {
        int t = LIB_TICKS.merge(p.getUuid(), 20, Integer::sum);
        // тихий гул, по которому можно найти выход
        if (t % 200 == 0) {
            int[] ex = s.exitChunk();
            double x = ex[0] * 16 + 8.5, z = ex[1] * 16 + 8.5;
            DreadManager.playTo(p, ModSounds.TINNITUS, x, s.floorY + 2, z, 3.0f, 0.6f);
        }
        if (t == 6000 && !DOOR.containsKey(p.getUuid())) spawnDoorBehind(p, s);
        if (t > 6000 && t % 100 == 0 && DOOR.containsKey(p.getUuid())) {
            BlockPos d = DOOR.get(p.getUuid());
            DreadManager.playTo(p, ModSounds.CREAK, d.getX(), d.getY(), d.getZ(), Prim.v(1.5f), 0.7f);
        }
    }

    private static void spawnDoorBehind(ServerPlayerEntity p, DimSpec s) {
        ServerWorld w = p.getServerWorld();
        double yaw = Math.toRadians(p.getYaw());
        int x = (int) Math.floor(p.getX() + Math.sin(yaw) * 7), z = (int) Math.floor(p.getZ() - Math.cos(yaw) * 7);
        int fy = s.floorY + 1;
        Direction face = Direction.getFacing(p.getX() - x, 0, p.getZ() - z);
        if (face.getAxis().isVertical()) face = Direction.SOUTH;
        BlockPos o = new BlockPos(x, fy, z);
        Direction side = face.rotateYClockwise();
        for (int sd = -1; sd <= 1; sd++) for (int y = 0; y <= 3; y++) {
            BlockPos q = o.up(y).offset(side, sd);
            boolean inner = sd == 0 && y <= 1;
            w.setBlockState(q, inner ? Blocks.AIR.getDefaultState() : Blocks.DARK_OAK_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            w.setBlockState(q.offset(face.getOpposite()), Blocks.BLACK_CONCRETE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        BlockState lower = Blocks.DARK_OAK_DOOR.getDefaultState().with(DoorBlock.FACING, face).with(DoorBlock.OPEN, true).with(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState upper = lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        w.setBlockState(o, lower, Block.NOTIFY_LISTENERS);
        w.setBlockState(o.up(), upper, Block.NOTIFY_LISTENERS);
        DOOR.put(p.getUuid(), o);
        DreadManager.playTo(p, ModSounds.CREAK, o.getX(), o.getY(), o.getZ(), Prim.v(1.6f), 0.6f);
        DreadManager.playTo(p, ModSounds.TINNITUS, p.getX(), p.getY(), p.getZ(), Prim.v(0.8f), 1.0f);
    }

    private static void doorScare(ServerPlayerEntity p) {
        SCARING.put(p.getUuid(), true);
        DOOR.remove(p.getUuid());
        DreadManager.playTo(p, ModSounds.SCREAM, p.getX(), p.getY(), p.getZ(), Prim.v(1.0f), 0.8f);
        DreadManager.playTo(p, ModSounds.IMPACT, p.getX(), p.getY(), p.getZ(), Prim.v(1.0f), 0.7f);
        DreadManager.playTo(p, ModSounds.SCREECH, p.getX(), p.getY(), p.getZ(), Prim.v(1.0f), 1.0f);
        Fx.fx(p, Fx.JUMPSCARE, 70, 2);
        Prim.grant(p, "banned");
        HollowConfig cfg = HollowConfig.get();
        DreadManager.laterPlayer(40, p.getUuid(), pl -> {
            SCARING.remove(pl.getUuid());
            leave(pl);
            if (cfg.fakeBan) {
                pl.networkHandler.disconnect(Text.literal("Вы забанены в этом мире.\n\nПерезайдите, если осмелитесь."));
            }
        });
    }

    // ------------------------------------------------------------------ 3D-шаги с эхом

    public static void footsteps(ServerPlayerEntity p, int count) {
        Random r = p.getRandom();
        double yaw = Math.toRadians(p.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double lx = fz, lz = -fx;
        int mode = r.nextInt(4);                    // 0 слева, 1 справа, 2 сзади, 3 спереди-вдали
        double dist = 5 + r.nextDouble() * 7;
        double sx, sz, dx, dz;
        switch (mode) {
            case 0 -> { sx = lx * dist; sz = lz * dist; dx = fx; dz = fz; }
            case 1 -> { sx = -lx * dist; sz = -lz * dist; dx = fx; dz = fz; }
            case 2 -> { sx = -fx * (dist + 2); sz = -fz * (dist + 2); dx = fx * 0.8; dz = fz * 0.8; }
            default -> { sx = fx * (dist + 8); sz = fz * (dist + 8); dx = -fx * 0.5; dz = -fz * 0.5; }
        }
        if (r.nextBoolean()) { dx = -dx; dz = -dz; }
        final SoundEvent[] steps = {ModSounds.STEP_A, ModSounds.STEP_B, ModSounds.STEP_C};
        final double px0 = p.getX() + sx, pz0 = p.getZ() + sz, py = p.getY();
        final double fdx = dx, fdz = dz;
        int gap = 8 + r.nextInt(5);
        for (int i = 0; i < count; i++) {
            final int k = i;
            final SoundEvent snd = steps[r.nextInt(3)];
            DreadManager.laterPlayer(i * gap, p.getUuid(), pl -> {
                double x = px0 + fdx * k * 0.9, z = pz0 + fdz * k * 0.9;
                DreadManager.playTo(pl, snd, x, py, z, Prim.v(1.6f), 0.9f + pl.getRandom().nextFloat() * 0.15f);
            });
            DreadManager.laterPlayer(i * gap + 9, p.getUuid(), pl -> {
                double x = px0 + fdx * k * 0.9 * 1.6, z = pz0 + fdz * k * 0.9 * 1.6;
                DreadManager.playTo(pl, snd, x, py, z, Prim.v(0.7f), 0.7f);
            });
        }
    }
}
