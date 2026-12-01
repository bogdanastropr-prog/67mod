package net.bogdanastro.hollowbeta;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Дом без дверей: окно вместо входа, кровать, и подпол с кассетами. */
public final class HouseBuilder {
    private HouseBuilder() {}

    public static BlockPos build(ServerWorld w, BlockPos o) {
        Blk.loadChunks(w, o, -6, -3, 6, 9);
        Blk.air(w, o, -5, 1, -2, 5, 9, 8);
        // подпол: монолит из булыжника, потом вырезаем
        Blk.box(w, o, -3, -5, 0, 3, -1, 6, Blocks.COBBLESTONE.getDefaultState());
        Blk.air(w, o, -2, -4, 1, 2, -1, 5);
        // пол и стены
        Blk.box(w, o, -3, 0, 0, 3, 0, 6, Blocks.SPRUCE_PLANKS.getDefaultState());
        Blk.box(w, o, -3, 1, 0, 3, 4, 6, Blocks.SPRUCE_PLANKS.getDefaultState());
        Blk.air(w, o, -2, 1, 1, 2, 4, 5);
        Blk.box(w, o, -3, 1, 0, 3, 1, 0, Blocks.COBBLESTONE.getDefaultState());
        Blk.box(w, o, -4, 5, -1, 4, 5, 7, Blocks.SPRUCE_SLAB.getDefaultState());
        Blk.box(w, o, -3, 5, 0, 3, 5, 6, Blocks.SPRUCE_PLANKS.getDefaultState());
        // единственное окно — над землёй, двери нет
        Blk.set(w, o, 0, 3, 0, Blocks.GLASS_PANE.getDefaultState());
        Blk.set(w, o, 1, 3, 0, Blocks.GLASS_PANE.getDefaultState());
        // интерьер
        BlockState foot = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH).with(BedBlock.PART, BedPart.FOOT);
        BlockState head = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH).with(BedBlock.PART, BedPart.HEAD);
        Blk.set(w, o, -2, 1, 4, foot);
        Blk.set(w, o, -2, 1, 3, head);
        Blk.set(w, o, 2, 1, 5, Blocks.CRAFTING_TABLE.getDefaultState());
        Blk.lectern(w, o, 2, 1, 1, Direction.SOUTH, 6);
        Blk.sign(w, o, 0, 3, 5, Direction.NORTH, "ТЫ УЖЕ", "СПАЛ", "ЗДЕСЬ", "");
        Blk.set(w, o, 0, 1, 3, Blocks.COBWEB.getDefaultState());
        // люк-подпол и лестница
        Blk.set(w, o, 2, 0, 3, Blocks.SPRUCE_TRAPDOOR.getDefaultState().with(TrapdoorBlock.FACING, Direction.NORTH).with(TrapdoorBlock.HALF, BlockHalf.TOP));
        for (int y = -1; y >= -4; y--) {
            Blk.set(w, o, 2, y, 3, Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.WEST));
        }
        Blk.box(w, o, 3, -4, 3, 3, -1, 3, Blocks.COBBLESTONE.getDefaultState());
        Blk.chest(w, o, -2, -4, 5, Direction.EAST,
                ModItems.tape(4), ModItems.tape(5), new ItemStack(Items.TORCH, 16), new ItemStack(Items.BREAD, 4));
        Blk.sign(w, o, 0, -2, 1, Direction.SOUTH, "они тоже", "спали здесь", "", "");
        return o.add(0, 1, -3);
    }
}
