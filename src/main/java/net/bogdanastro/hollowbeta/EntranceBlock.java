package net.bogdanastro.hollowbeta;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Вход в измерение Hollow Beta. Какое именно — хранится в состоянии блока (dim 0..31). */
public class EntranceBlock extends Block {
    public static final IntProperty DIM = IntProperty.of("dim", 0, 31);

    public EntranceBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(DIM, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(DIM);
    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!world.isClient && entity instanceof ServerPlayerEntity p) {
            int i = state.get(DIM);
            if (i >= 0 && i < DimSpecs.ALL.length) Dimensions.enter(p, DimSpecs.ALL[i], pos);
        }
    }
}
