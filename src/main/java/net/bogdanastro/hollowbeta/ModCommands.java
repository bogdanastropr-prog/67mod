package net.bogdanastro.hollowbeta;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** /hollowbeta ... — для тестов и съёмок (нужен оп-уровень 2). */
public final class ModCommands {
    private ModCommands() {}

    private static final String[] PLACES = {Structures.CHAPEL, Structures.HOUSE, Structures.BUNKER, Structures.ANTENNA};

    private static List<String> dimIds() {
        List<String> l = new ArrayList<>();
        for (DimSpec d : DimSpecs.ALL) l.add(d.id);
        return l;
    }

    public static void register(CommandDispatcher<ServerCommandSource> d) {
        d.register(CommandManager.literal("hollowbeta")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.literal("dim")
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> CommandSource.suggestMatching(dimIds(), b))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    DimSpec s = DimSpecs.byId(StringArgumentType.getString(ctx, "id"));
                                    if (s == null) { ctx.getSource().sendError(Text.literal("Нет такого измерения.")); return 0; }
                                    boolean ok = Dimensions.enter(p, s, p.getBlockPos());
                                    if (!ok) ctx.getSource().sendError(Text.literal("Не получилось (кулдаун 6 с или измерение не загрузилось)."));
                                    return ok ? 1 : 0;
                                })))
                .then(CommandManager.literal("leave").executes(ctx -> {
                    Dimensions.leave(ctx.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(CommandManager.literal("entrance")
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> CommandSource.suggestMatching(dimIds(), b))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    DimSpec s = DimSpecs.byId(StringArgumentType.getString(ctx, "id"));
                                    if (s == null) { ctx.getSource().sendError(Text.literal("Нет такого измерения.")); return 0; }
                                    boolean ok = Entrances.place(p, s);
                                    if (!ok) ctx.getSource().sendError(Text.literal("Не нашлось места."));
                                    return ok ? 1 : 0;
                                })))
                .then(CommandManager.literal("summon")
                        .then(CommandManager.argument("kind", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    List<String> l = new ArrayList<>();
                                    for (AnomalyEntity.Kind k : AnomalyEntity.Kind.values()) l.add(k.id);
                                    return CommandSource.suggestMatching(l, b);
                                })
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    String id = StringArgumentType.getString(ctx, "kind");
                                    for (AnomalyEntity.Kind k : AnomalyEntity.Kind.values()) {
                                        if (k.id.equals(id)) {
                                            boolean ok = Prim.spawnKind(p, k, 14, 24, false);
                                            if (!ok) ctx.getSource().sendError(Text.literal("Не нашлось места."));
                                            return ok ? 1 : 0;
                                        }
                                    }
                                    ctx.getSource().sendError(Text.literal("Нет такого существа."));
                                    return 0;
                                })))
                .then(CommandManager.literal("colossus").executes(ctx -> {
                    Prim.colossus(ctx.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(CommandManager.literal("tp")
                        .then(CommandManager.argument("place", StringArgumentType.word())
                                .suggests((c, b) -> CommandSource.suggestMatching(PLACES, b))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    DreadState st = DreadState.get(ctx.getSource().getServer());
                                    BlockPos c = Structures.posOf(st, StringArgumentType.getString(ctx, "place"));
                                    if (c == null) { ctx.getSource().sendError(Text.literal("Это место ещё не построено.")); return 0; }
                                    p.teleport(ctx.getSource().getServer().getOverworld(), c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0f, 0f);
                                    return 1;
                                })))
                .then(CommandManager.literal("build")
                        .then(CommandManager.argument("place", StringArgumentType.word())
                                .suggests((c, b) -> CommandSource.suggestMatching(PLACES, b))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    boolean ok = Structures.buildAt(ctx.getSource().getServer(), StringArgumentType.getString(ctx, "place"), p.getBlockPos().down());
                                    if (!ok) ctx.getSource().sendError(Text.literal("Не удалось построить (смотри лог)."));
                                    return ok ? 1 : 0;
                                })))
                .then(CommandManager.literal("scare")
                        .executes(ctx -> { Prim.jump(ctx.getSource().getPlayerOrThrow(), -1, true); return 1; })
                        .then(CommandManager.argument("n", IntegerArgumentType.integer(1, 6)).executes(ctx -> {
                            Prim.jump(ctx.getSource().getPlayerOrThrow(), IntegerArgumentType.getInteger(ctx, "n") - 1, true);
                            return 1;
                        })))
                .then(CommandManager.literal("spawn").executes(ctx -> {
                    boolean ok = DreadManager.spawnStalker(ctx.getSource().getPlayerOrThrow(), true);
                    if (!ok) ctx.getSource().sendError(Text.literal("Не нашлось места для спавна."));
                    return ok ? 1 : 0;
                }))
                .then(CommandManager.literal("event")
                        .executes(ctx -> DreadManager.forceEvent(ctx.getSource().getPlayerOrThrow(), null) ? 1 : 0)
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    List<String> ids = new ArrayList<>();
                                    for (EventCatalog.EventDef e : EventCatalog.ALL) ids.add(e.id());
                                    return CommandSource.suggestMatching(ids, b);
                                })
                                .executes(ctx -> {
                                    boolean ok = DreadManager.forceEvent(ctx.getSource().getPlayerOrThrow(), StringArgumentType.getString(ctx, "id"));
                                    if (!ok) ctx.getSource().sendError(Text.literal("Нет такого события."));
                                    return ok ? 1 : 0;
                                })))
                .then(CommandManager.literal("ritual").executes(ctx -> {
                    DreadManager.forceRitual(ctx.getSource().getPlayerOrThrow(), false);
                    return 1;
                }))
                .then(CommandManager.literal("stop").executes(ctx -> {
                    DreadManager.stopAll(ctx.getSource().getServer());
                    ctx.getSource().sendFeedback(() -> Text.literal("Всё стихло. Пока."), false);
                    return 1;
                }))
                .then(CommandManager.literal("tape")
                        .then(CommandManager.argument("n", IntegerArgumentType.integer(1, Lore.TAPE_COUNT)).executes(ctx -> {
                            ctx.getSource().getPlayerOrThrow().giveItemStack(ModItems.tape(IntegerArgumentType.getInteger(ctx, "n") - 1));
                            return 1;
                        })))
                .then(CommandManager.literal("reset").executes(ctx -> {
                    DreadState st = DreadState.get(ctx.getSource().getServer());
                    st.fired.clear();
                    st.tapes.clear();
                    st.markDirty();
                    ctx.getSource().sendFeedback(() -> Text.literal("Одноразовые события и плёнки сброшены."), false);
                    return 1;
                })));
    }
}
