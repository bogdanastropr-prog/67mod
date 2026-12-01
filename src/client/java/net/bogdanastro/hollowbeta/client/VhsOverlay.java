package net.bogdanastro.hollowbeta.client;

import java.util.Random;

import net.bogdanastro.hollowbeta.HollowBeta;
import net.bogdanastro.hollowbeta.HollowConfig;
import net.bogdanastro.hollowbeta.Fx;
import net.bogdanastro.hollowbeta.MissingEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** VHS-помехи при близости сущности и экранные эффекты событий (скример, глюк, чёрный экран, статика). */
public final class VhsOverlay {
    private static final Identifier[] SCARES = {
        HollowBeta.id("textures/gui/scare_1.png"), HollowBeta.id("textures/gui/scare_2.png"), HollowBeta.id("textures/gui/scare_3.png"),
        HollowBeta.id("textures/gui/scare_4.png"), HollowBeta.id("textures/gui/scare_5.png"), HollowBeta.id("textures/gui/scare_6.png")
    };
    private static final Random RND = new Random();

    private static int jumpscareTicks, jumpscareLen = 36, scareIdx;
    private static int glitchTicks, blackoutTicks, blackoutLen = 60, staticTicks, redTicks, pulseTicks;
    private static float intensity = 0.0f;
    private static int tintTicks, tintTotal = 1, tintColor, textTicks, textIdx;

    private VhsOverlay() {}

    public static void fx(int type, int ticks, int arg) {
        switch (type) {
            case Fx.JUMPSCARE -> { jumpscareTicks = jumpscareLen = Math.max(10, ticks); scareIdx = (arg >= 0 && arg < SCARES.length) ? arg : RND.nextInt(SCARES.length); }
            case Fx.TINT -> { tintTicks = tintTotal = Math.max(20, ticks); tintColor = arg & 0xFFFFFF; }
            case Fx.TEXT -> { textTicks = Math.max(10, ticks); textIdx = Math.max(0, arg); }
            case Fx.GLITCH -> glitchTicks = ticks;
            case Fx.BLACKOUT -> blackoutTicks = blackoutLen = Math.max(10, ticks);
            case Fx.STATIC -> staticTicks = ticks;
            case Fx.REDFLASH -> redTicks = ticks;
            case Fx.PULSE -> pulseTicks = ticks;
            default -> {}
        }
    }

    public static void tick() {
        if (jumpscareTicks > 0) jumpscareTicks--;
        if (glitchTicks > 0) glitchTicks--;
        if (blackoutTicks > 0) blackoutTicks--;
        if (staticTicks > 0) staticTicks--;
        if (redTicks > 0) redTicks--;
        if (pulseTicks > 0) pulseTicks--;
        if (tintTicks > 0) tintTicks--;
        if (textTicks > 0) textTicks--;
        MinecraftClient mc = MinecraftClient.getInstance();
        float target = 0.0f;
        if (mc.world != null && mc.player != null) {
            double best = Double.MAX_VALUE;
            for (MissingEntity e : mc.world.getEntitiesByClass(MissingEntity.class, mc.player.getBoundingBox().expand(48.0), x -> true)) {
                best = Math.min(best, mc.player.squaredDistanceTo(e));
            }
            if (best < 48.0 * 48.0) target = (float) (1.0 - Math.sqrt(best) / 48.0);
        }
        intensity += (target - intensity) * 0.1f;
    }

    public static void render(DrawContext ctx, float tickDelta) {
        try {
            draw(ctx);
        } catch (Throwable ignored) {
            // оверлей — украшение: любая ошибка не должна ломать игру
        }
    }

    private static void draw(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        HollowConfig cfg = HollowConfig.get();
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();

        if (cfg.versionLabel && jumpscareTicks <= 0 && blackoutTicks <= 0) {
            ctx.drawTextWithShadow(mc.textRenderer, "Minecraft Beta 1.7.3", 2, 2, 0xFFFFFFFF);
        }
        if (blackoutTicks > 0) {
            float t = blackoutTicks / (float) blackoutLen;
            float a = t > 0.85f ? (1f - t) / 0.15f : (t < 0.2f ? t / 0.2f : 1f);
            ctx.fill(0, 0, w, h, ((int) (255 * Math.min(1f, Math.max(0f, a)))) << 24);
            return;
        }
        if (jumpscareTicks > 0) {
            drawJumpscare(ctx, w, h, cfg);
            return;
        }
        if (cfg.vhsOverlay && intensity > 0.02f) drawVhs(ctx, mc, w, h, Math.min(1f, intensity * 1.3f));
        if (tintTicks > 0) {
            float t = tintTicks / (float) tintTotal;
            float f = Math.min(1f, Math.min(t * 6f, (1f - t) * 6f + 0.15f));
            ctx.fill(0, 0, w, h, (((int) (95 * Math.max(0f, f))) << 24) | tintColor);
        }
        if (textTicks > 0) {
            String[] T = net.bogdanastro.hollowbeta.Lore.TEXT_FLASH;
            String msg = T[Math.floorMod(textIdx, T.length)];
            ctx.getMatrices().push();
            float sc = 4.0f;
            int jx = cfg.reduceFlashes ? 0 : RND.nextInt(5) - 2;
            ctx.getMatrices().translate(w / 2f - mc.textRenderer.getWidth(msg) * sc / 2f + jx, h / 2f - 16, 0);
            ctx.getMatrices().scale(sc, sc, 1f);
            ctx.drawTextWithShadow(mc.textRenderer, msg, 0, 0, 0xFFCC1111);
            ctx.getMatrices().pop();
        }
        if (pulseTicks > 0) {
            int a = (int) (70 * (pulseTicks / 20f));
            ctx.fillGradient(0, 0, w, h, (a << 24) | 0x600000, (a << 24) | 0x200000);
        }
        if (redTicks > 0 && !cfg.reduceFlashes) ctx.fill(0, 0, w, h, ((int) (110 * redTicks / 20f) << 24) | 0xAA0000);
        if (staticTicks > 0) drawStatic(ctx, w, h, cfg.reduceFlashes ? 0.4f : 1f);
        if (glitchTicks > 0) drawGlitch(ctx, w, h, cfg.reduceFlashes ? 0.4f : 1f);
    }

    private static void drawVhs(DrawContext ctx, MinecraftClient mc, int w, int h, float a) {
        int scan = ((int) (45 * a)) << 24;
        for (int y = 0; y < h; y += 3) ctx.fill(0, y, w, y + 1, scan);
        int step = Math.max(2, w / 40);
        for (int i = 0; i < 10; i++) {
            int col = ((int) (130 * a * (1.0f - i / 10.0f))) << 24;
            ctx.fill(i * step, 0, (i + 1) * step, h, col);
            ctx.fill(w - (i + 1) * step, 0, w - i * step, h, col);
        }
        ctx.fillGradient(0, 0, w, h / 5, ((int) (150 * a)) << 24, 0);
        ctx.fillGradient(0, h - h / 5, w, h, 0, ((int) (150 * a)) << 24);
        if (RND.nextFloat() < 0.18f * a) {
            int y = RND.nextInt(Math.max(1, h));
            ctx.fill(0, y, w, y + 2 + RND.nextInt(8), (((int) (70 * a)) << 24) | 0xFFFFFF);
        }
        long t = mc.world != null ? mc.world.getTime() : 0;
        if ((t / 10) % 2 == 0) ctx.fill(10, 11, 16, 17, 0xFFCC0000);
        ctx.drawTextWithShadow(mc.textRenderer, "REC", 20, 10, 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, "PLAY >", 10, 24, 0xFFDDDDDD);
        long sec = t / 20;
        String stamp = String.format("14.09.2011 %02d:%02d:%02d", 3 + (sec / 3600) % 3, (sec / 60) % 60, sec % 60);
        ctx.drawTextWithShadow(mc.textRenderer, stamp, w - mc.textRenderer.getWidth(stamp) - 10, h - 18, 0xFFDDDDDD);
    }

    private static void drawStatic(DrawContext ctx, int w, int h, float k) {
        int n = (int) (160 * k);
        for (int i = 0; i < n; i++) {
            int x = RND.nextInt(w), y = RND.nextInt(h), s = 2 + RND.nextInt(10);
            int g = 100 + RND.nextInt(155);
            ctx.fill(x, y, x + s * 3, y + s, ((60 + RND.nextInt(60)) << 24) | (g << 16) | (g << 8) | g);
        }
    }

    private static void drawGlitch(DrawContext ctx, int w, int h, float k) {
        int n = (int) (8 * k) + 1;
        for (int i = 0; i < n; i++) {
            int y = RND.nextInt(h), bh = 2 + RND.nextInt(Math.max(3, h / 14)), x = RND.nextInt(Math.max(1, w / 3));
            int col = RND.nextBoolean() ? 0x00FFFF : 0xFF00FF;
            ctx.fill(x, y, x + w / 2 + RND.nextInt(w / 2), y + bh, (70 << 24) | col);
        }
    }

    private static void drawJumpscare(DrawContext ctx, int w, int h, HollowConfig cfg) {
        int phase = jumpscareTicks;
        ctx.fill(0, 0, w, h, 0xFF000000);
        if (phase > 6) {
            int size = h;
            int x = (w - size) / 2 + (cfg.reduceFlashes ? 0 : RND.nextInt(17) - 8);
            int y = cfg.reduceFlashes ? 0 : RND.nextInt(13) - 6;
            ctx.drawTexture(SCARES[scareIdx], x, y, size, size, 0.0f, 0.0f, 256, 256, 256, 256);
        }
        if (!cfg.reduceFlashes && phase % 6 < 2) ctx.fill(0, 0, w, h, 0x66FFFFFF);
        for (int y = 0; y < h; y += 3) ctx.fill(0, y, w, y + 1, 0x50000000);
        if (phase <= 8) ctx.fill(0, 0, w, h, ((int) (255.0f * (1.0f - phase / 8.0f))) << 24);
    }
}
