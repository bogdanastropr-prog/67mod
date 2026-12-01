package net.bogdanastro.hollowbeta;

import java.util.ArrayDeque;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Строит в мире входы в измерения: двери, ямы, зеркала, колодцы, лестницы, телевизоры, деревья. */
public final class Entrances {
    private Entrances() {}

    private static final ArrayDeque<long[]> PLACED = new ArrayDeque<>();   // x,y,z — одного из блоков портала

    /** Ставит вход в измерение spec примерно в 10–18 блоках перед игроком. Возвращает true при успехе. */
    public static boolean place(ServerPlayerEntity p, DimSpec spec) {
        ServerWorld w = p.getServerWorld();
        int idx = DimSpecs.indexOf(spec.id);
        if (idx < 0) return false;
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(p.getYaw() + (p.getRandom().nextDouble() * 2 - 1) * 70.0);
            double dist = 10 + p.getRandom().nextDouble() * 8;
            int x = (int) Math.floor(p.getX() - Math.sin(ang) * dist);
            int z = (int) Math.floor(p.getZ() + Math.cos(ang) * dist);
            if (!w.isChunkLoaded(new BlockPos(x, 0, z))) continue;
            BlockPos g = Blk.findGround(w, x, z);
            if (g == null) continue;
            // «лицом» к игроку
            Direction face = Direction.getFacing(p.getX() - x, 0, p.getZ() - z);
            if (face.getAxis().isVertical()) face = Direction.SOUTH;
            build(w, g, spec, idx, face);
            return true;
        }
        return false;
    }

    private static BlockState portal(int idx) {
        return ModBlocks.ENTRANCE.getDefaultState().with(EntranceBlock.DIM, idx);
    }

    private static void track(ServerWorld w, BlockPos p) {
        PLACED.addLast(new long[]{p.getX(), p.getY(), p.getZ()});
        while (PLACED.size() > 6) {                      // старые входы закрываются — остаются пустые рамы
            long[] o = PLACED.pollFirst();
            BlockPos bp = new BlockPos((int) o[0], (int) o[1], (int) o[2]);
            for (BlockPos q : BlockPos.iterate(bp.add(-2, -2, -2), bp.add(2, 3, 2))) {
                if (w.getBlockState(q).isOf(ModBlocks.ENTRANCE)) w.setBlockState(q, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }

    /** o — блок земли. Направление face — куда «смотрит» вход. */
    private static void build(ServerWorld w, BlockPos o, DimSpec spec, int idx, Direction face) {
        Blk.loadChunks(w, o, -6, -6, 6, 6);
        Blk.air(w, o, -4, 1, -4, 4, 7, 4);
        Direction side = face.rotateYClockwise();
        BlockState pt = portal(idx);
        BlockState frame = Blocks.STRIPPED_DARK_OAK_LOG.getDefaultState();
        switch (spec.style) {
            case DOOR -> {
                for (int s = -1; s <= 1; s++) for (int y = 0; y <= 3; y++) {
                    boolean inner = s == 0 && y <= 1;
                    BlockPos p = o.up(y + 1).offset(side, s);
                    w.setBlockState(p, inner ? pt : frame, Block.NOTIFY_LISTENERS);
                }
                w.setBlockState(o.up(2).offset(side, 0), pt, Block.NOTIFY_LISTENERS);
                w.setBlockState(o.up(3).offset(side, 0), Blocks.DARK_OAK_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
                w.setBlockState(o.up(4).offset(side, 0), Blocks.DARK_OAK_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
                track(w, o.up(1));
            }
            case MIRROR -> {
                for (int s = -2; s <= 2; s++) for (int y = 0; y <= 4; y++) {
                    boolean inner = Math.abs(s) <= 1 && y >= 1 && y <= 3;
                    w.setBlockState(o.up(y + 1).offset(side, s), inner ? pt : Blocks.POLISHED_BLACKSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                track(w, o.up(3));
            }
            case HOLE, FALL -> {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos b = o.add(dx, 0, dz);
                    w.setBlockState(b, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    w.setBlockState(b.down(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    w.setBlockState(b.down(2), pt, Block.NOTIFY_LISTENERS);
                    w.setBlockState(b.down(3), Blocks.OBSIDIAN.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) == 2 || Math.abs(dz) == 2) w.setBlockState(o.add(dx, 0, dz), Blocks.COARSE_DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                track(w, o.down(2));
            }
            case WELL -> {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    boolean center = dx == 0 && dz == 0;
                    w.setBlockState(o.add(dx, 1, dz), center ? pt : Blocks.COBBLESTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                w.setBlockState(o.down(), pt, Block.NOTIFY_LISTENERS);
                for (int y = 2; y <= 4; y++) {
                    w.setBlockState(o.add(-1, y, -1), Blocks.OAK_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    w.setBlockState(o.add(1, y, 1), Blocks.OAK_FENCE.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                track(w, o.down());
            }
            case STAIRS -> {
                Direction d = face.getOpposite();
                for (int i = 0; i < 6; i++) {
                    for (int s = -1; s <= 1; s++) {
                        BlockPos p = o.offset(d, i).down(i).offset(side, s);
                        Blk.air(w, p.up(0), 0, 0, 0, 0, 2, 0);
                        w.setBlockState(p, Blocks.STONE_BRICK_STAIRS.getDefaultState().with(StairsBlock.FACING, d), Block.NOTIFY_LISTENERS);
                        w.setBlockState(p.up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                        w.setBlockState(p.up(2), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                }
                BlockPos end = o.offset(d, 6).down(6);
                for (int s = -1; s <= 1; s++) for (int h = 0; h <= 1; h++) {
                    w.setBlockState(end.offset(side, s).up(h), pt, Block.NOTIFY_LISTENERS);
                }
                track(w, end);
            }
            case TV -> {
                for (int s = -1; s <= 1; s++) for (int y = 1; y <= 3; y++) {
                    w.setBlockState(o.up(y).offset(side, s), Blocks.BLACK_CONCRETE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    w.setBlockState(o.up(y).offset(side, s).offset(face.getOpposite()), Blocks.BLACK_CONCRETE.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
                for (int y = 2; y <= 3; y++) {
                    w.setBlockState(o.up(y), pt, Block.NOTIFY_LISTENERS);
                    w.setBlockState(o.up(y).offset(side, 1), pt, Block.NOTIFY_LISTENERS);
                    w.setBlockState(o.up(y).offset(side, -1), pt, Block.NOTIFY_LISTENERS);
                }
                track(w, o.up(2));
            }
            case TREE -> {
                for (int y = 1; y <= 7; y++) w.setBlockState(o.up(y), Blocks.SPRUCE_LOG.getDefaultState(), Block.NOTIFY_LISTENERS);
                w.setBlockState(o.up(1).offset(face), pt, Block.NOTIFY_LISTENERS);
                w.setBlockState(o.up(2).offset(face), pt, Block.NOTIFY_LISTENERS);
                w.setBlockState(o.up(3).offset(side), Blocks.SPRUCE_LOG.getDefaultState(), Block.NOTIFY_LISTENERS);
                track(w, o.up(1).offset(face));
            }
        }
    }
}
