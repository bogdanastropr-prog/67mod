package net.bogdanastro.hollowbeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.bogdanastro.hollowbeta.AnomalyEntity.Kind;
import net.bogdanastro.hollowbeta.HollowConfig.Mode;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Каталог ~270 событий. Часть — уникальные механики, часть — параметрические варианты
 * (один звук × разные направления, один эффект × разные цвета и т.д.). Каждое включается/выключается в настройках.
 */
public final class EventCatalog {
    private EventCatalog() {}

    public record EventDef(String id, String label, String cat, int minDread, int weight, Mode def, boolean entity, boolean overworldOnly,
                           Consumer<ServerPlayerEntity> run) {}

    public static final List<EventDef> ALL = new ArrayList<>();
    public static final String[] CATS = {"audio", "screen", "chat", "world", "entity", "dimension", "pc", "achievement"};
    public static final String[] CAT_RU = {"Звуки", "Экран", "Чат и надписи", "Мир", "Существа", "Измерения", "Компьютер", "Достижения"};

    private static void add(String id, String label, String cat, int minDread, int weight, Mode def, boolean entity, boolean ow, Consumer<ServerPlayerEntity> run) {
        ALL.add(new EventDef(id, label, cat, minDread, weight, def, entity, ow, run));
    }

    public static EventDef byId(String id) {
        for (EventDef e : ALL) if (e.id().equals(id)) return e;
        return null;
    }

    private record Snd(String key, String ru, SoundEvent s, float vol, int dread) {}

    static {
        build();
    }

    private static void build() {
        // ---------------------------------------------------------------- ЗВУКИ: 21 звук × 3 места = 63
        Snd[] sounds = {
            new Snd("whisper", "Шёпот", ModSounds.WHISPER, 1.0f, 0), new Snd("knock", "Стук", ModSounds.KNOCK, 1.2f, 5),
            new Snd("bell", "Колокол", ModSounds.BELL, 2.5f, 10), new Snd("musicbox", "Музыкальная шкатулка", ModSounds.MUSICBOX, 1.4f, 12),
            new Snd("piano", "Пианино", ModSounds.PIANO, 2.0f, 15), new Snd("radio", "Радио", ModSounds.RADIO, 1.2f, 15),
            new Snd("creak", "Скрип", ModSounds.CREAK, 1.2f, 8), new Snd("breath", "Дыхание", ModSounds.BREATH, 1.0f, 20),
            new Snd("wind", "Мёртвый ветер", ModSounds.WIND, 1.0f, 0), new Snd("glitch", "Цифровой сбой", ModSounds.GLITCH, 1.0f, 20),
            new Snd("tinnitus", "Звон в ушах", ModSounds.TINNITUS, 0.7f, 25), new Snd("laugh", "Детский смех", ModSounds.LAUGH, 1.2f, 30),
            new Snd("slam", "Хлопок двери", ModSounds.DOOR_SLAM, 1.5f, 18), new Snd("shelf", "Падающая полка", ModSounds.SHELF, 1.6f, 12),
            new Snd("scream", "Крик", ModSounds.SCREAM2, 1.4f, 40), new Snd("heart", "Сердцебиение", ModSounds.HEARTBEAT, 1.0f, 25),
            new Snd("static", "Помехи", ModSounds.STATIC, 1.0f, 15), new Snd("drip", "Капли", ModSounds.DRIP, 1.0f, 0),
            new Snd("rumble", "Гул земли", ModSounds.RUMBLE, 1.5f, 30), new Snd("screech", "Визг", ModSounds.SCREECH, 1.0f, 45),
            new Snd("buzz", "Гудение ламп", ModSounds.BUZZ, 1.0f, 5)
        };
        String[][] places = {{"behind", "за спиной", "5"}, {"side", "сбоку", "9"}, {"far", "вдалеке", "38"}};
        for (Snd sn : sounds) {
            for (String[] pl : places) {
                final String where = pl[0];
                final double dist = Double.parseDouble(pl[2]);
                boolean echo = !where.equals("behind");
                add("snd_" + sn.key() + "_" + where, sn.ru() + " " + pl[1], "audio", sn.dread(), 3, Mode.ON, false, false,
                        p -> Prim.snd(p, sn.s(), where, dist, sn.vol(), echo));
            }
        }

        // ---------------------------------------------------------------- ЭКРАН (~37)
        int[] colors = {0x8a0000, 0x0a4a0a, 0x4a0a6a, 0x0a1a6a, 0x303030, 0x8a5a00, 0x400010, 0x000000};
        String[] cname = {"красный", "зелёный", "фиолетовый", "синий", "серый", "янтарный", "бордовый", "чёрный"};
        for (int i = 0; i < colors.length; i++) {
            final int c = colors[i];
            add("tint_" + i, "Небо и мир — " + cname[i], "screen", 20 + i * 3, 3, Mode.ON, false, false, p -> {
                Prim.tint(p, c, 500 + p.getRandom().nextInt(400));
                if (c == 0x8a0000) Prim.grant(p, "red_sky");
                DreadManager.playTo(p, ModSounds.DRONE, p.getX(), p.getY(), p.getZ(), Prim.v(0.8f), 0.8f);
            });
        }
        int[] bt = {40, 70, 120};
        for (int i = 0; i < bt.length; i++) {
            final int t = bt[i];
            add("blackout_" + i, "Чёрный экран " + (t / 20) + " с", "screen", 30 + i * 8, 3, Mode.ON, false, false, p -> {
                Fx.fx(p, Fx.BLACKOUT, t);
                DreadManager.playTo(p, ModSounds.HEARTBEAT, p.getX(), p.getY(), p.getZ(), Prim.v(1.0f), 1.0f);
                DreadManager.later(t / 2, () -> Events.torchOut(p));
            });
        }
        int[] gl = {30, 60, 120};
        for (int i = 0; i < gl.length; i++) {
            final int t = gl[i];
            add("glitch_" + i, "Сбой картинки " + (t / 20 + 1) + " с", "screen", 22 + i * 6, 4, Mode.ON, false, false, p -> {
                Fx.fx(p, Fx.GLITCH, t);
                DreadManager.playTo(p, ModSounds.GLITCH, p.getX(), p.getY(), p.getZ(), Prim.v(0.9f), 1.0f);
            });
            add("static_" + i, "Помехи экрана " + (t / 20 + 1) + " с", "screen", 28 + i * 6, 3, Mode.ON, false, false, p -> {
                Fx.fx(p, Fx.STATIC, t);
                DreadManager.playTo(p, ModSounds.STATIC, p.getX(), p.getY(), p.getZ(), Prim.v(0.9f), 1.0f);
            });
        }
        add("pulse_a", "Красная пульсация", "screen", 25, 3, Mode.ON, false, false, p -> Fx.fx(p, Fx.PULSE, 60));
        add("pulse_b", "Пульс и сердцебиение", "screen", 35, 3, Mode.ON, false, false, p -> {
            Fx.fx(p, Fx.PULSE, 100);
            DreadManager.playTo(p, ModSounds.HEARTBEAT, p.getX(), p.getY(), p.getZ(), Prim.v(1.2f), 1.1f);
        });
        for (int i = 0; i < Lore.TEXT_FLASH.length; i++) {
            final int k = i;
            add("flash_" + i, "Надпись «" + Lore.TEXT_FLASH[i] + "»", "screen", 30 + (i % 4) * 6, 2, Mode.ON, false, false, p -> {
                Fx.fx(p, Fx.TEXT, 40, k);
                DreadManager.playTo(p, ModSounds.STINGER, p.getX(), p.getY(), p.getZ(), Prim.v(0.8f), 0.9f);
            });
        }
        for (int i = 0; i < 6; i++) {
            final int k = i;
            add("scare_" + i, "Скример №" + (i + 1), "screen", 40 + i * 4, 2, Mode.ON, false, false, p -> Prim.jump(p, k, false));
        }

        // ---------------------------------------------------------------- ЧАТ, ТИТРЫ, ПОЛОСА (~40)
        for (int i = 0; i < Lore.CHAT_LINES.length; i++) {
            final String line = Lore.CHAT_LINES[i];
            add("chat_" + i, "Чат: «" + (line.length() > 28 ? line.substring(0, 28) + "…" : line) + "»", "chat", 10 + (i % 5) * 4, 3, Mode.ON, false, false,
                    p -> p.sendMessage(Text.literal(line).formatted(line.startsWith("<") ? Formatting.WHITE : Formatting.DARK_RED)));
        }
        String[] joiners = {"Безымянный", "tester_04", "Герой", "Старый_Стив", "Player"};
        for (int i = 0; i < joiners.length; i++) {
            final String n = joiners[i];
            add("join_" + i, "Фейковый вход: " + n, "chat", 18 + i * 3, 2, Mode.ON, false, false, p -> Prim.joinMessage(p, n));
        }
        add("left_me", "Фейковый выход игрока", "chat", 20, 2, Mode.ON, false, false,
                p -> p.getServer().getPlayerManager().broadcast(Text.literal("tester_04 вышел из игры").formatted(Formatting.YELLOW), false));
        add("conversation", "Переписка с tester_04", "chat", 30, 2, Mode.ONCE, false, false, p -> {
            for (int i = 0; i < Lore.CONVERSATION.length; i++) {
                final String line = Lore.CONVERSATION[i];
                DreadManager.laterPlayer(60 + i * 90, p.getUuid(), pl -> pl.sendMessage(Text.literal(line)));
            }
        });
        for (int i = 0; i < Lore.TITLES.length; i++) {
            final String[] t = Lore.TITLES[i];
            add("title_" + i, "Титр «" + t[0] + "»", "chat", 20 + i * 3, 2, Mode.ON, false, false, p -> Fx.title(p, t[0], t[1], 5, 40, 20));
        }
        for (int i = 0; i < Lore.ACTIONBAR.length; i++) {
            final String t = Lore.ACTIONBAR[i];
            add("bar_" + i, "Шёпот над хотбаром: " + t, "chat", 8 + i, 3, Mode.ON, false, false,
                    p -> p.sendMessage(Text.literal(t).formatted(Formatting.DARK_GRAY, Formatting.ITALIC), true));
        }

        // ---------------------------------------------------------------- МИР (~28)
        add("torch_out", "Гаснут факелы и свечи", "world", 22, 6, Mode.ON, false, false, Events::torchOut);
        add("lamps", "Мерцают лампы", "world", 20, 5, Mode.ON, false, false, Events::lamps);
        add("doors_open", "Двери открываются сами", "world", 20, 5, Mode.ON, false, false, p -> Events.doors(p, false));
        add("doors_slam", "Двери открываются, хлопок", "world", 28, 3, Mode.ON, false, false, p -> Events.doors(p, true));
        for (int i = 0; i < Lore.SIGNS.length; i++) {
            final int k = i;
            add("sign_" + i, "Табличка с посланием №" + (i + 1), "world", 28, 3, Mode.ON, false, true, p -> Events.sign(p, k));
        }
        add("grave", "Могила с твоим именем", "world", 40, 2, Mode.ONCE, false, true, Events::grave);
        add("dusk", "Внезапные сумерки", "world", 40, 2, Mode.ONCE, false, true, Events::dusk);
        add("rain", "Дождь без причины", "world", 15, 3, Mode.ON, false, true, p -> p.getServerWorld().setWeather(0, 2400, true, false));
        add("thunder", "Гроза", "world", 25, 3, Mode.ON, false, true, p -> p.getServerWorld().setWeather(0, 2400, true, true));
        add("clear", "Внезапный штиль", "world", 20, 2, Mode.ON, false, true, p -> {
            p.getServerWorld().setWeather(6000, 0, false, false);
            DreadManager.playTo(p, ModSounds.TINNITUS, p.getX(), p.getY(), p.getZ(), Prim.v(0.6f), 1.0f);
        });
        add("lightning_far", "Тихая молния вдали", "world", 20, 4, Mode.ON, false, true, p -> Events.lightning(p, 45, 80));
        add("lightning_near", "Молния рядом", "world", 40, 2, Mode.ON, false, true, p -> {
            Events.lightning(p, 18, 30);
            DreadManager.playTo(p, ModSounds.IMPACT, p.getX(), p.getY(), p.getZ(), Prim.v(1.0f), 0.8f);
        });
        add("chunk_1", "Пропал один чанк", "world", 25, 3, Mode.ON, false, true, p -> Prim.vanishChunks(p, 1, 40, 120, 300));
        add("chunk_3", "Пропали три чанка", "world", 35, 3, Mode.ON, false, true, p -> Prim.vanishChunks(p, 3, 40, 120, 400));
        add("chunk_far", "Пропал дальний край мира", "world", 30, 3, Mode.ON, false, true, p -> Prim.vanishChunks(p, 6, 90, 120, 500));
        add("chunk_long", "Чанк пропал надолго", "world", 45, 2, Mode.ON, false, true, p -> Prim.vanishChunks(p, 2, 32, 64, 1200));
        add("note_item", "Записка в инвентаре", "world", 35, 3, Mode.ON, false, false, p -> p.giveItemStack(Lore.note(p.getName().getString())));
        add("vertigo", "Головокружение", "world", 35, 3, Mode.ON, false, false, p -> {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 160, 0, false, false, false));
            DreadManager.playTo(p, ModSounds.TINNITUS, p.getX(), p.getY(), p.getZ(), Prim.v(0.6f), 1.0f);
        });
        add("darkness_s", "Короткая тьма", "world", 30, 5, Mode.ON, false, false,
                p -> p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 100, 0, false, false, false)));
        add("darkness_l", "Долгая тьма", "world", 45, 3, Mode.ON, false, false, p -> {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 320, 0, false, false, false));
            DreadManager.playTo(p, ModSounds.DRONE, p.getX(), p.getY(), p.getZ(), Prim.v(1.0f), 0.7f);
        });
        add("slow", "Ноги тяжелеют", "world", 40, 2, Mode.ON, false, false, p -> {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 140, 1, false, false, false));
            DreadManager.playTo(p, ModSounds.BREATH, p.getX(), p.getY(), p.getZ(), Prim.v(1.0f), 0.7f);
        });
        add("footsteps_a", "Шаги по кругу", "world", 12, 5, Mode.ON, false, false, p -> Dimensions.footsteps(p, 6));
        add("footsteps_b", "Долгие шаги за спиной", "world", 20, 4, Mode.ON, false, false, p -> Dimensions.footsteps(p, 12));
        add("shake_small", "Дрожит земля", "world", 35, 3, Mode.ON, false, false, p -> {
            Prim.shake(p, 0.8);
            DreadManager.playTo(p, ModSounds.RUMBLE, p.getX(), p.getY(), p.getZ(), Prim.v(1.5f), 0.7f);
        });

        // ---------------------------------------------------------------- СУЩЕСТВА (~36)
        add("missing_watcher", "Отсутствующий вдали", "entity", 30, 6, Mode.ON, true, false, p -> DreadManager.spawnMissing(p, MissingEntity.WATCHER, 30, 45, false));
        add("missing_behind", "Отсутствующий за спиной", "entity", 45, 3, Mode.ON, true, false, p -> DreadManager.spawnMissing(p, MissingEntity.BEHIND, 4, 6, true));
        add("missing_stalk", "Отсутствующий охотится", "entity", 35, 7, Mode.ON, true, false, p -> DreadManager.spawnStalker(p, false));
        add("tester_stand", "Тестировщик стоит спиной", "entity", 38, 4, Mode.ON, true, false, p -> DreadManager.spawnTester(p, TesterEntity.STAND, 15, 25));
        add("tester_mimic", "Тестировщик идёт по следам", "entity", 50, 3, Mode.ON, true, false, p -> DreadManager.spawnTester(p, TesterEntity.MIMIC, 14, 18));
        add("lurker", "Притаившийся в темноте", "entity", 45, 3, Mode.ON, true, false, p -> DreadManager.spawnLurker(p));
        for (Kind k : Kind.values()) {
            if (k == Kind.COLOSSUS) continue;
            boolean persona = k == Kind.NAMELESS;
            add("spawn_" + k.id + "_far", k.ru + " вдали", "entity", 30 + k.ordinal() * 2, 3, Mode.ON, true, false, p -> {
                if (persona) Prim.joinMessage(p, k.ru);
                Prim.spawnKind(p, k, 30, 45, false);
            });
            add("spawn_" + k.id + "_near", k.ru + " рядом", "entity", 45 + k.ordinal() * 2, 2, Mode.ON, true, false, p -> {
                if (persona) Prim.joinMessage(p, k.ru);
                Prim.spawnKind(p, k, 9, 16, k == Kind.SCREAMER || k == Kind.BLIND);
            });
        }
        add("colossus_mega", "МЕГА: пробуждение Колосса", "entity", 70, 2, Mode.ON, true, false, Prim::colossus);

        // ---------------------------------------------------------------- ИЗМЕРЕНИЯ (~27)
        for (int i = 0; i < DimSpecs.ALL.length; i++) {
            DimSpec d = DimSpecs.ALL[i];
            if (d.isUnder() && !d.id.equals("under_1")) continue;
            add("entrance_" + d.id, "Вход: " + d.name, "dimension", 25 + (i % 6) * 6, 2, Mode.ON, false, true, p -> {
                if (Entrances.place(p, d)) {
                    DreadManager.playTo(p, ModSounds.STINGER, p.getX(), p.getY(), p.getZ(), Prim.v(0.8f), 0.7f);
                    p.sendMessage(Text.literal("Там, где раньше ничего не было, появилось что-то.").formatted(Formatting.DARK_GRAY), true);
                }
            });
        }
        add("entrance_random", "Вход в случайное измерение", "dimension", 40, 3, Mode.ON, false, true, p -> Entrances.place(p, DimSpecs.ALL[p.getRandom().nextInt(24)]));
        add("drill_a", "Снизу кто-то стучит", "dimension", 25, 3, Mode.ON, false, true, p -> {
            DreadManager.playTo(p, ModSounds.IMPACT, p.getX(), p.getY() - 6, p.getZ(), Prim.v(1.2f), 0.5f);
            DreadManager.later(30, () -> DreadManager.playTo(p, ModSounds.KNOCK, p.getX(), p.getY() - 8, p.getZ(), Prim.v(1.4f), 0.5f));
        });
        add("drill_b", "Под бедроком что-то движется", "dimension", 40, 2, Mode.ON, false, true,
                p -> DreadManager.playTo(p, ModSounds.RUMBLE, p.getX(), p.getY() - 20, p.getZ(), Prim.v(2.0f), 0.5f));

        // ---------------------------------------------------------------- КОМПЬЮТЕР (~21; только с согласия игрока)
        for (int i = 0; i < Lore.PC_DIALOGS.length; i++) {
            final String msg = Lore.PC_DIALOGS[i];
            add("pc_dialog_" + i, "Системное окно №" + (i + 1), "pc", 50 + i * 2, 1, Mode.ON, false, false, p -> Fx.pc(p, Fx.PC_DIALOG, msg));
        }
        add("pc_note", "Записка на рабочем столе", "pc", 30, 3, Mode.ON, false, false, p -> Fx.pc(p, Fx.PC_NOTE, ""));
        add("pc_folders", "Новые папки на рабочем столе", "pc", 45, 2, Mode.ON, false, false, p -> Fx.pc(p, Fx.PC_FOLDERS, ""));
        for (int i = 0; i < 3; i++) {
            final String v = String.valueOf(i);
            add("pc_wall_" + i, "Смена обоев №" + (i + 1), "pc", 65 + i * 5, 1, Mode.ONCE, false, false, p -> Fx.pc(p, Fx.PC_WALLPAPER, v));
        }
        add("pc_notepad", "Блокнот открывается сам", "pc", 60, 1, Mode.ONCE, false, false, p -> Fx.pc(p, Fx.PC_NOTEPAD, ""));
        for (int i = 0; i < 4; i++) {
            final String t = Lore.TITLES[i][0];
            add("pc_title_" + i, "Заголовок окна: " + t, "pc", 30 + i * 3, 2, Mode.ON, false, false, p -> Fx.pc(p, Fx.PC_TITLE, t));
        }
        add("pc_shake", "Окно игры трясётся", "pc", 40, 2, Mode.ON, false, false, p -> Fx.pc(p, Fx.PC_SHAKE, ""));
        add("pc_beep", "Системный сигнал", "pc", 35, 2, Mode.ON, false, false, p -> Fx.pc(p, Fx.PC_BEEP, ""));
        add("pc_cascade", "Каскад окон", "pc", 70, 1, Mode.ONCE, false, false, p -> Fx.pc(p, Fx.PC_CASCADE, ""));

        // ---------------------------------------------------------------- ДОСТИЖЕНИЯ (24)
        for (String a : AchIds.ALL) {
            add("ach_" + a, "Странное достижение: " + a, "achievement", 10 + (a.length() % 5) * 6, 2, Mode.ONCE, false, false, p -> {
                Prim.grant(p, a);
                DreadManager.playTo(p, ModSounds.STINGER, p.getX(), p.getY(), p.getZ(), Prim.v(0.5f), 1.2f);
            });
        }
    }
}
