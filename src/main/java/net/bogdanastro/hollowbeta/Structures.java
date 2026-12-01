package net.bogdanastro.hollowbeta;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Строит и запоминает места сюжета. Любая ошибка при постройке гасится, чтобы не сломать вход в мир. */
public final class Structures {
    private Structures() {}

    public static final String CHAPEL = "chapel", HOUSE = "house", BUNKER = "bunker", ANTENNA = "antenna";

    public static BlockPos posOf(DreadState st, String which) {
        return switch (which) {
            case CHAPEL -> st.chapelPos;
            case HOUSE -> st.housePos;
            case BUNKER -> st.bunkerPos;
            default -> st.antennaPos;
        };
    }

    /** Строит место, если его ещё нет. Возвращает true, если место существует. */
    public static boolean ensure(MinecraftServer server, String which) {
        DreadState st = DreadState.get(server);
        if (posOf(st, which) != null) return true;
        ServerWorld w = server.getOverworld();
        BlockPos site;
        switch (which) {
            case CHAPEL -> site = Blk.pickSite(w, w.getSpawnPos(), 70, 110);
            case HOUSE -> site = Blk.pickSite(w, st.chapelPos != null ? st.chapelPos : w.getSpawnPos(), 110, 150);
            case BUNKER -> site = Blk.pickSite(w, st.chapelPos != null ? st.chapelPos : w.getSpawnPos(), 200, 260);
            default -> site = Blk.pickSite(w, st.bunkerPos != null ? st.bunkerPos : w.getSpawnPos(), 230, 300);
        }
        return buildAt(server, which, site);
    }

    /** Строит место принудительно в указанной точке (земля). */
    public static boolean buildAt(MinecraftServer server, String which, BlockPos ground) {
        try {
            ServerWorld w = server.getOverworld();
            BlockPos spot = switch (which) {
                case CHAPEL -> ChurchBuilder.build(w, ground);
                case HOUSE -> HouseBuilder.build(w, ground);
                case BUNKER -> BunkerBuilder.build(w, ground);
                default -> AntennaBuilder.build(w, ground);
            };
            DreadState st = DreadState.get(server);
            switch (which) {
                case CHAPEL -> st.chapelPos = spot;
                case HOUSE -> st.housePos = spot;
                case BUNKER -> st.bunkerPos = spot;
                default -> st.antennaPos = spot;
            }
            st.markDirty();
            return true;
        } catch (Throwable t) {
            System.err.println("[HollowBeta] не удалось построить '" + which + "': " + t);
            t.printStackTrace();
            return false;
        }
    }
}
