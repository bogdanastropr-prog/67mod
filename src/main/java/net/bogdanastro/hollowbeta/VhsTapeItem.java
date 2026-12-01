package net.bogdanastro.hollowbeta;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Видеоплёнка: ПКМ показывает запись, номер хранится в NBT. */
public class VhsTapeItem extends Item {
    public VhsTapeItem(Settings settings) {
        super(settings);
    }

    @Override
    public Text getName(ItemStack stack) {
        if (stack.hasNbt() && stack.getNbt().contains("tape")) {
            return Text.literal("Кассета VHS №" + (stack.getNbt().getInt("tape") + 1));
        }
        return super.getName(stack);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity sp) {
            int id = stack.hasNbt() && stack.getNbt().contains("tape") ? stack.getNbt().getInt("tape") : 0;
            DreadManager.readTape(sp, id);
            user.getItemCooldownManager().set(this, 60);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
