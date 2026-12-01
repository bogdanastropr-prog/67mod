package net.bogdanastro.hollowbeta;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.item.PickaxeItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

/**
 * Бедрок можно сломать: кирка + много быстрых ударов по одному блоку.
 * Под бедроком — бесконечное падение сквозь подбедрочные уровни (см. Dimensions).
 */
public final class BedrockBreaker {
    private BedrockBreaker() {}

    private static final int HITS_NEEDED = 12;
    private static final long WINDOW_MS = 2500;
    private record Hit(BlockPos pos, int count, long last) {}
    private static final Map<java.util.UUID, Hit> HITS = new HashMap<>();

    public static void init() {
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity sp) || sp.isCreative() || sp.isSpectator()) return ActionResult.PASS;
            if (!world.getBlockState(pos).isOf(Blocks.BEDROCK)) return ActionResult.PASS;
            if (!(sp.getMainHandStack().getItem() instanceof PickaxeItem)) return ActionResult.PASS;
            if (!HollowConfig.get().enabled || !HollowConfig.get().bedrockBreaking) return ActionResult.PASS;
            long now = System.currentTimeMillis();
            Hit h = HITS.get(sp.getUuid());
            int c = (h != null && h.pos().equals(pos) && now - h.last() < WINDOW_MS) ? h.count() + 1 : 1;
            HITS.put(sp.getUuid(), new Hit(pos.toImmutable(), c, now));
            world.playSound(null, pos, SoundEvents.BLOCK_DEEPSLATE_HIT, SoundCategory.BLOCKS, 1.0f, 0.5f + c * 0.03f);
            world.setBlockBreakingInfo(sp.getId(), pos, Math.min(9, c * 9 / HITS_NEEDED));
            if (c >= HITS_NEEDED) {
                HITS.remove(sp.getUuid());
                world.setBlockBreakingInfo(sp.getId(), pos, -1);
                world.breakBlock(pos, false, sp);
                DreadManager.playTo(sp, ModSounds.IMPACT, pos.getX(), pos.getY(), pos.getZ(), 1.0f, 0.6f);
                if (pos.getY() <= world.getBottomY() + 1) Prim.grant(sp, "below");
            }
            return ActionResult.PASS;
        });
    }
}
