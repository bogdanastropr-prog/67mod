package net.bogdanastro.hollowbeta;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

/** Конфиг мода: config/hollowbeta.json. Меняется и в игре (Настройки Hollow Beta), и руками. */
public class HollowConfig {
    public enum Mode { ON, OFF, ONCE }

    // ---------------- геймплей (сервер)
    public boolean enabled = true;
    public int graceMinutes = 2;             // тишина после входа
    public int intervalMinSec = 25;          // интервал между событиями, мин
    public int intervalMaxSec = 70;          // интервал между событиями, макс
    public int intensity = 1;                // 0 спокойно, 1 обычно, 2 жёстко, 3 кошмар
    public boolean dreadScaling = true;      // чем выше «страх», тем чаще события
    public boolean stalkerEnabled = true;    // Отсутствующий вообще появляется
    public int stalkerCooldownMin = 2;       // минимум минут между его появлениями
    public int stareVanishSec = 8;           // сколько секунд смотреть, чтобы он растворился
    public int jumpscareDamage = 6;          // урон от скримера (0 — без урона)
    public boolean buildStructures = true;   // строить часовню, дом, лабораторию, антенну
    public boolean loudSounds = true;        // громкие звуки и скримеры на полную (выкл. — приглушённые)
    public boolean jumpscares = true;        // резкие скримеры с картинкой
    public boolean fakeBan = true;           // «бан» в мире после двери в библиотеке (кик с сообщением)
    public boolean bedrockBreaking = true;   // бедрок ломается киркой (быстрые удары)
    public boolean dimensions = true;        // входы в измерения
    public boolean chunkVanish = true;       // «пропадающие» чанки вокруг игрока (только у тебя на экране)
    public boolean tintEffects = true;       // смена цвета неба/экрана
    public boolean anomalyEntities = true;   // чудовища и искажённые игроки
    public boolean chatReplies = true;       // существа отвечают на сообщения в чате
    public Map<String, String> events = new LinkedHashMap<>(); // id -> ON / OFF / ONCE
    public java.util.List<String> disabledCats = new java.util.ArrayList<>(); // выключенные категории событий

    // ---------------- компьютер (клиент)
    public boolean disclaimerShown = false;
    public boolean pcConsent = false;        // согласие из дисклеймера: без него НИЧЕГО не трогаем
    public boolean pcFiles = true;           // папки и .txt
    public boolean pcWallpaper = true;       // смена обоев (Windows)
    public boolean pcNotepad = true;         // самооткрывающийся блокнот
    public boolean pcWindowTitle = true;     // глюки заголовка окна игры
    public boolean pcDialogs = true;         // поддельные системные окна (Windows)
    public boolean restoreWallpaperOnExit = true;
    public int pcMaxFiles = 15;

    // ---------------- интерфейс (клиент)
    public boolean customMenu = true;
    public boolean menuHoverSound = true;
    public boolean vhsOverlay = true;
    public boolean versionLabel = true;      // надпись «Minecraft Beta 1.7.3» в углу экрана
    public boolean reduceFlashes = false;    // меньше вспышек/стробирования (фотосенситивность)
    public int menuBgSeconds = 12;

    // ------------------------------------------------------------------
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static HollowConfig instance;

    public static synchronized HollowConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hollowbeta.json");
    }

    public static HollowConfig load() {
        Path f = file();
        try {
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                    HollowConfig c = GSON.fromJson(r, HollowConfig.class);
                    if (c != null) {
                        if (c.events == null) c.events = new LinkedHashMap<>();
                        if (c.disabledCats == null) c.disabledCats = new java.util.ArrayList<>();
                        return c;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        HollowConfig c = new HollowConfig();
        instance = c;
        c.save();
        return c;
    }

    public synchronized void save() {
        try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            GSON.toJson(this, w);
        } catch (Exception ignored) {
        }
    }

    public Mode modeOf(String id, Mode def) {
        String s = events.get(id);
        if (s == null) return def;
        try {
            return Mode.valueOf(s);
        } catch (IllegalArgumentException e) {
            return def;
        }
    }

    public void setMode(String id, Mode m) {
        events.put(id, m.name());
    }

    /** Множитель частоты по пресету интенсивности. */
    public double intensityFactor() {
        return switch (Math.max(0, Math.min(3, intensity))) {
            case 0 -> 0.6;
            case 2 -> 1.6;
            case 3 -> 2.5;
            default -> 1.0;
        };
    }
}
