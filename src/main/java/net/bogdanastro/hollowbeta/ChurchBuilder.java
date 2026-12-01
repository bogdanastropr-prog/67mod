package net.bogdanastro.hollowbeta;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** Заброшенная часовня — «точка сохранения» билда. Вход при z=0 (смотрит на -z). */
public final class ChurchBuilder {
    private static final int HW = 5, LEN = 16;

    private ChurchBuilder() {}

    public static BlockPos build(ServerWorld w, BlockPos o) {
        Blk.loadChunks(w, o, -10, -10, 10, LEN + 4);
        Random r = w.getRandom();
        Blk.air(w, o, -9, 1, -9, 9, 16, LEN + 2);

        for (int x = -HW; x <= HW; x++) {
            for (int z = 0; z <= LEN; z++) {
                for (int y = -1; y >= -10; y--) {
                    BlockState s = w.getBlockState(o.add(x, y, z));
                    boolean solid = !s.isAir() && s.getFluidState().isEmpty() && !s.isReplaceable()
                            && !s.isIn(BlockTags.LEAVES) && !s.isIn(BlockTags.LOGS);
                    if (solid) break;
                    Blk.set(w, o, x, y, z, Blocks.STONE_BRICKS.getDefaultState());
                }
                Blk.set(w, o, x, 0, z, ((x + z) & 1) == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState() : Blocks.STONE_BRICKS.getDefaultState());
            }
        }
        for (int y = 1; y <= 6; y++)
            for (int x = -HW; x <= HW; x++)
                for (int z = 0; z <= LEN; z++)
                    if (Math.abs(x) == HW || z == 0 || z == LEN) Blk.set(w, o, x, y, z, brick(r));

        Blk.air(w, o, -1, 1, 0, 1, 3, 0);
        Blk.set(w, o, 0, 4, 0, Blocks.AIR.getDefaultState());
        for (int z : new int[]{4, 8, 12})
            for (int side : new int[]{-HW, HW})
                for (int y = 3; y <= 5; y++) Blk.set(w, o, side, y, z, Blocks.BLACK_STAINED_GLASS.getDefaultState());

        BlockState stW = Blocks.DEEPSLATE_TILE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST);
        BlockState stE = Blocks.DEEPSLATE_TILE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST);
        for (int k = 0; k <= 5; k++) {
            int y = 7 + k;
            for (int z = -1; z <= LEN + 1; z++) {
                if (k < 5) {
                    Blk.set(w, o, -HW + k, y, z, stW);
                    Blk.set(w, o, HW - k, y, z, stE);
                } else {
                    Blk.set(w, o, 0, y, z, Blocks.DEEPSLATE_TILES.getDefaultState());
                }
            }
            for (int x = -(4 - k); x <= (4 - k); x++) {
                if (4 - k < 0) break;
                Blk.set(w, o, x, y, 0, brick(r));
                Blk.set(w, o, x, y, LEN, brick(r));
            }
        }

        for (int z = 1; z <= 12; z++) if (r.nextFloat() < 0.85f) Blk.set(w, o, 0, 1, z, Blocks.RED_CARPET.getDefaultState());
        for (int z : new int[]{3, 5, 7, 9, 11})
            for (int x = 2; x <= 4; x++) {
                if (r.nextFloat() < 0.8f) Blk.set(w, o, x, 1, z, Blocks.SPRUCE_SLAB.getDefaultState());
                if (r.nextFloat() < 0.8f) Blk.set(w, o, -x, 1, z, Blocks.SPRUCE_SLAB.getDefaultState());
            }
        Blk.box(w, o, -3, 1, 13, 3, 1, 15, Blocks.STONE_BRICKS.getDefaultState());
        Blk.box(w, o, -1, 1, 12, 1, 1, 12, Blocks.STONE_BRICK_SLAB.getDefaultState());

        Blk.set(w, o, 0, 2, 14, ModBlocks.ALTAR.getDefaultState());
        BlockState candle = Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 3).with(Properties.LIT, true);
        int[][] c = {{-2, 2, 14}, {2, 2, 14}, {-3, 2, 13}, {3, 2, 13}, {-4, 1, 2}, {4, 1, 2}, {-4, 1, 6}, {4, 1, 6}, {-4, 1, 10}, {4, 1, 10}};
        for (int[] p : c) Blk.set(w, o, p[0], p[1], p[2], candle);

        Blk.chest(w, o, 3, 2, 15, Direction.NORTH,
                ModItems.tape(1), ModItems.tape(2), ModItems.tape(3),
                new ItemStack(Items.BREAD, 6), new ItemStack(Items.TORCH, 24), new ItemStack(Items.GOLDEN_APPLE, 1));
        Blk.lectern(w, o, -3, 2, 15, Direction.SOUTH, 2);
        Blk.sign(w, o, -3, 3, 1, Direction.SOUTH, "ТОЧКА", "СОХРАНЕНИЯ", "", "1.7.3_hb");

        BlockState wood = Blocks.DARK_OAK_PLANKS.getDefaultState();
        for (int y = 3; y <= 10; y++) Blk.set(w, o, 0, y, 15, wood);
        for (int x = -2; x <= 2; x++) Blk.set(w, o, x, 5, 15, wood);

        for (int i = 0; i < 40; i++) {
            int x = r.nextInt(9) - 4, y = 6 + r.nextInt(5), z = 1 + r.nextInt(LEN - 1);
            if (w.getBlockState(o.add(x, y, z)).isAir()) Blk.set(w, o, x, y, z, Blocks.COBWEB.getDefaultState());
        }
        for (int z = -9; z <= -1; z++) Blk.set(w, o, 0, 0, z, Blocks.DIRT_PATH.getDefaultState());
        for (int i = 0; i < 9; i++) {
            int x = -8 + r.nextInt(17), z = -8 + r.nextInt(7);
            if (Math.abs(x) <= 1) continue;
            Blk.set(w, o, x, 0, z, Blocks.COARSE_DIRT.getDefaultState());
            Blk.set(w, o, x, 1, z, Blocks.POLISHED_DEEPSLATE.getDefaultState());
            Blk.set(w, o, x, 2, z, Blocks.POLISHED_DEEPSLATE.getDefaultState());
        }
        return o.add(0, 1, -3);
    }

    private static BlockState brick(Random r) {
        float f = r.nextFloat();
        if (f < 0.6f) return Blocks.STONE_BRICKS.getDefaultState();
        if (f < 0.8f) return Blocks.CRACKED_STONE_BRICKS.getDefaultState();
        return Blocks.MOSSY_STONE_BRICKS.getDefaultState();
    }
}
