package net.bogdanastro.hollowbeta.client;

import java.awt.Color;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

import net.bogdanastro.hollowbeta.Fx;
import net.bogdanastro.hollowbeta.HollowConfig;
import net.bogdanastro.hollowbeta.Lore;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * ВСЁ взаимодействие с компьютером игрока — только здесь, и только после согласия в дисклеймере.
 * Безопасность: файлы создаются ТОЛЬКО в папке HOLLOW_BETA на рабочем столе, существующие файлы не трогаются
 * и не перезаписываются; всё созданное записывается в манифест и удаляется командой /hbpc cleanup;
 * обои сохраняются и возвращаются; ничего не читается, кроме имени пользователя ОС и пути текущих обоев.
 */
public final class PcController {
    private PcController() {}

    private static final String FOLDER = "HOLLOW_BETA";
    private static long titleResetAt = 0;

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    public static boolean canAct() {
        HollowConfig c = HollowConfig.get();
        return c.disclaimerShown && c.pcConsent;
    }

    // ------------------------------------------------------------------ точка входа от сервера

    public static void handle(int type, String arg) {
        if (!canAct()) return;
        HollowConfig c = HollowConfig.get();
        try {
            switch (type) {
                case Fx.PC_NOTE -> { if (c.pcFiles) async(() -> dropNote()); }
                case Fx.PC_FOLDERS -> { if (c.pcFiles) async(() -> makeFolders("first".equals(arg))); }
                case Fx.PC_WALLPAPER -> { if (c.pcWallpaper) async(() -> setWallpaper(parseVariant(arg))); }
                case Fx.PC_NOTEPAD -> { if (c.pcNotepad) async(() -> openLatestNote()); }
                case Fx.PC_TITLE -> { if (c.pcWindowTitle) glitchTitle(arg); }
                case Fx.PC_DIALOG -> { if (c.pcDialogs) fakeDialog(arg); }
                case Fx.PC_RESTORE -> async(() -> restoreWallpaper());
                case Fx.PC_SHAKE -> { if (c.pcWindowTitle) startShake(); }
                case Fx.PC_BEEP -> { if (c.pcDialogs && !GraphicsEnvironment.isHeadless()) Toolkit.getDefaultToolkit().beep(); }
                case Fx.PC_CASCADE -> { if (c.pcDialogs) cascade(); }
                default -> {}
            }
        } catch (Throwable ignored) {
        }
    }

    private static void async(Runnable r) {
        CompletableFuture.runAsync(() -> {
            try {
                r.run();
            } catch (Throwable ignored) {
            }
        });
    }

    // ------------------------------------------------------------------ пути и манифест

    private static Path dataDir() throws IOException {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("hollowbeta");
        Files.createDirectories(p);
        return p;
    }

    private static Path desktop() {
        Path home = Path.of(System.getProperty("user.home", "."));
        for (String s : new String[]{"Desktop", "OneDrive/Desktop", "Рабочий стол"}) {
            Path p = home.resolve(s);
            if (Files.isDirectory(p)) return p;
        }
        return FabricLoader.getInstance().getGameDir().resolve("hollowbeta_desktop");
    }

    private static Path baseDir() throws IOException {
        Path b = desktop().resolve(FOLDER);
        if (!Files.exists(b)) {
            Files.createDirectories(b);
            record(b);
        }
        return b;
    }

    private static Path manifest() throws IOException {
        return dataDir().resolve("pc_manifest.txt");
    }

    private static synchronized void record(Path p) throws IOException {
        Files.writeString(manifest(), p.toAbsolutePath() + System.lineSeparator(), StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
    }

    private static synchronized List<Path> manifestEntries() {
        List<Path> out = new ArrayList<>();
        try {
            if (Files.exists(manifest())) {
                for (String l : Files.readAllLines(manifest(), StandardCharsets.UTF_8)) {
                    if (!l.isBlank()) out.add(Path.of(l.trim()));
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static int fileCount() {
        int n = 0;
        for (Path p : manifestEntries()) if (!Files.isDirectory(p) && p.toString().endsWith(".txt")) n++;
        return n;
    }

    // ------------------------------------------------------------------ файлы и папки

    private static Path writeNote(Path dir, String name, String text) throws IOException {
        if (fileCount() >= HollowConfig.get().pcMaxFiles) return null;
        String base = name.endsWith(".txt") ? name.substring(0, name.length() - 4) : name;
        Path f = dir.resolve(base + ".txt");
        for (int i = 2; Files.exists(f) && i < 50; i++) f = dir.resolve(base + "_" + i + ".txt");
        if (Files.exists(f)) return null;                       // никогда не перезаписываем
        Files.writeString(f, "\uFEFF" + text, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE_NEW);
        record(f);
        return f;
    }

    private static String fill(String t) {
        String user = System.getProperty("user.name", "тестировщик");
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        return t.replace("{USER}", user).replace("{TIME}", time);
    }

    private static void dropNote() {
        try {
            int idx = fileCount() % Lore.PC_NOTES.length;
            String[] n = Lore.PC_NOTES[idx];
            writeNote(baseDir(), n[0], fill(n[1]));
        } catch (Exception ignored) {
        }
    }

    private static void makeFolders(boolean first) {
        try {
            Path base = baseDir();
            if (first) {
                writeNote(base, Lore.PC_NOTES[0][0], fill(Lore.PC_NOTES[0][1]));
                return;
            }
            Random r = new Random();
            int made = 0;
            for (int tries = 0; tries < 12 && made < 3; tries++) {
                Path d = base.resolve(Lore.PC_FOLDERS[r.nextInt(Lore.PC_FOLDERS.length)]);
                if (!Files.exists(d)) {
                    Files.createDirectories(d);
                    record(d);
                    made++;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void openLatestNote() {
        try {
            List<Path> all = manifestEntries();
            for (int i = all.size() - 1; i >= 0; i--) {
                Path p = all.get(i);
                if (Files.isRegularFile(p) && p.toString().endsWith(".txt")) {
                    if (Desktop.isDesktopSupported() && !GraphicsEnvironment.isHeadless() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                        Desktop.getDesktop().open(p.toFile());
                    }
                    return;
                }
            }
        } catch (Exception ignored) {
        }
    }

    /** Удаляет ТОЛЬКО то, что создал мод (по манифесту), и возвращает обои. Возвращает число удалённых объектов. */
    public static int cleanup() {
        int removed = 0;
        try {
            List<Path> all = manifestEntries();
            for (Path p : all) {
                if (Files.isRegularFile(p) && p.getFileName().toString().endsWith(".txt")) {
                    Files.deleteIfExists(p);
                    removed++;
                }
            }
            for (int i = all.size() - 1; i >= 0; i--) {
                Path p = all.get(i);
                if (Files.isDirectory(p)) {
                    try (var s = Files.list(p)) {
                        if (s.findAny().isEmpty()) {
                            Files.delete(p);
                            removed++;
                        }
                    }
                }
            }
            Files.deleteIfExists(manifest());
        } catch (Exception ignored) {
        }
        restoreWallpaper();
        return removed;
    }

    // ------------------------------------------------------------------ обои (Windows)

    private static String ps(String script) throws Exception {
        Process pr = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", script)
                .redirectErrorStream(true).start();
        byte[] out = pr.getInputStream().readAllBytes();
        pr.waitFor(20, TimeUnit.SECONDS);
        return new String(out, StandardCharsets.UTF_8).trim();
    }

    private static String q(String s) {
        return s.replace("'", "''");
    }

    private static String setScript(String path) {
        return "Add-Type -TypeDefinition 'using System.Runtime.InteropServices; public class HbW { [DllImport(\"user32.dll\", CharSet=CharSet.Unicode)] public static extern int SystemParametersInfo(int a, int b, string c, int d); }'; "
                + "[HbW]::SystemParametersInfo(20, 0, '" + q(path) + "', 3) | Out-Null";
    }

    private static int parseVariant(String a) {
        try {
            return Integer.parseInt(a.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static void setWallpaper() {
        setWallpaper(0);
    }

    private static void setWallpaper(int variant) {
        if (!isWindows()) return;
        try {
            Path backup = dataDir().resolve("wallpaper_backup.txt");
            if (!Files.exists(backup)) {
                String cur = ps("(Get-ItemProperty 'HKCU:\\Control Panel\\Desktop').WallPaper");
                Files.writeString(backup, cur, StandardCharsets.UTF_8);
            }
            Path img = dataDir().resolve("hollowbeta_wallpaper.bmp");
            ImageIO.write(makeWallpaper(variant), "bmp", img.toFile());
            ps(setScript(img.toAbsolutePath().toString()));
        } catch (Throwable ignored) {
        }
    }

    public static void restoreWallpaper() {
        if (!isWindows()) return;
        try {
            Path backup = dataDir().resolve("wallpaper_backup.txt");
            if (!Files.exists(backup)) return;
            String orig = Files.readString(backup, StandardCharsets.UTF_8).trim();
            ps(setScript(orig));
            Files.deleteIfExists(backup);
            Files.deleteIfExists(dataDir().resolve("hollowbeta_wallpaper.bmp"));
        } catch (Throwable ignored) {
        }
    }

    /** При выходе из игры и при старте (на случай вылета) возвращает обои. */
    public static void restoreOnExitIfNeeded() {
        if (HollowConfig.get().restoreWallpaperOnExit) restoreWallpaper();
    }

    private static BufferedImage makeWallpaper(int variant) {
        if (variant == 1 || variant == 2) return makeWallpaperAlt(variant);
        int w = 1920, h = 1080;
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(6, 6, 9), 0, h, new Color(26, 24, 30)));
        g.fillRect(0, 0, w, h);
        Random r = new Random(7);
        for (int i = 0; i < 9000; i++) {                          // шум
            int v = r.nextInt(40);
            g.setColor(new Color(v, v, v + 2));
            g.fillRect(r.nextInt(w), r.nextInt(h), 2, 2);
        }
        int s = 40;                                                // «лицо-пропуск» из шахматки в центре
        int cx = w / 2 - 4 * s, cy = h / 2 - 5 * s;
        for (int i = 0; i < 8; i++)
            for (int j = 0; j < 8; j++) {
                g.setColor(((i + j) & 1) == 0 ? new Color(200, 0, 200) : Color.BLACK);
                g.fillRect(cx + i * s, cy + j * s, s, s);
            }
        g.setColor(new Color(150, 20, 20));
        g.setFont(new Font("SansSerif", Font.BOLD, 110));
        String t = "ТЫ БЫЛ ЗДЕСЬ";
        g.drawString(t, (w - g.getFontMetrics().stringWidth(t)) / 2, h - 230);
        g.setColor(new Color(110, 110, 116));
        g.setFont(new Font("Monospaced", Font.PLAIN, 28));
        String u = "hollowbeta.exe — не отводи глаз";
        g.drawString(u, (w - g.getFontMetrics().stringWidth(u)) / 2, h - 170);
        g.setColor(new Color(0, 0, 0, 60));
        for (int y = 0; y < h; y += 4) g.fillRect(0, y, w, 1);
        g.dispose();
        return im;
    }

    private static BufferedImage makeWallpaperAlt(int variant) {
        int w = 1920, h = 1080;
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Random r = new Random(variant * 31L);
        if (variant == 1) {
            g.setColor(new Color(4, 4, 6));
            g.fillRect(0, 0, w, h);
            for (int i = 0; i < 12000; i++) {
                int v = r.nextInt(55);
                g.setColor(new Color(v, v, v));
                g.fillRect(r.nextInt(w), r.nextInt(h), 3, 2);
            }
            g.setColor(new Color(160, 14, 14));
            g.setFont(new Font("SansSerif", Font.BOLD, 220));
            String t = "ОБЕРНИСЬ";
            g.drawString(t, (w - g.getFontMetrics().stringWidth(t)) / 2, h / 2 + 70);
        } else {
            int s = 120;
            for (int i = 0; i * s < w; i++)
                for (int j = 0; j * s < h; j++) {
                    g.setColor(((i + j) & 1) == 0 ? new Color(200, 0, 200) : Color.BLACK);
                    g.fillRect(i * s, j * s, s, s);
                }
            g.setColor(new Color(0, 0, 0, 170));
            g.fillRect(0, h / 2 - 90, w, 180);
            g.setColor(new Color(235, 235, 235));
            g.setFont(new Font("Monospaced", Font.BOLD, 70));
            String t = "ТЕКСТУРА НЕ НАЙДЕНА: ТЫ";
            g.drawString(t, (w - g.getFontMetrics().stringWidth(t)) / 2, h / 2 + 24);
        }
        g.dispose();
        return im;
    }

    // ------------------------------------------------------------------ окна

    private static int shakeTicks = 0;
    private static int[] shakeOrig = null;

    private static void startShake() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getWindow() == null || mc.getWindow().isFullscreen() || shakeTicks > 0) return;
        int[] x = new int[1], y = new int[1];
        GLFW.glfwGetWindowPos(mc.getWindow().getHandle(), x, y);
        shakeOrig = new int[]{x[0], y[0]};
        shakeTicks = 36;
    }

    private static void shakeTick() {
        if (shakeTicks <= 0 || shakeOrig == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        shakeTicks--;
        Random r = new Random();
        int dx = shakeTicks == 0 ? 0 : r.nextInt(25) - 12, dy = shakeTicks == 0 ? 0 : r.nextInt(25) - 12;
        GLFW.glfwSetWindowPos(mc.getWindow().getHandle(), shakeOrig[0] + dx, shakeOrig[1] + dy);
    }

    private static void cascade() {
        String[] msgs = {Lore.PC_DIALOGS[1], Lore.PC_DIALOGS[3], Lore.PC_DIALOGS[7]};
        if (!isWindows() || GraphicsEnvironment.isHeadless()) return;
        for (int i = 0; i < msgs.length; i++) {
            final String m = msgs[i];
            final int delay = i * 700;
            Thread t = new Thread(() -> {
                try {
                    Thread.sleep(delay);
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                    JOptionPane.showMessageDialog(null, m, "hollowbeta.exe", JOptionPane.ERROR_MESSAGE);
                } catch (Throwable ignored) {
                }
            }, "hb-cascade-" + i);
            t.setDaemon(true);
            t.start();
        }
    }

    private static void glitchTitle(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getWindow() == null) return;
        mc.getWindow().setTitle((text == null || text.isBlank() ? "ТЫ БЫЛ ЗДЕСЬ" : text) + " — hollowbeta.exe не отвечает");
        titleResetAt = System.currentTimeMillis() + 6000;
    }

    /** Вызывается каждый клиентский тик: возвращает нормальный заголовок окна. */
    public static void tick() {
        shakeTick();
        if (titleResetAt != 0 && System.currentTimeMillis() > titleResetAt) {
            titleResetAt = 0;
            try {
                MinecraftClient.getInstance().getWindow().setTitle("Minecraft* " + SharedConstants.getGameVersion().getName());
            } catch (Throwable ignored) {
            }
        }
    }

    private static volatile boolean dialogShowing = false;

    public static void fakeDialog(String msg) {
        if (!isWindows() || GraphicsEnvironment.isHeadless() || dialogShowing) return;
        dialogShowing = true;
        Thread t = new Thread(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                JOptionPane.showMessageDialog(null,
                        (msg == null || msg.isBlank())
                                ? "ТЫ БЫЛ ЗДЕСЬ.\n\nПрограмма hollowbeta.exe перестала отвечать.\nЭто всё твоя вина."
                                : msg,
                        "hollowbeta.exe", JOptionPane.ERROR_MESSAGE);
            } catch (Throwable ignored) {
            } finally {
                dialogShowing = false;
            }
        }, "hb-fake-dialog");
        t.setDaemon(true);
        t.start();
    }

    /** Для команды /hbpc test <что>. */
    public static void test(String what) {
        switch (what) {
            case "note" -> async(() -> dropNote());
            case "folders" -> async(() -> makeFolders(false));
            case "wallpaper" -> async(() -> setWallpaper());
            case "notepad" -> async(() -> openLatestNote());
            case "title" -> glitchTitle("ТЫ БЫЛ ЗДЕСЬ");
            case "dialog" -> fakeDialog(null);
            default -> {}
        }
    }
}
