package net.bogdanastro.hollowbeta.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import net.bogdanastro.hollowbeta.EventCatalog;
import net.bogdanastro.hollowbeta.EventCatalog.EventDef;
import net.bogdanastro.hollowbeta.HollowConfig;
import net.bogdanastro.hollowbeta.HollowConfig.Mode;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Настройки Hollow Beta: геймплей, эффекты, события (вкл / выкл / один раз), компьютер, интерфейс. */
public class HollowConfigScreen extends Screen {
    private static final String[] TABS = {"Геймплей", "Эффекты", "События", "Компьютер", "Интерфейс"};
    private static final int PER_PAGE = 16;

    private final Screen parent;
    private int tab = 0;
    private int evPage = 0;
    private int catFilter = -1;     // -1 — все категории
    private String info = "";

    public HollowConfigScreen(Screen parent) {
        super(Text.literal("Настройки Hollow Beta"));
        this.parent = parent;
    }

    private void rebuild() {
        if (client != null) this.init(client, width, height);
    }

    @Override
    protected void init() {
        int tw = Math.min(100, (width - 20) / 5 - 2);
        int tx = width / 2 - (tw * 5 + 8) / 2;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            addDrawableChild(ButtonWidget.builder(Text.literal((i == tab ? "[ " : "") + TABS[i] + (i == tab ? " ]" : "")), x -> {
                tab = idx;
                rebuild();
            }).dimensions(tx + i * (tw + 2), 22, tw, 20).build());
        }
        HollowConfig c = HollowConfig.get();
        int cw = Math.min(320, width - 20);
        int x = width / 2 - cw / 2;
        int y = 50;
        switch (tab) {
            case 0 -> {
                toggle(x, y, cw, "Мод включён", () -> c.enabled, v -> c.enabled = v); y += 21;
                cycle(x, y, cw, "Тишина после входа", new int[]{0, 1, 2, 3, 5, 8, 10}, () -> c.graceMinutes, v -> c.graceMinutes = v, v -> v + " мин"); y += 21;
                cycle(x, y, cw, "Интервал событий: минимум", new int[]{10, 15, 20, 25, 30, 45, 60, 90, 120}, () -> c.intervalMinSec, v -> c.intervalMinSec = v, v -> v + " с"); y += 21;
                cycle(x, y, cw, "Интервал событий: максимум", new int[]{20, 30, 45, 60, 70, 90, 120, 180, 300}, () -> c.intervalMaxSec, v -> c.intervalMaxSec = v, v -> v + " с"); y += 21;
                cycle(x, y, cw, "Интенсивность", new int[]{0, 1, 2, 3}, () -> c.intensity, v -> c.intensity = v, v -> new String[]{"Спокойно", "Обычно", "Жёстко", "Кошмар"}[v]); y += 21;
                toggle(x, y, cw, "Чем страшнее, тем чаще", () -> c.dreadScaling, v -> c.dreadScaling = v); y += 21;
                toggle(x, y, cw, "Отсутствующий охотится", () -> c.stalkerEnabled, v -> c.stalkerEnabled = v); y += 21;
                cycle(x, y, cw, "Пауза между его появлениями", new int[]{0, 1, 2, 3, 5, 10}, () -> c.stalkerCooldownMin, v -> c.stalkerCooldownMin = v, v -> v + " мин"); y += 21;
                cycle(x, y, cw, "Взгляд до его исчезновения", new int[]{3, 5, 8, 12, 20}, () -> c.stareVanishSec, v -> c.stareVanishSec = v, v -> v + " с"); y += 21;
                cycle(x, y, cw, "Урон скримера", new int[]{0, 2, 4, 6, 8, 12}, () -> c.jumpscareDamage, v -> c.jumpscareDamage = v, v -> v == 0 ? "нет" : v + " (" + (v / 2) + " ♥)"); y += 21;
                toggle(x, y, cw, "Строить часовню, дом, лабораторию, антенну", () -> c.buildStructures, v -> c.buildStructures = v);
                info = "Геймплей применяется на стороне хоста мира / сервера.";
            }
            case 1 -> {
                toggle(x, y, cw, "Громкие звуки (выкл. — приглушённые)", () -> c.loudSounds, v -> c.loudSounds = v); y += 21;
                toggle(x, y, cw, "Резкие скримеры с картинкой", () -> c.jumpscares, v -> c.jumpscares = v); y += 21;
                toggle(x, y, cw, "«Бан» из мира после двери в библиотеке", () -> c.fakeBan, v -> c.fakeBan = v); y += 21;
                toggle(x, y, cw, "Чудовища и искажённые игроки", () -> c.anomalyEntities, v -> c.anomalyEntities = v); y += 21;
                toggle(x, y, cw, "Существа отвечают на сообщения в чате", () -> c.chatReplies, v -> c.chatReplies = v); y += 21;
                toggle(x, y, cw, "Входы в измерения", () -> c.dimensions, v -> c.dimensions = v); y += 21;
                toggle(x, y, cw, "Бедрок ломается киркой (быстрые удары)", () -> c.bedrockBreaking, v -> c.bedrockBreaking = v); y += 21;
                toggle(x, y, cw, "Пропадающие чанки (только на твоём экране)", () -> c.chunkVanish, v -> c.chunkVanish = v); y += 21;
                toggle(x, y, cw, "Смена цвета неба и экрана", () -> c.tintEffects, v -> c.tintEffects = v); y += 21;
                toggle(x, y, cw, "Меньше вспышек и стробирования", () -> c.reduceFlashes, v -> c.reduceFlashes = v);
                info = "Хочешь тише — выключи громкие звуки и скримеры.";
            }
            case 2 -> {
                // фильтр по категориям и список событий
                String catName = catFilter < 0 ? "ВСЕ" : EventCatalog.CAT_RU[catFilter];
                addDrawableChild(ButtonWidget.builder(Text.literal("Категория: " + catName), b -> {
                    catFilter = catFilter + 1 >= EventCatalog.CATS.length ? -1 : catFilter + 1;
                    evPage = 0;
                    rebuild();
                }).dimensions(width / 2 - 170, 46, 168, 20).build());
                if (catFilter >= 0) {
                    final String cat = EventCatalog.CATS[catFilter];
                    addDrawableChild(ButtonWidget.builder(Text.literal("Категория: " + (c.disabledCats.contains(cat) ? "ВЫКЛ" : "ВКЛ")), b -> {
                        if (c.disabledCats.contains(cat)) c.disabledCats.remove(cat); else c.disabledCats.add(cat);
                        rebuild();
                    }).dimensions(width / 2 + 2, 46, 168, 20).build());
                }
                List<EventDef> list = new ArrayList<>();
                for (EventDef e : EventCatalog.ALL) if (catFilter < 0 || e.cat().equals(EventCatalog.CATS[catFilter])) list.add(e);
                int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
                evPage = Math.max(0, Math.min(pages - 1, evPage));
                int colW = Math.min(205, (width - 30) / 2);
                for (int i = 0; i < PER_PAGE && evPage * PER_PAGE + i < list.size(); i++) {
                    EventDef e = list.get(evPage * PER_PAGE + i);
                    int bx = width / 2 - colW - 2 + (i % 2) * (colW + 4);
                    int by = 70 + (i / 2) * 21;
                    evButton(bx, by, colW, e);
                }
                int ny = 70 + (PER_PAGE / 2) * 21 + 2;
                addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> { evPage--; rebuild(); }).dimensions(width / 2 - 70, ny, 40, 20).build());
                addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> { evPage++; rebuild(); }).dimensions(width / 2 + 30, ny, 40, 20).build());
                info = "Событий: " + list.size() + " · стр. " + (evPage + 1) + "/" + pages + " · клик: ВКЛ → ВЫКЛ → ОДИН РАЗ";
            }
            case 3 -> {
                toggle(x, y, cw, "Согласие на взаимодействие с ПК", () -> c.pcConsent, v -> { c.pcConsent = v; c.disclaimerShown = true; }); y += 21;
                toggle(x, y, cw, "Папки и .txt на рабочем столе", () -> c.pcFiles, v -> c.pcFiles = v); y += 21;
                toggle(x, y, cw, "Смена обоев (Windows)", () -> c.pcWallpaper, v -> c.pcWallpaper = v); y += 21;
                toggle(x, y, cw, "Блокнот открывается сам", () -> c.pcNotepad, v -> c.pcNotepad = v); y += 21;
                toggle(x, y, cw, "Заголовок окна и тряска окна игры", () -> c.pcWindowTitle, v -> c.pcWindowTitle = v); y += 21;
                toggle(x, y, cw, "Окна ошибок и системный сигнал", () -> c.pcDialogs, v -> c.pcDialogs = v); y += 21;
                toggle(x, y, cw, "Возвращать обои при выходе", () -> c.restoreWallpaperOnExit, v -> c.restoreWallpaperOnExit = v); y += 21;
                cycle(x, y, cw, "Максимум файлов", new int[]{5, 10, 15, 25, 40}, () -> c.pcMaxFiles, v -> c.pcMaxFiles = v, v -> String.valueOf(v)); y += 26;
                addDrawableChild(ButtonWidget.builder(Text.literal("Убрать всё созданное и вернуть обои"), b -> {
                    int n = PcController.cleanup();
                    info = "Удалено объектов: " + n + ", обои возвращены.";
                }).dimensions(x, y, cw, 20).build());
                info = "Выключи согласие — и мод больше ничего не тронет на компьютере.";
            }
            default -> {
                toggle(x, y, cw, "Своё главное меню", () -> c.customMenu, v -> c.customMenu = v); y += 21;
                toggle(x, y, cw, "Звук выбора кнопок", () -> c.menuHoverSound, v -> c.menuHoverSound = v); y += 21;
                toggle(x, y, cw, "VHS-оверлей рядом с сущностью", () -> c.vhsOverlay, v -> c.vhsOverlay = v); y += 21;
                toggle(x, y, cw, "Надпись «Minecraft Beta 1.7.3» в углу", () -> c.versionLabel, v -> c.versionLabel = v); y += 21;
                cycle(x, y, cw, "Смена фона меню", new int[]{6, 8, 12, 20, 30}, () -> c.menuBgSeconds, v -> c.menuBgSeconds = v, v -> v + " с");
                info = "Свои скриншоты для фона: PNG в config/hollowbeta/backgrounds/";
            }
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close()).dimensions(width / 2 - 100, height - 28, 200, 20).build());
    }

    private void toggle(int x, int y, int w, String label, Supplier<Boolean> get, Consumer<Boolean> set) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label + ": " + (get.get() ? "ВКЛ" : "ВЫКЛ")), b -> {
            set.accept(!get.get());
            b.setMessage(Text.literal(label + ": " + (get.get() ? "ВКЛ" : "ВЫКЛ")));
        }).dimensions(x, y, w, 20).build());
    }

    private void cycle(int x, int y, int w, String label, int[] vals, Supplier<Integer> get, Consumer<Integer> set, Function<Integer, String> fmt) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label + ": " + fmt.apply(get.get())), b -> {
            int cur = get.get(), idx = 0;
            for (int i = 0; i < vals.length; i++) if (vals[i] == cur) idx = i;
            int next = vals[(idx + 1) % vals.length];
            set.accept(next);
            b.setMessage(Text.literal(label + ": " + fmt.apply(next)));
        }).dimensions(x, y, w, 20).build());
    }

    private static String modeName(Mode m) {
        return switch (m) {
            case ON -> "ВКЛ";
            case OFF -> "ВЫКЛ";
            case ONCE -> "ОДИН РАЗ";
        };
    }

    private static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private void evButton(int x, int y, int w, EventDef e) {
        HollowConfig c = HollowConfig.get();
        addDrawableChild(ButtonWidget.builder(Text.literal(shorten(e.label(), 26) + ": " + modeName(c.modeOf(e.id(), e.def()))), b -> {
            Mode cur = c.modeOf(e.id(), e.def());
            Mode next = switch (cur) {
                case ON -> Mode.OFF;
                case OFF -> Mode.ONCE;
                case ONCE -> Mode.ON;
            };
            c.setMode(e.id(), next);
            b.setMessage(Text.literal(shorten(e.label(), 26) + ": " + modeName(next)));
        }).dimensions(x, y, w, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xF0060608);
        ctx.drawCenteredTextWithShadow(textRenderer, "HOLLOW BETA — настройки", width / 2, 8, 0xFFCC2222);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, info, width / 2, height - 42, 0xFF909090);
    }

    @Override
    public void removed() {
        HollowConfig.get().save();
    }

    @Override
    public void close() {
        HollowConfig.get().save();
        if (client != null) client.setScreen(parent);
    }
}
