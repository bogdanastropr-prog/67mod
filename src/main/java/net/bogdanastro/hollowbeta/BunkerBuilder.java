package net.bogdanastro.hollowbeta;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Лаборатория 4 — подземный комплекс: хаб, архив, жилой отсек, Камера испытаний (пол-«пропуск» + терминал)
 * и Комната 0 (бэкрумс). o — блок земли над комплексом; вход — бетонная будка с лестницей.
 */
public final class BunkerBuilder {
    private BunkerBuilder() {}

    private static final BlockState WALL = Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();
    private static final BlockState FLOOR = Blocks.GRAY_CONCRETE.getDefaultState();

    public static BlockPos build(ServerWorld w, BlockPos ground) {
        int depth = 16;
        int y0 = Math.max(w.getBottomY() + 10, ground.getY() - depth);
        int gy = ground.getY() - y0;                       // высота земли относительно пола комплекса
        // O — центр хаба; шахта в (3,*,2) должна быть под будкой, стоящей на ground
        BlockPos o = new BlockPos(ground.getX() - 3, y0, ground.getZ() - 2);
        Blk.loadChunks(w, o, -23, -26, 23, 27);

        // 1. монолит
        Blk.box(w, o, -22, -1, -25, 22, 6, 26, WALL);

        // 2. помещения
        room(w, o, -3, -3, 3, 3, 4, FLOOR);                // хаб
        room(w, o, 4, -1, 14, 1, 3, FLOOR);                // коридор на восток
        room(w, o, -14, -1, -4, 1, 3, FLOOR);              // на запад
        room(w, o, -1, 4, 1, 14, 3, FLOOR);                // на юг
        room(w, o, -1, -14, 1, -4, 3, FLOOR);              // на север
        room(w, o, 15, -3, 21, 3, 4, FLOOR);               // архив
        room(w, o, -21, -3, -15, 3, 4, FLOOR);             // жилой отсек
        room(w, o, -5, 15, 5, 25, 5, FLOOR);               // камера испытаний
        room(w, o, -4, -24, 4, -15, 4, Blocks.TERRACOTTA.getDefaultState()); // комната 0
        for (int x = -5; x <= 5; x++)                      // шахматный пол «пропуск»
            for (int z = 15; z <= 25; z++)
                Blk.set(w, o, x, 0, z, ((x + z) & 1) == 0 ? Blocks.MAGENTA_CONCRETE.getDefaultState() : Blocks.BLACK_CONCRETE.getDefaultState());
        shell(w, o, -4, -24, 4, -15, 4, Blocks.YELLOW_TERRACOTTA.getDefaultState());

        // 3. шахта (лестница прислонена к стене x=4) и будка наверху
        for (int y = 1; y <= gy; y++) Blk.set(w, o, 3, y, 2, Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.WEST));
        for (int y = 5; y < gy; y++) {
            Blk.set(w, o, 2, y, 2, WALL);
            Blk.set(w, o, 4, y, 2, WALL);
            Blk.set(w, o, 3, y, 1, WALL);
            Blk.set(w, o, 3, y, 3, WALL);
        }
        Blk.air(w, o, 0, gy + 1, -2, 6, gy + 6, 6);
        Blk.box(w, o, 1, gy, 0, 5, gy, 4, FLOOR);
        Blk.set(w, o, 3, gy, 2, Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.WEST));
        Blk.box(w, o, 1, gy + 1, 0, 5, gy + 3, 4, WALL);
        Blk.air(w, o, 2, gy + 1, 1, 4, gy + 3, 3);
        Blk.box(w, o, 1, gy + 4, 0, 5, gy + 4, 4, WALL);
        Blk.air(w, o, 3, gy + 1, 4, 3, gy + 2, 4);
        Blk.sign(w, o, 3, gy + 3, 3, Direction.NORTH, "ЛАБОРАТОРИЯ 4", "", "ТОЛЬКО", "ПЕРСОНАЛ");

        // 4. свет: хаб освещён, остальное — мёртвые лампы
        BlockState lampOn = Blocks.REDSTONE_LAMP.getDefaultState().with(Properties.LIT, true);
        BlockState lampOff = Blocks.REDSTONE_LAMP.getDefaultState();
        Blk.set(w, o, 0, 5, 0, lampOn);
        for (int d : new int[]{6, 11}) {
            Blk.set(w, o, d, 4, 0, lampOff); Blk.set(w, o, -d, 4, 0, lampOff);
            Blk.set(w, o, 0, 4, d, lampOff); Blk.set(w, o, 0, 4, -d, lampOff);
        }
        Blk.set(w, o, 18, 5, 0, lampOff); Blk.set(w, o, -18, 5, 0, lampOff);
        Blk.set(w, o, 0, 6, 20, lampOff); Blk.set(w, o, 0, 5, -20, lampOff);

        // 5. наполнение
        Blk.lectern(w, o, -2, 1, -2, Direction.SOUTH, 0);                               // «Протокол Память»
        Blk.sign(w, o, 2, 2, -3, Direction.SOUTH, "ЛАБОРАТОРИЯ 4", "хаб", "", "");
        for (int x = 16; x <= 20; x++) {                                                // архив
            Blk.set(w, o, x, 1, -3, Blocks.BOOKSHELF.getDefaultState()); Blk.set(w, o, x, 2, -3, Blocks.BOOKSHELF.getDefaultState());
            Blk.set(w, o, x, 1, 3, Blocks.BOOKSHELF.getDefaultState()); Blk.set(w, o, x, 2, 3, Blocks.BOOKSHELF.getDefaultState());
        }
        Blk.lectern(w, o, 20, 1, 0, Direction.WEST, 3);
        Blk.chest(w, o, 21, 1, -2, Direction.WEST, ModItems.tape(6), ModItems.tape(7), ModItems.tape(8), new ItemStack(ModItems.FUSE), new ItemStack(Items.TORCH, 16));
        Blk.sign(w, o, 15, 2, 2, Direction.EAST, "АРХИВ", "", "", "");
        Blk.lectern(w, o, -20, 1, 0, Direction.EAST, 1);                               // жилой отсек
        Blk.chest(w, o, -21, 1, 2, Direction.EAST, ModItems.tape(9), ModItems.tape(10), new ItemStack(ModItems.FUSE), new ItemStack(Items.BREAD, 5));
        Blk.set(w, o, -19, 1, -2, Blocks.BARREL.getDefaultState()); Blk.set(w, o, -19, 1, 2, Blocks.BARREL.getDefaultState());
        Blk.sign(w, o, -15, 2, 2, Direction.WEST, "ЖИЛОЙ", "ОТСЕК", "", "");
        Blk.box(w, o, -1, 1, 20, 1, 1, 22, Blocks.POLISHED_BLACKSTONE.getDefaultState());   // камера испытаний
        Blk.set(w, o, 0, 2, 21, ModBlocks.TERMINAL.getDefaultState());
        Blk.lectern(w, o, -4, 1, 17, Direction.EAST, 4);
        Blk.sign(w, o, 0, 3, 15, Direction.SOUTH, "КАМЕРА", "ИСПЫТАНИЙ", "", "");
        Blk.lectern(w, o, 0, 1, -22, Direction.SOUTH, 5);                              // комната 0
        Blk.chest(w, o, 3, 1, -23, Direction.WEST, new ItemStack(ModItems.FUSE));
        Blk.sign(w, o, 0, 2, -15, Direction.SOUTH, "ты", "нашёл", "", "");
        // трещины и паутина в коридорах
        net.minecraft.util.math.random.Random r = w.getRandom();
        for (int i = 0; i < 60; i++) {
            int x = r.nextInt(25) - 12;
            if (w.getBlockState(o.add(x, 3, 0)).isAir() && Math.abs(x) > 3) Blk.set(w, o, x, 3, 0, Blocks.COBWEB.getDefaultState());
        }
        return new BlockPos(ground.getX(), ground.getY() + 1, ground.getZ() + 3);
    }

    private static void room(ServerWorld w, BlockPos o, int x0, int z0, int x1, int z1, int h, BlockState floor) {
        Blk.box(w, o, x0, 0, z0, x1, 0, z1, floor);
        Blk.air(w, o, x0, 1, z0, x1, h, z1);
    }

    private static void shell(ServerWorld w, BlockPos o, int x0, int z0, int x1, int z1, int h, BlockState s) {
        Blk.box(w, o, x0 - 1, 0, z0 - 1, x1 + 1, h + 1, z0 - 1, s);
        Blk.box(w, o, x0 - 1, 0, z1 + 1, x1 + 1, h + 1, z1 + 1, s);
        Blk.box(w, o, x0 - 1, 0, z0, x0 - 1, h + 1, z1, s);
        Blk.box(w, o, x1 + 1, 0, z0, x1 + 1, h + 1, z1, s);
        Blk.box(w, o, x0, h + 1, z0, x1, h + 1, z1, s);
        // вход в комнату (коридор) должен остаться открытым
        Blk.air(w, o, -1, 1, z1 + 1, 1, 3, z1 + 1);
    }
}
