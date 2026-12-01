package net.bogdanastro.hollowbeta;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LecternBlock;
import net.minecraft.block.WallSignBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.LecternBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

/** Общие помощники для построек. Все координаты — относительно точки o. */
public final class Blk {
    private Blk() {}

    public static final int FLAG = Block.NOTIFY_LISTENERS;

    public static void set(ServerWorld w, BlockPos o, int x, int y, int z, BlockState s) {
        w.setBlockState(o.add(x, y, z), s, FLAG);
    }

    public static void box(ServerWorld w, BlockPos o, int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++)
                    set(w, o, x, y, z, s);
    }

    public static void air(ServerWorld w, BlockPos o, int x0, int y0, int z0, int x1, int y1, int z1) {
        box(w, o, x0, y0, z0, x1, y1, z1, Blocks.AIR.getDefaultState());
    }

    public static void loadChunks(ServerWorld w, BlockPos o, int x0, int z0, int x1, int z1) {
        for (int cx = (o.getX() + x0) >> 4; cx <= (o.getX() + x1) >> 4; cx++)
            for (int cz = (o.getZ() + z0) >> 4; cz <= (o.getZ() + z1) >> 4; cz++)
                w.getChunk(cx, cz);
    }

    public static void sign(ServerWorld w, BlockPos o, int x, int y, int z, Direction facing, String... lines) {
        BlockPos p = o.add(x, y, z);
        BlockState st = Blocks.OAK_WALL_SIGN.getDefaultState().with(WallSignBlock.FACING, facing);
        w.setBlockState(p, st, FLAG);
        fillSign(w, p, st, lines);
    }

    public static void fillSign(ServerWorld w, BlockPos p, BlockState st, String... lines) {
        BlockEntity be = w.getBlockEntity(p);
        if (be instanceof SignBlockEntity sbe) {
            SignText t = new SignText();
            for (int i = 0; i < Math.min(4, lines.length); i++) t = t.withMessage(i, Text.literal(lines[i]));
            sbe.setText(t, true);
            sbe.markDirty();
            w.updateListeners(p, st, st, Block.NOTIFY_ALL);
        }
    }

    public static void lectern(ServerWorld w, BlockPos o, int x, int y, int z, Direction facing, int bookId) {
        BlockPos p = o.add(x, y, z);
        BlockState st = Blocks.LECTERN.getDefaultState().with(LecternBlock.FACING, facing).with(LecternBlock.HAS_BOOK, true);
        w.setBlockState(p, st, FLAG);
        BlockEntity be = w.getBlockEntity(p);
        if (be instanceof LecternBlockEntity l) {
            l.setBook(Lore.book(bookId));
            l.markDirty();
        }
    }

    public static void chest(ServerWorld w, BlockPos o, int x, int y, int z, Direction facing, ItemStack... items) {
        BlockPos p = o.add(x, y, z);
        w.setBlockState(p, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing), FLAG);
        BlockEntity be = w.getBlockEntity(p);
        if (be instanceof ChestBlockEntity c) {
            int slot = 2;
            for (ItemStack s : items) {
                if (slot >= 26) break;
                c.setStack(slot, s);
                slot += 3;
            }
            c.markDirty();
        }
    }

    // ------------------------------------------------------------ поиск места

    /** Первый настоящий твёрдый блок под деревьями/травой; null, если вода. */
    public static BlockPos findGround(ServerWorld w, int x, int z) {
        int y = w.getTopY(Heightmap.Type.WORLD_SURFACE_WG, x, z) - 1;
        for (int i = 0; i < 90 && y > w.getBottomY(); i++, y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = w.getBlockState(p);
            if (!s.getFluidState().isEmpty()) return null;
            if (s.isAir() || s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.LOGS) || s.isReplaceable()) continue;
            return p;
        }
        return null;
    }

    /** Подбирает сухое место на расстоянии [min,max] от center. */
    public static BlockPos pickSite(ServerWorld w, BlockPos center, int min, int max) {
        net.minecraft.util.math.random.Random r = w.getRandom();
        for (int i = 0; i < 40; i++) {
            double ang = r.nextDouble() * Math.PI * 2;
            int dist = min + r.nextInt(Math.max(1, max - min));
            int x = center.getX() + (int) Math.round(Math.cos(ang) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(ang) * dist);
            w.getChunk(x >> 4, z >> 4);
            BlockPos g = findGround(w, x, z);
            if (g == null || g.getY() < 50) continue;
            if (w.getBiome(g).isIn(BiomeTags.IS_OCEAN) || w.getBiome(g).isIn(BiomeTags.IS_RIVER)) continue;
            if (!w.getFluidState(g.up()).isEmpty()) continue;
            return g;
        }
        int x = center.getX() + min, z = center.getZ();
        w.getChunk(x >> 4, z >> 4);
        BlockPos g = findGround(w, x, z);
        return g != null ? g : new BlockPos(x, 70, z);
    }
}
