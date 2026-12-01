package net.bogdanastro.hollowbeta;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;

/**
 * Рисует бесконечные детерминированные пространства при загрузке чанка в измерении Hollow Beta.
 * Один и тот же чанк всегда получается одинаковым — поэтому комнаты «зациклены» и уходят в бесконечность.
 */
public final class Painters {
    private Painters() {}

    static long mix(long x) {
        x ^= x >>> 33; x *= 0xff51afd7ed558ccdL; x ^= x >>> 33; x *= 0xc4ceb9fe1a85ec53L; x ^= x >>> 33;
        return x;
    }

    static double rnd(int a, int b, int salt) {
        long v = mix(((long) a * 73856093L) ^ ((long) b * 19349663L) ^ ((long) salt * 83492791L));
        return ((v >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
    }

    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState MARK = Blocks.STRUCTURE_VOID.getDefaultState();

    private static final class Ctx {
        final Chunk ch; final DimSpec s; final BlockPos.Mutable m = new BlockPos.Mutable();
        Ctx(Chunk ch, DimSpec s) { this.ch = ch; this.s = s; }
        void put(int x, int y, int z, BlockState st) {
            if (y < 1 || y > 254) return;
            ch.setBlockState(m.set(x, y, z), st, false);
        }
    }

    /** Рисует чанк, если он ещё не был нарисован. */
    public static void paint(Chunk ch, DimSpec s) {
        int bx = ch.getPos().getStartX(), bz = ch.getPos().getStartZ();
        BlockPos mark = new BlockPos(bx, 1, bz);
        if (ch.getBlockState(mark).isOf(Blocks.STRUCTURE_VOID)) return;
        Ctx c = new Ctx(ch, s);
        int cx = ch.getPos().x, cz = ch.getPos().z;
        switch (s.pattern) {
            case ROOMS -> rooms(c, bx, bz);
            case MAZE -> maze(c, bx, bz);
            case PILLARS -> pillars(c, bx, bz);
            case POOL -> pool(c, bx, bz);
            case FLOOD -> flood(c, bx, bz);
            case FIELD -> field(c, bx, bz, cx, cz);
            case CITY -> city(c, bx, bz);
            case STAIRS -> stairs(c, bx, bz);
            case PLAIN -> plain(c, bx, bz, cx, cz);
            case CAVE -> cave(c, bx, bz, cx, cz);
        }
        int[] ex = s.exitChunk();
        if (cx == ex[0] && cz == ex[1]) exitDoor(c, bx, bz);
        ch.setBlockState(mark, MARK, false);
        ch.setNeedsSaving(true);
    }

    // -------------------------------------------------------------- общие куски

    private static void shell(Ctx c, int x, int z, boolean ceiling) {
        DimSpec s = c.s;
        int f = s.floorY;
        for (int y = 1; y < f; y++) c.put(x, y, z, s.floor());
        c.put(x, f, z, s.floor());
        for (int y = f + 1; y <= f + s.h; y++) c.put(x, y, z, AIR);
        if (ceiling) c.put(x, f + s.h, z, s.ceil());
    }

    private static void column(Ctx c, int x, int z, int y0, int y1, BlockState st) {
        for (int y = y0; y <= y1; y++) c.put(x, y, z, st);
    }

    // -------------------------------------------------------------- ROOMS (библиотека, офис, школа, квартира, костница)

    private static void rooms(Ctx c, int bx, int bz) {
        DimSpec s = c.s;
        int f = s.floorY, top = f + s.h;
        int cell = s.h <= 4 ? 12 : (s.h <= 8 ? 20 : 32);
        boolean shelves = s.acc().isOf(Blocks.BOOKSHELF);
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            shell(c, x, z, true);
            int cxl = Math.floorDiv(x, cell), czl = Math.floorDiv(z, cell);
            int lx = Math.floorMod(x, cell), lz = Math.floorMod(z, cell);
            int mid = cell / 2;
            boolean xWall = lx == 0, zWall = lz == 0;
            boolean openX = rnd(cxl, czl, 11) > 0.15 && Math.abs(lz - mid) <= 2;
            boolean openZ = rnd(cxl, czl, 12) > 0.15 && Math.abs(lx - mid) <= 2;
            if ((xWall && !openX) || (zWall && !openZ)) {
                column(c, x, z, f + 1, top - 1, s.wall());
                continue;
            }
            double room = rnd(cxl, czl, 13);
            if (shelves && room > 0.45 && lx >= 4 && lx <= cell - 5 && (lz % 6 == 2 || lz % 6 == 3) && lz >= 4 && lz <= cell - 5
                    && Math.abs(lx - mid) > 2) {
                column(c, x, z, f + 1, Math.min(top - 2, f + 9), s.acc());
            } else if (!shelves && room > 0.5 && lx % 4 == 1 && lz % 4 == 1 && rnd(x, z, 14) > 0.55) {
                c.put(x, f + 1, z, s.acc());
            }
            if (cell >= 20 && lx % 8 == 4 && lz % 8 == 4 && room < 0.5) column(c, x, z, f + 1, top - 1, s.wall());
        }
    }

    // -------------------------------------------------------------- MAZE (жёлтые комнаты, больница, метро, плоть, отель)

    private static void maze(Ctx c, int bx, int bz) {
        DimSpec s = c.s;
        int f = s.floorY, top = f + s.h;
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            shell(c, x, z, true);
            int cxl = Math.floorDiv(x, 8), czl = Math.floorDiv(z, 8);
            int lx = Math.floorMod(x, 8), lz = Math.floorMod(z, 8);
            boolean wall;
            if (lx == 0 && lz == 0) wall = true;
            else if (lx == 0) wall = !(rnd(cxl, czl, 21) < 0.62 && lz >= 2 && lz <= 5);
            else if (lz == 0) wall = !(rnd(cxl, czl, 22) < 0.62 && lx >= 2 && lx <= 5);
            else wall = false;
            if (wall) column(c, x, z, f + 1, top - 1, s.wall());
            else if (lx == 4 && lz == 4 && rnd(cxl, czl, 23) > 0.55) {
                BlockState a = s.acc();
                if (a.contains(Properties.LIT) && rnd(cxl, czl, 24) > 0.93) a = a.with(Properties.LIT, true);
                c.put(x, top, z, a);
            }
        }
    }

    // -------------------------------------------------------------- PILLARS (парковка, торговый центр)

    private static void pillars(Ctx c, int bx, int bz) {
        DimSpec s = c.s;
        int f = s.floorY, top = f + s.h;
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            shell(c, x, z, true);
            int cxl = Math.floorDiv(x, 8), czl = Math.floorDiv(z, 8);
            int lx = Math.floorMod(x, 8), lz = Math.floorMod(z, 8);
            if (lx < 2 && lz < 2) column(c, x, z, f + 1, top - 1, s.wall());
            else if (lz == 4 && lx >= 2 && lx <= 6) c.put(x, f, z, s.acc());
            else if (rnd(cxl, czl, 31) > 0.93 && lx == 4 && lz >= 2) column(c, x, z, f + 1, top - 1, s.wall());
        }
    }

    // -------------------------------------------------------------- POOL (бассейны)

    private static void pool(Ctx c, int bx, int bz) {
        DimSpec s = c.s;
        int f = s.floorY, top = f + s.h;
        BlockState water = Blocks.WATER.getDefaultState();
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            shell(c, x, z, true);
            int lx = Math.floorMod(x, 24), lz = Math.floorMod(z, 24);
            if (lx < 2 && lz < 2) { column(c, x, z, f + 1, top - 1, s.wall()); continue; }
            if (lx >= 3 && lx <= 20 && lz >= 3 && lz <= 20) {
                for (int y = f - 3; y <= f; y++) c.put(x, y, z, y == f - 3 ? s.wall() : water);
            }
        }
    }

    // -------------------------------------------------------------- FLOOD (затопленный зал, чёрное озеро)

    private static void flood(Ctx c, int bx, int bz) {
        DimSpec s = c.s;
        int f = s.floorY, top = f + s.h;
        int depth = s.indoor ? 3 : 6;
        BlockState water = Blocks.WATER.getDefaultState();
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            for (int y = 1; y <= f; y++) c.put(x, y, z, s.floor());
            for (int y = f + 1; y <= f + depth; y++) c.put(x, y, z, water);
            for (int y = f + depth + 1; y <= top; y++) c.put(x, y, z, AIR);
            if (s.indoor) c.put(x, top, z, s.ceil());
            int lx = Math.floorMod(x, 8), lz = Math.floorMod(z, 8);
            boolean pillar = s.indoor ? (lx < 2 && lz < 2) : (lx == 0 && lz == 0 && rnd(Math.floorDiv(x, 8), Math.floorDiv(z, 8), 41) > 0.85);
            if (pillar) column(c, x, z, f + 1, s.indoor ? top - 1 : f + 12, s.wall());
        }
    }

    // -------------------------------------------------------------- FIELD (поля и леса)

    private static void field(Ctx c, int bx, int bz, int cx, int cz) {
        DimSpec s = c.s;
        int f = s.floorY;
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            for (int y = 1; y < f - 2; y++) c.put(x, y, z, Blocks.DEEPSLATE.getDefaultState());
            for (int y = f - 2; y < f; y++) c.put(x, y, z, Blocks.DIRT.getDefaultState());
            c.put(x, f, z, s.floor());
            for (int y = f + 1; y <= f + 2; y++) c.put(x, y, z, AIR);
        }
        if (cx == 0 && cz == 0) return;                         // точка появления — без помех
        String id = s.id;
        for (int gx = 0; gx < 16; gx += 4) for (int gz = 0; gz < 16; gz += 4) {
            int wx = bx + gx + 1, wz = bz + gz + 1;
            double r = rnd(wx, wz, 51);
            switch (id) {
                case "deadwood" -> { if (r < 0.7) tree(c, wx, wz, f, 5 + (int) (rnd(wx, wz, 52) * 7)); }
                case "redfield" -> { if (r < 0.06) tree(c, wx, wz, f, 4 + (int) (rnd(wx, wz, 52) * 4)); else if (r < 0.2) c.put(wx, f, wz, s.acc()); }
                case "antenna" -> { if (r < 0.03) mast(c, wx, wz, f, 24 + (int) (rnd(wx, wz, 53) * 14)); }
                case "playground" -> { if (r < 0.05) swing(c, wx, wz, f); else if (r < 0.12) c.put(wx, f, wz, s.acc()); }
                case "saltflat" -> { if (r < 0.015) column(c, wx, wz, f + 1, f + 6 + (int) (rnd(wx, wz, 54) * 6), s.wall()); }
                default -> {}
            }
        }
    }

    private static void tree(Ctx c, int x, int z, int f, int h) {
        column(c, x, z, f + 1, f + h, c.s.wall());
        if (h > 5) {
            c.put(x + 1, f + h - 2, z, c.s.wall());
            c.put(x + 2, f + h - 1, z, c.s.wall());
            c.put(x - 1, f + h - 3, z, c.s.wall());
        }
    }

    private static void mast(Ctx c, int x, int z, int f, int h) {
        column(c, x, z, f + 1, f + h, Blocks.IRON_BARS.getDefaultState());
        c.put(x, f + h + 1, z, Blocks.RED_CONCRETE.getDefaultState());
    }

    private static void swing(Ctx c, int x, int z, int f) {
        column(c, x, z, f + 1, f + 4, Blocks.IRON_BARS.getDefaultState());
        column(c, x + 4, z, f + 1, f + 4, Blocks.IRON_BARS.getDefaultState());
        for (int i = 0; i <= 4; i++) c.put(x + i, f + 5, z, Blocks.IRON_BARS.getDefaultState());
        c.put(x + 2, f + 2, z, Blocks.CHAIN.getDefaultState());
        c.put(x + 2, f + 3, z, Blocks.CHAIN.getDefaultState());
    }

    // -------------------------------------------------------------- CITY

    private static void city(Ctx c, int bx, int bz) {
        DimSpec s = c.s;
        int f = s.floorY;
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            for (int y = 1; y < f; y++) c.put(x, y, z, Blocks.DEEPSLATE.getDefaultState());
            int cxl = Math.floorDiv(x, 32), czl = Math.floorDiv(z, 32);
            int lx = Math.floorMod(x, 32), lz = Math.floorMod(z, 32);
            c.put(x, f, z, s.floor());
            if (lx >= 8 && lz >= 8) {
                int bh = 10 + (int) (rnd(cxl, czl, 61) * 32);
                boolean edge = lx == 8 || lx == 31 || lz == 8 || lz == 31;
                for (int y = f + 1; y <= f + bh; y++) {
                    BlockState st = s.wall();
                    if (edge && y % 4 == 2 && (x + z) % 3 == 0) {
                        st = rnd(x, z, 62 + y) > 0.985 ? Blocks.REDSTONE_LAMP.getDefaultState().with(Properties.LIT, true) : Blocks.BLACK_STAINED_GLASS.getDefaultState();
                    }
                    c.put(x, y, z, st);
                }
                c.put(x, f + bh + 1, z, s.floor());
            } else if (lx == 4 && lz == 4) {
                column(c, x, z, f + 1, f + 5, Blocks.IRON_BARS.getDefaultState());
            }
        }
    }

    // -------------------------------------------------------------- STAIRS (бесконечные лестницы)

    private static void stairs(Ctx c, int bx, int bz) {
        DimSpec s = c.s;
        int f = s.floorY;
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            int dx = Math.floorMod(x, 64) - 32, dz = Math.floorMod(z, 64) - 32;
            int d = Math.max(Math.abs(dx), Math.abs(dz));
            int hgt = f + Math.max(0, 34 - d);
            for (int y = 1; y <= hgt; y++) c.put(x, y, z, s.wall());
            for (int y = hgt + 1; y <= hgt + 3; y++) c.put(x, y, z, AIR);
        }
    }

    // -------------------------------------------------------------- PLAIN (белая пустота, тестовая комната)

    private static void plain(Ctx c, int bx, int bz, int cx, int cz) {
        DimSpec s = c.s;
        int f = s.floorY;
        boolean checker = s.id.equals("testroom");
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            for (int y = 1; y < f; y++) c.put(x, y, z, s.wall());
            c.put(x, f, z, checker && ((x + z) & 1) == 1 ? s.wall() : s.floor());
            for (int y = f + 1; y <= f + 3; y++) c.put(x, y, z, AIR);
        }
        if (checker && !(cx == 0 && cz == 0) && rnd(cx, cz, 71) > 0.9) {
            for (int x = bx + 6; x < bx + 9; x++) for (int z = bz + 6; z < bz + 9; z++) column(c, x, z, f + 1, f + 14, s.wall());
        }
    }

    // -------------------------------------------------------------- CAVE (подбедрочье)

    private static void cave(Ctx c, int bx, int bz, int cx, int cz) {
        DimSpec s = c.s;
        int f = s.floorY, top = f + s.h;
        boolean hole = (Math.floorMod(cx, 3) == 0 && Math.floorMod(cz, 3) == 0 && !(cx == 0 && cz == 0));
        boolean lava = s.id.equals("under_2");
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            int lx = x - bx, lz = z - bz;
            boolean inHole = hole && lx >= 5 && lx <= 9 && lz >= 5 && lz <= 9;
            if (inHole) {
                for (int y = 1; y <= f; y++) c.put(x, y, z, AIR);
            } else {
                for (int y = 1; y < f; y++) c.put(x, y, z, s.wall());
                boolean lakeCell = lava && rnd(Math.floorDiv(x, 12), Math.floorDiv(z, 12), 81) > 0.55 && !(cx == 0 && cz == 0);
                c.put(x, f, z, lakeCell ? Blocks.LAVA.getDefaultState() : s.floor());
            }
            for (int y = f + 1; y < top; y++) c.put(x, y, z, AIR);
            for (int y = top; y <= top + 2; y++) c.put(x, y, z, s.ceil());
            if (!(cx == 0 && cz == 0) && !inHole && lx % 5 == 2 && lz % 5 == 2 && rnd(x, z, 82) > 0.72) {
                column(c, x, z, f + 1, f + 3 + (int) (rnd(x, z, 83) * (s.h - 4)), s.acc());
            }
        }
    }

    // -------------------------------------------------------------- выход

    private static void exitDoor(Ctx c, int bx, int bz) {
        DimSpec s = c.s;
        int f = s.floorY;
        int x0 = bx + 7, z = bz + 8;
        for (int y = f + 1; y <= f + 5; y++) for (int x = bx + 5; x <= bx + 11; x++) c.put(x, y, z, AIR);
        for (int y = f + 1; y <= f + 4; y++) { c.put(x0 - 1, y, z, s.wall()); c.put(x0 + 2, y, z, s.wall()); }
        for (int x = x0 - 1; x <= x0 + 2; x++) c.put(x, f + 4, z, s.wall());
        BlockState exit = ModBlocks.EXIT.getDefaultState();
        for (int y = f + 1; y <= f + 3; y++) { c.put(x0, y, z, exit); c.put(x0 + 1, y, z, exit); }
        BlockState light = Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 6);
        c.put(x0, f + 5, z - 1, light);
        c.put(x0, f + 2, z - 2, light);
    }
}
