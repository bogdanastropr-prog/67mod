package net.bogdanastro.hollowbeta.client;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.bogdanastro.hollowbeta.HollowBeta;
import net.bogdanastro.hollowbeta.HollowConfig;
import net.bogdanastro.hollowbeta.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.bogdanastro.hollowbeta.AnomalyEntity;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.SpiderEntityModel;
import net.minecraft.client.render.entity.model.VillagerResemblingModel;
import net.minecraft.entity.EntityType;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Клиентская часть Hollow Beta. By BogdanAstro. */
public class HollowBetaClient implements ClientModInitializer {
    private static boolean pendingDisclaimer = false;

    @Override
    public void onInitializeClient() {
        HollowConfig cfg = HollowConfig.get();

        EntityRendererRegistry.register(ModEntities.MISSING,
                ctx -> new HumanoidHorrorRenderer<net.bogdanastro.hollowbeta.MissingEntity>(ctx, HollowBeta.id("textures/entity/missing.png"), 0.95f, 1.35f, 0.95f, 0.30f, 0.10f));
        EntityRendererRegistry.register(ModEntities.TESTER,
                ctx -> new HumanoidHorrorRenderer<net.bogdanastro.hollowbeta.TesterEntity>(ctx, HollowBeta.id("textures/entity/tester.png"), 1.0f, 1.0f, 1.0f, 0.12f, 0.04f));
        EntityRendererRegistry.register(ModEntities.LURKER, LurkerRenderer::new);

        for (AnomalyEntity.Kind k : AnomalyEntity.Kind.values()) {
            final Identifier tex = HollowBeta.id("textures/entity/" + k.id + ".png");
            final EntityType<AnomalyEntity> type = ModEntities.ANOMALY.get(k);
            switch (k.model) {
                case BIPED -> EntityRendererRegistry.register(type, ctx -> new HumanoidHorrorRenderer<AnomalyEntity>(
                        ctx, tex, k.sx, k.sy, k.sz, k.headRoll, k.armRoll, k == AnomalyEntity.Kind.HANGED ? 0.7f : 0.0f));
                case VILLAGER -> EntityRendererRegistry.register(type, ctx -> new SimpleMobRenderer<AnomalyEntity, VillagerResemblingModel<AnomalyEntity>>(
                        ctx, new VillagerResemblingModel<AnomalyEntity>(ctx.getPart(EntityModelLayers.VILLAGER)), 0.5f, tex, k.sx, k.sy, k.sz));
                case SPIDER -> EntityRendererRegistry.register(type, ctx -> new SimpleMobRenderer<AnomalyEntity, SpiderEntityModel<AnomalyEntity>>(
                        ctx, new SpiderEntityModel<AnomalyEntity>(ctx.getPart(EntityModelLayers.SPIDER)), 0.6f, tex, k.sx, k.sy, k.sz));
            }
        }

        HudRenderCallback.EVENT.register(VhsOverlay::render);

        ClientPlayNetworking.registerGlobalReceiver(HollowBeta.FX_PACKET, (client, handler, buf, sender) -> {
            int type = buf.readVarInt();
            int ticks = buf.readVarInt();
            int arg = buf.readInt();
            client.execute(() -> VhsOverlay.fx(type, ticks, arg));
        });
        ClientPlayNetworking.registerGlobalReceiver(HollowBeta.PC_PACKET, (client, handler, buf, sender) -> {
            int type = buf.readVarInt();
            String arg = buf.readString();
            client.execute(() -> PcController.handle(type, arg));
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (!HollowConfig.get().disclaimerShown) pendingDisclaimer = true;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                VhsOverlay.tick();
                PcController.tick();
                HollowConfig c = HollowConfig.get();
                // свой экран вместо ванильного главного меню
                if (c.customMenu && client.currentScreen != null && client.currentScreen.getClass() == TitleScreen.class) {
                    client.setScreen(new HollowTitleScreen());
                }
                // дисклеймер при первом появлении в мире
                if (pendingDisclaimer && client.player != null && client.world != null && client.currentScreen == null) {
                    pendingDisclaimer = false;
                    client.setScreen(new DisclaimerScreen());
                }
            } catch (Throwable ignored) {
            }
        });

        // кнопка «Hollow Beta» в настройках и в меню паузы
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof OptionsScreen || screen instanceof GameMenuScreen) {
                try {
                    Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Hollow Beta"),
                            b -> client.setScreen(new HollowConfigScreen(screen))).dimensions(6, 6, 90, 20).build());
                } catch (Throwable ignored) {
                }
            }
        });

        // возвращаем обои при выходе (и при старте — на случай, если прошлая игра вылетела)
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> PcController.restoreOnExitIfNeeded());
        if (cfg.restoreWallpaperOnExit) {
            Thread t = new Thread(PcController::restoreOnExitIfNeeded, "hb-wallpaper-recover");
            t.setDaemon(true);
            t.start();
        }

        // /hbpc ... — управление взаимодействием с ПК
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("hbpc")
                        .then(ClientCommandManager.literal("on").executes(ctx -> {
                            HollowConfig c = HollowConfig.get();
                            c.pcConsent = true; c.disclaimerShown = true; c.save();
                            ctx.getSource().sendFeedback(Text.literal("Hollow Beta: взаимодействие с ПК включено"));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("off").executes(ctx -> {
                            HollowConfig c = HollowConfig.get();
                            c.pcConsent = false; c.save();
                            ctx.getSource().sendFeedback(Text.literal("Hollow Beta: взаимодействие с ПК выключено"));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("cleanup").executes(ctx -> {
                            int n = PcController.cleanup();
                            ctx.getSource().sendFeedback(Text.literal("Hollow Beta: удалено объектов: " + n + ", обои возвращены"));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("restore").executes(ctx -> {
                            PcController.restoreWallpaper();
                            ctx.getSource().sendFeedback(Text.literal("Hollow Beta: обои возвращены"));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("test")
                                .then(ClientCommandManager.argument("what", StringArgumentType.word()).executes(ctx -> {
                                    if (!PcController.canAct()) {
                                        ctx.getSource().sendFeedback(Text.literal("Сначала согласись в дисклеймере или введи /hbpc on"));
                                        return 0;
                                    }
                                    PcController.test(StringArgumentType.getString(ctx, "what"));
                                    return 1;
                                })))));
    }
}
