package net.bogdanastro.hollowbeta;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.AbstractCandleBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.SignBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Мировые события: гаснут огни, двери, таблички, могилы, молнии. */
public final class Events {
    private Events() {}

    public static void doors(ServerPlayerEntity p, boolean slam) {
        ServerWorld w = p.getServerWorld();
        BlockPos c = p.getBlockPos();
        int n = 0;
        for (BlockPos pos : BlockPos.iterate(c.add(-18, -4, -18), c.add(18, 5, 18))) {
            if (n >= 6) break;
            BlockState s = w.getBlockState(pos);
            if (s.getBlock() instanceof DoorBlock door && !s.get(DoorBlock.OPEN)) {
                door.setOpen(null, w, s, pos.toImmutable(), true);
                n++;
            }
        }
        if (slam) DreadManager.playTo(p, ModSounds.DOOR_SLAM, p.getX(), p.getY(), p.getZ(), Prim.v(1.4f), 0.9f);
    }

    public static void torchOut(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        BlockPos c = p.getBlockPos();
        boolean any = false;
        for (BlockPos pos : BlockPos.iterate(c.add(-14, -4, -14), c.add(14, 5, 14))) {
            BlockState s = w.getBlockState(pos);
            if (s.isOf(Blocks.TORCH) || s.isOf(Blocks.WALL_TORCH) || s.isOf(Blocks.SOUL_TORCH) || s.isOf(Blocks.SOUL_WALL_TORCH)) {
                w.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                any = true;
            } else if (s.getBlock() instanceof AbstractCandleBlock && s.contains(Properties.LIT) && s.get(Properties.LIT)) {
                w.setBlockState(pos, s.with(Properties.LIT, false), Block.NOTIFY_ALL);
                any = true;
            }
        }
        if (any) DreadManager.playTo(p, SoundEvents.BLOCK_FIRE_EXTINGUISH, p.getX(), p.getY(), p.getZ(), 1.0f, 0.6f);
    }

    public static void lamps(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        BlockPos c = p.getBlockPos();
        List<BlockPos> lit = new ArrayList<>();
        for (BlockPos pos : BlockPos.iterate(c.add(-12, -5, -12), c.add(12, 6, 12))) {
            BlockState s = w.getBlockState(pos);
            if (s.isOf(Blocks.REDSTONE_LAMP) && s.get(Properties.LIT)) lit.add(pos.toImmutable());
        }
        DreadManager.playTo(p, ModSounds.GLITCH, p.getX(), p.getY(), p.getZ(), Prim.v(0.6f), 0.8f);
        if (lit.isEmpty()) return;
        for (BlockPos pos : lit) w.setBlockState(pos, w.getBlockState(pos).with(Properties.LIT, false), Block.NOTIFY_LISTENERS);
        for (int i = 0; i < 4; i++) {
            final boolean on = i % 2 == 0;
            DreadManager.later(8 + i * 5, () -> {
                for (BlockPos pos : lit) {
                    BlockState s = w.getBlockState(pos);
                    if (s.isOf(Blocks.REDSTONE_LAMP)) w.setBlockState(pos, s.with(Properties.LIT, on), Block.NOTIFY_LISTENERS);
                }
            });
        }
        DreadManager.later(30, () -> {
            for (BlockPos pos : lit) {
                BlockState s = w.getBlockState(pos);
                if (s.isOf(Blocks.REDSTONE_LAMP)) w.setBlockState(pos, s.with(Properties.LIT, true), Block.NOTIFY_LISTENERS);
            }
        });
    }

    private static void placeSign(ServerPlayerEntity p, BlockPos pos, String... lines) {
        ServerWorld w = p.getServerWorld();
        int rot = Math.floorMod(Math.round(p.getYaw() / 22.5f) + 8, 16);
        BlockState st = Blocks.OAK_SIGN.getDefaultState().with(SignBlock.ROTATION, rot);
        w.setBlockState(pos, st, Block.NOTIFY_LISTENERS);
        Blk.fillSign(w, pos, st, lines);
    }

    public static void sign(ServerPlayerEntity p, int index) {
        ServerWorld w = p.getServerWorld();
        Vec3d f = p.getRotationVec(1.0f);
        int x = (int) Math.floor(p.getX() + f.x * 7), z = (int) Math.floor(p.getZ() + f.z * 7);
        BlockPos g = Blk.findGround(w, x, z);
        if (g == null || !w.isChunkLoaded(g) || !w.getBlockState(g.up()).isAir()) return;
        placeSign(p, g.up(), Lore.SIGNS[Math.floorMod(index, Lore.SIGNS.length)]);
    }

    public static void grave(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        double a = p.getRandom().nextDouble() * Math.PI * 2;
        int x = (int) Math.floor(p.getX() + Math.cos(a) * 16), z = (int) Math.floor(p.getZ() + Math.sin(a) * 16);
        BlockPos g = Blk.findGround(w, x, z);
        if (g == null || !w.isChunkLoaded(g)) return;
        w.setBlockState(g, Blocks.COARSE_DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
        w.setBlockState(g.up(), Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS);
        w.setBlockState(g.up(2), Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS);
        placeSign(p, g.up(3), p.getName().getString(), "ты был здесь", "", "");
        Prim.grant(p, "tester");
    }

    public static void lightning(ServerPlayerEntity p, double min, double max) {
        ServerWorld w = p.getServerWorld();
        double a = p.getRandom().nextDouble() * Math.PI * 2;
        double d = min + p.getRandom().nextDouble() * (max - min);
        BlockPos g = Blk.findGround(w, (int) (p.getX() + Math.cos(a) * d), (int) (p.getZ() + Math.sin(a) * d));
        if (g == null || !w.isChunkLoaded(g)) return;
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(g.getX() + 0.5, g.getY() + 1, g.getZ() + 0.5);
            bolt.setCosmetic(true);
            w.spawnEntity(bolt);
        }
    }

    public static void dusk(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        long t = w.getTimeOfDay() % 24000L;
        if (t < 11000L) w.setTimeOfDay(w.getTimeOfDay() - t + 13200L);
    }
}
