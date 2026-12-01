package net.bogdanastro.hollowbeta;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import net.bogdanastro.hollowbeta.EventCatalog.EventDef;
import net.bogdanastro.hollowbeta.HollowConfig.Mode;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

/**
 * Мозг мода: «страх» игрока, выбор событий из каталога, появление существ, «ночь охоты» у алтаря.
 * Кооператив: страх и существа у каждого игрока свои; ночь охоты общая.
 */
public final class DreadManager {
    private static final Map<UUID, PD> DATA = new HashMap<>();
    private static final Map<UUID, ArrayDeque<Vec3d>> TRAILS = new HashMap<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static long tickCounter = 0;
    private static MinecraftServer serverRef;
    private static Ritual ritual = null;

    private static final class PD {
        int dread = 0;
        int sinceJoin = 0;
        int nextEvent = -1;
        int stalkerCooldown = 0;
        UUID stalker = null;
    }

    private static final class Ritual {
        int ticksLeft = 6000;
        final int total = 6000;
        final BlockPos center;
        final Set<UUID> participants = new HashSet<>();
        boolean halfway = false;

        Ritual(BlockPos center) {
            this.center = center;
        }
    }

    private record Task(long due, Runnable run) {}

    private DreadManager() {}

    // ------------------------------------------------------------------ инициализация

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> safe(() -> tick(server)));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> safe(() -> onJoin(handler.player, server)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            DATA.remove(handler.player.getUuid());
            TRAILS.remove(handler.player.getUuid());
            if (ritual != null) ritual.participants.remove(handler.player.getUuid());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            DATA.clear();
            TRAILS.clear();
            TASKS.clear();
            ritual = null;
            serverRef = null;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity p && ritual != null) {
                ritual.participants.remove(p.getUuid());
                if (ritual.participants.isEmpty()) safe(() -> endRitual(p.getServer(), false));
            }
        });
    }

    public static void safe(Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            System.err.println("[HollowBeta] ошибка (проигнорирована, игра продолжается): " + t);
        }
    }

    private static void onJoin(ServerPlayerEntity p, MinecraftServer server) {
        serverRef = server;
        HollowConfig cfg = HollowConfig.get();
        if (!cfg.enabled) return;
        DreadState st = DreadState.get(server);
        if (cfg.buildStructures) {
            if (st.chapelPos == null) Structures.ensure(server, Structures.CHAPEL);
            if (st.housePos == null) Structures.ensure(server, Structures.HOUSE);
            later(12000, () -> { if (st.bunkerPos == null) Structures.ensure(server, Structures.BUNKER); });
            later(24000, () -> { if (st.antennaPos == null) Structures.ensure(server, Structures.ANTENNA); });
        }
        if (!p.getCommandTags().contains("hb_welcomed")) {
            p.addCommandTag("hb_welcomed");
            UUID id = p.getUuid();
            laterPlayer(100, id, pl -> {
                Fx.title(pl, "HOLLOW BETA", "билд 1.7.3_hb", 20, 70, 30);
                playTo(pl, ModSounds.DRONE, pl.getX(), pl.getY(), pl.getZ(), Prim.v(0.7f), 1.0f);
            });
            laterPlayer(240, id, pl -> {
                pl.sendMessage(Text.literal("[hollowbeta] загрузка билда 1.7.3_hb... ОШИБКА: наблюдатель не найден").formatted(Formatting.GRAY));
                pl.giveItemStack(ModItems.tape(0));
                Fx.fx(pl, Fx.GLITCH, 30);
            });
            laterPlayer(400, id, pl -> Fx.pc(pl, Fx.PC_FOLDERS, "first"));
        }
    }

    // ------------------------------------------------------------------ планировщик

    public static void later(int ticks, Runnable r) {
        TASKS.add(new Task(tickCounter + ticks, () -> safe(r)));
    }

    public static void laterPlayer(int ticks, UUID id, Consumer<ServerPlayerEntity> action) {
        later(ticks, () -> {
            MinecraftServer s = serverRef;
            if (s == null) return;
            ServerPlayerEntity p = s.getPlayerManager().getPlayer(id);
            if (p != null) action.accept(p);
        });
    }

    // ------------------------------------------------------------------ тик

    private static void tick(MinecraftServer server) {
        serverRef = server;
        tickCounter++;
        if (!TASKS.isEmpty()) {
            List<Runnable> due = new ArrayList<>();
            Iterator<Task> it = TASKS.iterator();
            while (it.hasNext()) {
                Task t = it.next();
                if (t.due() <= tickCounter) {
                    due.add(t.run());
                    it.remove();
                }
            }
            for (Runnable r : due) r.run();
        }
        HollowConfig cfg = HollowConfig.get();
        if (!cfg.enabled) return;
        for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
            final ServerPlayerEntity pp = p;
            safe(() -> Dimensions.tickFast(pp));
        }
        if (tickCounter % 5 == 0) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                ArrayDeque<Vec3d> q = TRAILS.computeIfAbsent(p.getUuid(), k -> new ArrayDeque<>());
                q.addFirst(p.getPos());
                while (q.size() > 70) q.removeLast();
            }
        }
        if (tickCounter % 20 != 0) return;
        for (ServerPlayerEntity p : new ArrayList<>(server.getPlayerManager().getPlayerList())) {
            final ServerPlayerEntity pp = p;
            safe(() -> secondTick(pp, server));
        }
        if (ritual != null) safe(() -> ritualTick(server));
    }

    public static Vec3d trailPoint(UUID id, int delayTicks) {
        ArrayDeque<Vec3d> q = TRAILS.get(id);
        if (q == null) return null;
        int idx = Math.max(0, delayTicks / 5);
        if (q.size() <= idx) return null;
        int i = 0;
        for (Vec3d v : q) {
            if (i++ == idx) return v;
        }
        return null;
    }

    private static PD pd(ServerPlayerEntity p) {
        return DATA.computeIfAbsent(p.getUuid(), k -> new PD());
    }

    private static void secondTick(ServerPlayerEntity p, MinecraftServer server) {
        if (p.isSpectator()) return;
        HollowConfig cfg = HollowConfig.get();
        DreadState st = DreadState.get(server);
        PD d = pd(p);
        boolean inRitual = ritual != null && ritual.participants.contains(p.getUuid());
        boolean inDim = Dimensions.inDimension(p);

        Dimensions.tickSecond(p);

        d.sinceJoin += 20;
        if (d.nextEvent < 0) d.nextEvent = Math.max(0, cfg.graceMinutes) * 1200;
        if (d.sinceJoin % 400 == 0 && d.dread < 70) d.dread++;
        if (inDim && d.sinceJoin % 100 == 0 && d.dread < 80) d.dread += 2;
        if (!inDim && d.sinceJoin % 100 == 0 && d.dread < 75 && nearAnyStructure(p, st, 45.0)) d.dread += 2;

        if (ritual != null && !inRitual && ritual.center != null
                && p.squaredDistanceTo(ritual.center.getX(), ritual.center.getY(), ritual.center.getZ()) < 60.0 * 60.0) {
            ritual.participants.add(p.getUuid());
            inRitual = true;
            p.sendMessage(Text.literal("Ты слышишь, как началась чужая ночь. Ты уже внутри.").formatted(Formatting.DARK_RED));
        }

        d.nextEvent -= 20;
        if (d.nextEvent <= 0) {
            pickAndRunEvent(p, d, st, inRitual, inDim);
            d.nextEvent = nextDelay(d, st, inRitual, p);
        }
        if (d.stalkerCooldown > 0) d.stalkerCooldown -= 20;

        MissingEntity s = getStalker(p, d);
        if (s != null) {
            double dist = p.distanceTo(s);
            if (dist < 16.0 && d.sinceJoin % 40 == 0) {
                float k = (float) (1.0 - dist / 16.0);
                playTo(p, ModSounds.HEARTBEAT, p.getX(), p.getY(), p.getZ(), Prim.v(k + 0.2f), 1.0f + k * 0.3f);
                if (dist < 9.0 && !cfg.reduceFlashes) Fx.fx(p, Fx.PULSE, 20);
            }
        }
    }

    private static boolean nearAnyStructure(ServerPlayerEntity p, DreadState st, double r) {
        for (BlockPos b : new BlockPos[]{st.chapelPos, st.housePos, st.bunkerPos, st.antennaPos}) {
            if (b != null && p.squaredDistanceTo(b.getX(), b.getY(), b.getZ()) < r * r) return true;
        }
        return false;
    }

    private static int nextDelay(PD d, DreadState st, boolean inRitual, ServerPlayerEntity p) {
        HollowConfig c = HollowConfig.get();
        if (inRitual) return 120 + p.getRandom().nextInt(180);
        int lo = Math.max(5, Math.min(c.intervalMinSec, c.intervalMaxSec));
        int hi = Math.max(lo + 1, Math.max(c.intervalMinSec, c.intervalMaxSec));
        double sec = lo + p.getRandom().nextDouble() * (hi - lo);
        double factor = c.intensityFactor() / (1.0 + 0.3 * st.loop);
        if (c.dreadScaling) factor *= 0.8 + d.dread / 100.0 * 0.7;
        return (int) Math.max(100, sec * 20.0 / factor);
    }

    // ------------------------------------------------------------------ события

    private static boolean catEnabled(HollowConfig c, String cat) {
        return !c.disabledCats.contains(cat);
    }

    private static void pickAndRunEvent(ServerPlayerEntity p, PD d, DreadState st, boolean inRitual, boolean inDim) {
        EventDef ev = choose(p, d, st, inRitual ? 100 : d.dread, inDim);
        if (ev != null) runEvent(ev, p, st);
    }

    private static EventDef choose(ServerPlayerEntity p, PD d, DreadState st, int dread, boolean inDim) {
        HollowConfig c = HollowConfig.get();
        boolean peaceful = p.getServerWorld().getDifficulty() == Difficulty.PEACEFUL;
        int total = 0;
        List<EventDef> pool = new ArrayList<>();
        for (EventDef e : EventCatalog.ALL) {
            if (!catEnabled(c, e.cat())) continue;
            Mode m = c.modeOf(e.id(), e.def());
            if (m == Mode.OFF) continue;
            if (m == Mode.ONCE && st.fired.contains(e.id())) continue;
            if (dread < e.minDread()) continue;
            if (e.entity() && (peaceful || !c.anomalyEntities)) continue;
            if (e.overworldOnly() && inDim) continue;
            if (e.id().equals("missing_stalk") && (!c.stalkerEnabled || d.stalkerCooldown > 0 || getStalker(p, d) != null)) continue;
            if (e.cat().equals("dimension") && !c.dimensions) continue;
            pool.add(e);
            total += e.weight();
        }
        if (pool.isEmpty() || total <= 0) return null;
        int roll = p.getRandom().nextInt(total);
        for (EventDef e : pool) {
            roll -= e.weight();
            if (roll < 0) return e;
        }
        return pool.get(0);
    }

    private static void runEvent(EventDef ev, ServerPlayerEntity p, DreadState st) {
        HollowConfig c = HollowConfig.get();
        if (c.modeOf(ev.id(), ev.def()) == Mode.ONCE) {
            st.fired.add(ev.id());
            st.markDirty();
        }
        ev.run().accept(p);
    }

    /** Для команды /hollowbeta event [id]. */
    public static boolean forceEvent(ServerPlayerEntity p, String id) {
        EventDef ev;
        if (id == null) {
            List<EventDef> all = EventCatalog.ALL;
            ev = all.get(p.getRandom().nextInt(all.size()));
        } else {
            ev = EventCatalog.byId(id);
        }
        if (ev == null) return false;
        ev.run().accept(p);
        return true;
    }

    // ------------------------------------------------------------------ существа

    private static MissingEntity getStalker(ServerPlayerEntity p, PD d) {
        if (d.stalker == null) return null;
        Entity e = p.getServerWorld().getEntity(d.stalker);
        if (e instanceof MissingEntity m && m.isAlive()) return m;
        d.stalker = null;
        return null;
    }

    public static BlockPos spawnSpot(ServerPlayerEntity p, double min, double max, boolean behind) {
        ServerWorld w = p.getServerWorld();
        for (int i = 0; i < 12; i++) {
            double off = behind ? (p.getRandom().nextDouble() * 2 - 1) * 35.0 : (p.getRandom().nextDouble() * 2 - 1) * 170.0;
            double ang = Math.toRadians(p.getYaw() + 180.0 + off);
            double dist = min + p.getRandom().nextDouble() * (max - min);
            int x = (int) Math.floor(p.getX() - Math.sin(ang) * dist);
            int z = (int) Math.floor(p.getZ() + Math.cos(ang) * dist);
            if (!w.isChunkLoaded(new BlockPos(x, 0, z))) continue;
            BlockPos g = groundNear(w, x, z, (int) p.getY());
            if (g == null) continue;
            if (!w.getBlockState(g).isAir() || !w.getBlockState(g.up()).isAir()) continue;
            return g;
        }
        return null;
    }

    /** Ищет пол около высоты игрока (подходит и для подземных измерений с потолком). */
    private static BlockPos groundNear(ServerWorld w, int x, int z, int py) {
        if (Dimensions.specOf(w) != null && Dimensions.specOf(w).indoor) {
            for (int y = py + 3; y > py - 8; y--) {
                BlockPos b = new BlockPos(x, y, z);
                if (!w.getBlockState(b.down()).isAir() && w.getBlockState(b.down()).getFluidState().isEmpty() && w.getBlockState(b).isAir() && w.getBlockState(b.up()).isAir()) return b;
            }
            return null;
        }
        BlockPos g = Blk.findGround(w, x, z);
        return g == null ? null : g.up();
    }

    public static boolean spawnStalker(ServerPlayerEntity p, boolean force) {
        PD d = pd(p);
        MissingEntity old = getStalker(p, d);
        if (old != null) {
            if (!force) return false;
            old.discard();
        }
        if (p.getServerWorld().getDifficulty() == Difficulty.PEACEFUL) return false;
        boolean rit = ritual != null && ritual.participants.contains(p.getUuid());
        BlockPos at = spawnSpot(p, rit ? 14 : 26, rit ? 22 : 40, false);
        if (at == null) return false;
        MissingEntity e = ModEntities.MISSING.create(p.getServerWorld());
        if (e == null) return false;
        e.setMode(MissingEntity.STALKER);
        e.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getRandom().nextFloat() * 360f, 0f);
        p.getServerWorld().spawnEntity(e);
        e.setTarget(p);
        d.stalker = e.getUuid();
        return true;
    }

    public static boolean spawnMissing(ServerPlayerEntity p, int mode, double min, double max, boolean behind) {
        BlockPos at = spawnSpot(p, min, max, behind);
        if (at == null) return false;
        MissingEntity e = ModEntities.MISSING.create(p.getServerWorld());
        if (e == null) return false;
        e.setMode(mode);
        e.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0f, 0f);
        p.getServerWorld().spawnEntity(e);
        e.setTarget(p);
        return true;
    }

    public static boolean spawnTester(ServerPlayerEntity p, int mode, double min, double max) {
        BlockPos at = spawnSpot(p, min, max, mode == TesterEntity.MIMIC);
        if (at == null) return false;
        TesterEntity e = ModEntities.TESTER.create(p.getServerWorld());
        if (e == null) return false;
        e.setMode(mode);
        e.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYaw(), 0f);
        e.setCustomName(Text.literal("tester_04"));
        e.setCustomNameVisible(false);
        p.getServerWorld().spawnEntity(e);
        return true;
    }

    public static boolean spawnLurker(ServerPlayerEntity p) {
        BlockPos at = spawnSpot(p, 12, 20, false);
        if (at == null) return false;
        LurkerEntity e = ModEntities.LURKER.create(p.getServerWorld());
        if (e == null) return false;
        e.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0f, 0f);
        p.getServerWorld().spawnEntity(e);
        e.setTarget(p);
        return true;
    }

    /** Отсутствующий добрался до игрока незамеченным. */
    public static void onScare(ServerPlayerEntity p, MissingEntity e) {
        PD d = pd(p);
        boolean rit = ritual != null && ritual.participants.contains(p.getUuid());
        Prim.jump(p, -1, true);
        int dmg = HollowConfig.get().jumpscareDamage;
        if (dmg > 0) p.damage(e.getDamageSources().mobAttack(e), rit ? dmg + 3 : dmg);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 80, 0));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 1));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 200, 0));
        e.discard();
        d.stalker = null;
        d.stalkerCooldown = rit ? 400 : Math.max(0, HollowConfig.get().stalkerCooldownMin) * 1200;
        if (!rit) d.dread = Math.max(0, d.dread - 30);
    }

    public static void jumpscare(ServerPlayerEntity p, boolean harsh) {
        Prim.jump(p, -1, harsh);
    }

    // ------------------------------------------------------------------ плёнки, алтарь, терминал

    public static void readTape(ServerPlayerEntity p, int id) {
        DreadState st = DreadState.get(p.getServer());
        st.tapes.add(id);
        st.markDirty();
        playTo(p, ModSounds.STATIC, p.getX(), p.getY(), p.getZ(), Prim.v(0.7f), 1.0f);
        p.sendMessage(Text.literal(Lore.tape(id, p.getName().getString(), st)).formatted(Formatting.GRAY, Formatting.ITALIC));
        p.sendMessage(Text.literal("Найдено плёнок: " + st.tapes.size() + "/" + Lore.TAPE_COUNT).formatted(Formatting.DARK_GRAY));
        pd(p).dread = Math.min(100, pd(p).dread + 2);
        Prim.grant(p, "tape");
    }

    public static void useAltar(ServerPlayerEntity p) {
        if (ritual != null) {
            p.sendMessage(Text.literal("Ночь уже идёт. Дождись рассвета.").formatted(Formatting.DARK_GRAY), true);
            return;
        }
        startRitual(p, p.getBlockPos());
    }

    public static void useTerminal(ServerPlayerEntity p, BlockPos pos) {
        p.sendMessage(Text.literal("ТЕРМИНАЛ: сигнал принят. Что-то откликнулось.").formatted(Formatting.DARK_GREEN));
        later(60, () -> Prim.colossus(p));
    }

    // ------------------------------------------------------------------ «ночь охоты» (кооп)

    public static void forceRitual(ServerPlayerEntity p, boolean ignored) {
        startRitual(p, p.getBlockPos());
    }

    private static void startRitual(ServerPlayerEntity starter, BlockPos center) {
        MinecraftServer server = starter.getServer();
        ServerWorld w = starter.getServerWorld();
        if (w.getRegistryKey() != World.OVERWORLD || ritual != null) return;
        ritual = new Ritual(center);
        for (ServerPlayerEntity pl : server.getPlayerManager().getPlayerList()) {
            if (pl.getServerWorld() == w && pl.squaredDistanceTo(starter) < 64.0 * 64.0 && !pl.isSpectator()) {
                ritual.participants.add(pl.getUuid());
                PD d = pd(pl);
                d.dread = 100;
                d.nextEvent = 100;
                d.stalkerCooldown = 0;
            }
        }
        long day = w.getTimeOfDay() / 24000L;
        w.setTimeOfDay(day * 24000L + 18000L);
        w.setWeather(0, 6000, true, true);
        String n = starter.getName().getString();
        for (UUID id : new ArrayList<>(ritual.participants)) {
            laterPlayer(0, id, pl -> {
                pl.sendMessage(Text.literal("Точка сохранения просит имя.").formatted(Formatting.DARK_RED));
                playTo(pl, ModSounds.BELL, pl.getX(), pl.getY(), pl.getZ(), Prim.v(3.0f), 0.5f);
                Fx.title(pl, "СОХРАНЕНИЕ", "дождись рассвета", 10, 50, 20);
            });
            laterPlayer(50, id, pl -> {
                pl.sendMessage(Text.literal("<" + n + "> " + n));
                pl.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 160, 0, false, false, false));
                playTo(pl, ModSounds.WHISPER, pl.getX(), pl.getY() + 1, pl.getZ(), Prim.v(1.0f), 0.7f);
                Events.torchOut(pl);
            });
            laterPlayer(110, id, pl -> {
                pl.sendMessage(Text.literal("Оно услышало. Не отводи глаз.").formatted(Formatting.DARK_RED));
                playTo(pl, ModSounds.DRONE, pl.getX(), pl.getY(), pl.getZ(), Prim.v(1.0f), 1.0f);
                Fx.pc(pl, Fx.PC_DIALOG, Lore.PC_DIALOGS[0]);
            });
            laterPlayer(240, id, pl -> spawnStalker(pl, false));
        }
    }

    private static void ritualTick(MinecraftServer server) {
        Ritual r = ritual;
        if (r == null) return;
        r.ticksLeft -= 20;
        List<ServerPlayerEntity> alive = new ArrayList<>();
        for (UUID id : new ArrayList<>(r.participants)) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p != null && p.isAlive()) alive.add(p);
        }
        if (alive.isEmpty()) {
            endRitual(server, false);
            return;
        }
        for (ServerPlayerEntity p : alive) {
            PD d = pd(p);
            if (r.ticksLeft % 200 == 0) playTo(p, ModSounds.DRONE, p.getX(), p.getY(), p.getZ(), Prim.v(0.8f), 1.0f);
            if (r.ticksLeft % 1200 == 0) playTo(p, ModSounds.BELL, p.getX() + 40, p.getY(), p.getZ() - 40, Prim.v(5.0f), 0.6f);
            if (getStalker(p, d) == null && d.stalkerCooldown <= 0) spawnStalker(p, false);
            if (!r.halfway && r.ticksLeft <= r.total / 2) p.sendMessage(Text.literal("Половина ночи прошла.").formatted(Formatting.DARK_GRAY));
        }
        if (!r.halfway && r.ticksLeft <= r.total / 2) r.halfway = true;
        if (r.ticksLeft <= 0) endRitual(server, true);
    }

    private static void endRitual(MinecraftServer server, boolean survived) {
        Ritual r = ritual;
        ritual = null;
        if (r == null) return;
        ServerWorld w = server.getOverworld();
        for (MissingEntity e : new ArrayList<>(w.getEntitiesByType(ModEntities.MISSING, x -> true))) e.discard();
        for (PD d : DATA.values()) d.stalker = null;
        w.setWeather(12000, 0, false, false);
        if (!survived) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) p.sendMessage(Text.literal("Ночь прервана. Он ещё здесь.").formatted(Formatting.DARK_GRAY));
            return;
        }
        long day = w.getTimeOfDay() / 24000L;
        w.setTimeOfDay((day + 1) * 24000L);
        for (UUID id : r.participants) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null || !p.isAlive()) continue;
            playTo(p, ModSounds.BELL, p.getX(), p.getY(), p.getZ(), Prim.v(3.0f), 1.0f);
            Fx.title(p, "СОХРАНЕНО", "рассвет", 10, 50, 20);
            p.sendMessage(Text.literal("Рассвет. Он запомнил твоё лицо.").formatted(Formatting.GOLD));
            p.giveItemStack(new ItemStack(Items.TOTEM_OF_UNDYING));
            PD d = pd(p);
            d.dread = 45;
            d.stalkerCooldown = 3600;
        }
    }

    public static void stopAll(MinecraftServer server) {
        endRitual(server, false);
        for (ServerWorld w : server.getWorlds()) {
            for (MissingEntity e : new ArrayList<>(w.getEntitiesByType(ModEntities.MISSING, x -> true))) e.discard();
            for (LurkerEntity e : new ArrayList<>(w.getEntitiesByType(ModEntities.LURKER, x -> true))) e.discard();
            for (TesterEntity e : new ArrayList<>(w.getEntitiesByType(ModEntities.TESTER, x -> true))) e.discard();
            for (AnomalyEntity.Kind k : AnomalyEntity.Kind.values()) {
                for (AnomalyEntity e : new ArrayList<>(w.getEntitiesByType(ModEntities.ANOMALY.get(k), x -> true))) e.discard();
            }
        }
    }

    // ------------------------------------------------------------------ звук

    /** Играет звук ТОЛЬКО этому игроку в заданной точке. */
    public static void playTo(ServerPlayerEntity p, SoundEvent sound, double x, double y, double z, float volume, float pitch) {
        p.networkHandler.sendPacket(new PlaySoundS2CPacket(
                Registries.SOUND_EVENT.getEntry(sound), SoundCategory.HOSTILE, x, y, z, volume, pitch,
                p.getServerWorld().getRandom().nextLong()));
    }
}
