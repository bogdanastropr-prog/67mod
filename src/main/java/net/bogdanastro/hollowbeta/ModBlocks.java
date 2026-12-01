package net.bogdanastro.hollowbeta;

import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public final class ModBlocks {
    /** Точка сохранения (в часовне). */
    public static final Block ALTAR = Registry.register(Registries.BLOCK, HollowBeta.id("altar"),
            new AltarBlock(FabricBlockSettings.create().strength(-1.0f, 3600000.0f).sounds(BlockSoundGroup.STONE).luminance(s -> 4)));

    /** Терминал (в Лаборатории 4 и у антенны). */
    public static final Block TERMINAL = Registry.register(Registries.BLOCK, HollowBeta.id("terminal"),
            new TerminalBlock(FabricBlockSettings.create().strength(-1.0f, 3600000.0f).sounds(BlockSoundGroup.METAL).luminance(s -> 6)));

    /** Вход в измерение: проходишь сквозь него — и ты уже там. */
    public static final Block ENTRANCE = Registry.register(Registries.BLOCK, HollowBeta.id("entrance"),
            new EntranceBlock(FabricBlockSettings.create().strength(-1.0f, 3600000.0f).noCollision().nonOpaque().dropsNothing().luminance(s -> 3)));

    /** Выход из измерения. */
    public static final Block EXIT = Registry.register(Registries.BLOCK, HollowBeta.id("exit"),
            new ExitBlock(FabricBlockSettings.create().strength(-1.0f, 3600000.0f).noCollision().nonOpaque().dropsNothing().luminance(s -> 8)));

    public static void register() {}

    private ModBlocks() {}
}
