package net.bogdanastro.hollowbeta;

import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Антенна-передатчик: бетонная будка с терминалом и высокая решётчатая мачта с красным огнём. */
public final class AntennaBuilder {
    private AntennaBuilder() {}

    public static BlockPos build(ServerWorld w, BlockPos o) {
        Blk.loadChunks(w, o, -6, -6, 6, 6);
        Blk.air(w, o, -6, 1, -6, 6, 46, 6);
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++)
                for (int y = -1; y >= -6; y--) {
                    if (!w.getBlockState(o.add(x, y, z)).isAir() && w.getBlockState(o.add(x, y, z)).getFluidState().isEmpty()) break;
                    Blk.set(w, o, x, y, z, Blocks.STONE_BRICKS.getDefaultState());
                }
        Blk.box(w, o, -3, 0, -3, 3, 0, 3, Blocks.GRAY_CONCRETE.getDefaultState());
        Blk.box(w, o, -3, 1, -3, 3, 4, 3, Blocks.LIGHT_GRAY_CONCRETE.getDefaultState());
        Blk.air(w, o, -2, 1, -2, 2, 3, 2);
        Blk.air(w, o, 0, 1, -3, 0, 2, -3);
        Blk.set(w, o, 0, 3, -3, Blocks.LIGHT_GRAY_CONCRETE.getDefaultState());
        Blk.set(w, o, 0, 1, 2, ModBlocks.TERMINAL.getDefaultState());
        Blk.chest(w, o, -2, 1, 2, Direction.NORTH, ModItems.tape(11), new ItemStack(Items.TORCH, 16), new ItemStack(Items.GOLDEN_APPLE, 2));
        Blk.lectern(w, o, 2, 1, 2, Direction.NORTH, 7);
        Blk.sign(w, o, -1, 2, -2, Direction.SOUTH, "ПЕРЕДАТЧИК", "ПЕРЕЗАПИСЬ", "", "");
        // мачта
        int top = 40;
        for (int y = 5; y <= top; y++) {
            Blk.set(w, o, -1, y, -1, Blocks.IRON_BARS.getDefaultState());
            Blk.set(w, o, 1, y, -1, Blocks.IRON_BARS.getDefaultState());
            Blk.set(w, o, -1, y, 1, Blocks.IRON_BARS.getDefaultState());
            Blk.set(w, o, 1, y, 1, Blocks.IRON_BARS.getDefaultState());
            if (y % 8 == 0) Blk.box(w, o, -1, y, -1, 1, y, 1, Blocks.IRON_BLOCK.getDefaultState());
        }
        Blk.box(w, o, -1, top + 1, -1, 1, top + 1, 1, Blocks.RED_CONCRETE.getDefaultState());
        Blk.set(w, o, 0, top + 1, 0, Blocks.REDSTONE_LAMP.getDefaultState().with(net.minecraft.state.property.Properties.LIT, true));
        Blk.set(w, o, 0, top + 2, 0, Blocks.LIGHTNING_ROD.getDefaultState());
        return o.add(0, 1, -5);
    }
}
