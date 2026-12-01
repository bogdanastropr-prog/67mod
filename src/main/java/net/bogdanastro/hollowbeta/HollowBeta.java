package net.bogdanastro.hollowbeta;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.util.Identifier;

/** Hollow Beta — главный класс (сервер + общая часть). By BogdanAstro. */
public class HollowBeta implements ModInitializer {
    public static final String MOD_ID = "hollowbeta";

    /** S2C: экранный эффект (varint тип, varint тики). */
    public static final Identifier FX_PACKET = id("fx");
    /** S2C: действие на ПК (varint тип, string аргумент). Клиент выполнит только при согласии игрока. */
    public static final Identifier PC_PACKET = id("pc");

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        HollowConfig.get();
        ModSounds.register();
        ModBlocks.register();
        ModItems.register();
        ModEntities.register();
        DreadManager.init();
        Dimensions.init();
        BedrockBreaker.init();
        ChatBrain.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ModCommands.register(dispatcher));
    }
}
