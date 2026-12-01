package net.bogdanastro.hollowbeta;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/** Состояние мира: где построены места, глава сюжета, какие плёнки прочитаны, какие одноразовые события уже были. */
public class DreadState extends PersistentState {
    public BlockPos chapelPos, housePos, bunkerPos, antennaPos;
    /** 0 начало · 1 часовня активирована · 2 точка сохранена (открыта Лаборатория) · 3 терминал прочитан (открыта антенна) · 4 финал пройден */
    public int chapter = 0;
    public int loop = 0;                // номер цикла (после «плохой» концовки растёт)
    public int fuses = 0;               // сколько предохранителей вставлено в терминал
    public int ending = 0;              // 0 нет, 1 истинная, 2 цикл
    public final Set<String> fired = new HashSet<>();
    public final Set<Integer> tapes = new HashSet<>();

    private static void putPos(NbtCompound n, String k, BlockPos p) {
        if (p != null) {
            n.putInt(k + "x", p.getX());
            n.putInt(k + "y", p.getY());
            n.putInt(k + "z", p.getZ());
        }
    }

    private static BlockPos getPos(NbtCompound n, String k) {
        return n.contains(k + "x") ? new BlockPos(n.getInt(k + "x"), n.getInt(k + "y"), n.getInt(k + "z")) : null;
    }

    public static DreadState fromNbt(NbtCompound n) {
        DreadState s = new DreadState();
        s.chapelPos = getPos(n, "chapel");
        s.housePos = getPos(n, "house");
        s.bunkerPos = getPos(n, "bunker");
        s.antennaPos = getPos(n, "antenna");
        s.chapter = n.getInt("chapter");
        s.loop = n.getInt("loop");
        s.ending = n.getInt("ending");
        s.fuses = n.getInt("fuses");
        NbtList f = n.getList("fired", NbtElement.STRING_TYPE);
        for (int i = 0; i < f.size(); i++) s.fired.add(f.getString(i));
        for (int t : n.getIntArray("tapes")) s.tapes.add(t);
        return s;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound n) {
        putPos(n, "chapel", chapelPos);
        putPos(n, "house", housePos);
        putPos(n, "bunker", bunkerPos);
        putPos(n, "antenna", antennaPos);
        n.putInt("chapter", chapter);
        n.putInt("loop", loop);
        n.putInt("ending", ending);
        n.putInt("fuses", fuses);
        NbtList f = new NbtList();
        for (String s : fired) f.add(NbtString.of(s));
        n.put("fired", f);
        n.putIntArray("tapes", tapes.stream().mapToInt(Integer::intValue).toArray());
        return n;
    }

    public static DreadState get(MinecraftServer server) {
        ServerWorld ow = server.getOverworld();
        return ow.getPersistentStateManager().getOrCreate(DreadState::fromNbt, DreadState::new, "hollowbeta_state");
    }
}
