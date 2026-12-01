package net.bogdanastro.hollowbeta;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModItems {
    public static final Item VHS_TAPE = Registry.register(Registries.ITEM, HollowBeta.id("vhs_tape"),
            new VhsTapeItem(new FabricItemSettings().maxCount(1)));
    public static final Item ALTAR = Registry.register(Registries.ITEM, HollowBeta.id("altar"),
            new BlockItem(ModBlocks.ALTAR, new FabricItemSettings()));
    public static final Item TERMINAL = Registry.register(Registries.ITEM, HollowBeta.id("terminal"),
            new BlockItem(ModBlocks.TERMINAL, new FabricItemSettings()));
    public static final Item MISSING_SPAWN_EGG = Registry.register(Registries.ITEM, HollowBeta.id("missing_spawn_egg"),
            new SpawnEggItem(ModEntities.MISSING, 0x969692, 0xF800F8, new FabricItemSettings()));

    public static final Item TESTER_SPAWN_EGG = Registry.register(Registries.ITEM, HollowBeta.id("tester_spawn_egg"),
            new SpawnEggItem(ModEntities.TESTER, 0xD8D0C8, 0x101010, new FabricItemSettings()));
    public static final Item LURKER_SPAWN_EGG = Registry.register(Registries.ITEM, HollowBeta.id("lurker_spawn_egg"),
            new SpawnEggItem(ModEntities.LURKER, 0x2A1E22, 0xB89098, new FabricItemSettings()));
    /** Предохранитель: три штуки нужны, чтобы включить терминал в Лаборатории 4. */
    public static final Item FUSE = Registry.register(Registries.ITEM, HollowBeta.id("fuse"),
            new Item(new FabricItemSettings().maxCount(3)));

    /** Плёнка с номером 0..11. */
    public static ItemStack tape(int id) {
        ItemStack s = new ItemStack(VHS_TAPE);
        s.getOrCreateNbt().putInt("tape", id);
        return s;
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(e -> {
            for (int i = 0; i < Lore.TAPE_COUNT; i++) e.add(tape(i));
            e.add(ALTAR);
            e.add(TERMINAL);
            e.add(FUSE);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(e -> {
            e.add(MISSING_SPAWN_EGG);
            e.add(TESTER_SPAWN_EGG);
            e.add(LURKER_SPAWN_EGG);
        });
    }

    private ModItems() {}
}
