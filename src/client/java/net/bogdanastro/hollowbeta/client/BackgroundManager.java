package net.bogdanastro.hollowbeta.client;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import net.bogdanastro.hollowbeta.HollowBeta;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/** Фоны меню: встроенные иллюстрации или твои PNG-скриншоты из config/hollowbeta/backgrounds/. */
public final class BackgroundManager {
    public record Bg(Identifier id, int w, int h) {}

    private static final List<Bg> LIST = new ArrayList<>();
    private static boolean loaded = false;

    private BackgroundManager() {}

    public static synchronized List<Bg> get() {
        if (!loaded) {
            loaded = true;
            load();
        }
        return LIST;
    }

    private static void load() {
        MinecraftClient mc = MinecraftClient.getInstance();
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("hollowbeta").resolve("backgrounds");
            Files.createDirectories(dir);
            List<Path> files = new ArrayList<>();
            try (Stream<Path> s = Files.list(dir)) {
                s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png")).sorted().forEach(files::add);
            }
            int n = 0;
            for (Path f : files) {
                try (InputStream in = Files.newInputStream(f)) {
                    NativeImage img = NativeImage.read(in);
                    Identifier id = HollowBeta.id("dyn/bg_" + (n++));
                    mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
                    LIST.add(new Bg(id, img.getWidth(), img.getHeight()));
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        if (LIST.isEmpty()) {
            for (int i = 1; i <= 6; i++) LIST.add(new Bg(HollowBeta.id("textures/gui/menu/bg_" + i + ".png"), 480, 270));
        }
    }
}
