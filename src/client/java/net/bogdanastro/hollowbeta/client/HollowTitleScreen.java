package net.bogdanastro.hollowbeta.client;

import java.util.List;
import java.util.Random;

import net.bogdanastro.hollowbeta.HollowConfig;
import net.bogdanastro.hollowbeta.ModSounds;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.Text;

/** Главное меню Hollow Beta: кнопки слева, прозрачные, атмосферный фон со сменой кадров и помехами. */
public class HollowTitleScreen extends Screen {
    private static final Random RND = new Random();
    private int age = 0;
    private int bg = 0;
    private int prevBg = -1;
    private int fade = 0;
    private String subtitle;
    private static final String[] SPLASH = {
        "не отводи глаз", "билд 1.7.3_hb", "наблюдатель не найден", "ты не помнишь этого",
        "он стоит за твоей спиной", "сохранение... ошибка", "тут всегда было так тихо?"
    };

    public HollowTitleScreen() {
        super(Text.literal("Hollow Beta"));
        this.subtitle = SPLASH[RND.nextInt(SPLASH.length)];
    }

    @Override
    protected void init() {
        List<BackgroundManager.Bg> list = BackgroundManager.get();
        if (!list.isEmpty()) bg = RND.nextInt(list.size());
        int x = 36;
        int y = this.height / 2 - 34;
        int w = 190, h = 20, gap = 24;
        addDrawableChild(new HollowButton(x, y, w, h, Text.literal("Одиночная игра"), b -> client.setScreen(new SelectWorldScreen(this))));
        addDrawableChild(new HollowButton(x, y + gap, w, h, Text.literal("Сетевая игра"), b -> client.setScreen(new MultiplayerScreen(this))));
        addDrawableChild(new HollowButton(x, y + gap * 2, w, h, Text.literal("Настройки игры"), b -> client.setScreen(new OptionsScreen(this, client.options))));
        addDrawableChild(new HollowButton(x, y + gap * 3, w, h, Text.literal("Настройки Hollow Beta"), b -> client.setScreen(new HollowConfigScreen(this))));
        addDrawableChild(new HollowButton(x, y + gap * 4, w, h, Text.literal("Выход"), b -> client.scheduleStop()));
        if (client != null && age == 0) {
            client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.WIND, 1.0f, 0.6f));
        }
    }

    @Override
    public void tick() {
        age++;
        int period = Math.max(120, HollowConfig.get().menuBgSeconds * 20);
        if (fade > 0) fade--;
        if (age % period == 0) {
            List<BackgroundManager.Bg> list = BackgroundManager.get();
            if (list.size() > 1) {
                prevBg = bg;
                bg = (bg + 1 + RND.nextInt(list.size() - 1)) % list.size();
                fade = 30;
            }
        }
        if (age % 400 == 0 && RND.nextInt(3) == 0 && client != null) {
            client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.TINNITUS, 1.0f, 0.3f));
        }
        if (age % 500 == 0) subtitle = SPLASH[RND.nextInt(SPLASH.length)];
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private void drawBg(DrawContext ctx, int index, float alpha) {
        List<BackgroundManager.Bg> list = BackgroundManager.get();
        if (list.isEmpty() || index < 0 || index >= list.size()) return;
        BackgroundManager.Bg b = list.get(index);
        float t = age / 20.0f;
        float scale = Math.max(width / (float) b.w(), height / (float) b.h()) * (1.08f + 0.03f * (float) Math.sin(t / 7.0));
        int dw = (int) (b.w() * scale), dh = (int) (b.h() * scale);
        int x = (width - dw) / 2 + (int) (Math.sin(t / 5.0) * 8);
        int y = (height - dh) / 2 + (int) (Math.cos(t / 6.0) * 5);
        ctx.setShaderColor(1f, 1f, 1f, alpha);
        ctx.drawTexture(b.id(), x, y, dw, dh, 0f, 0f, b.w(), b.h(), b.w(), b.h());
        ctx.setShaderColor(1f, 1f, 1f, 1f);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xFF000000);
        if (fade > 0 && prevBg >= 0) {
            drawBg(ctx, prevBg, 1f);
            drawBg(ctx, bg, 1f - fade / 30f);
        } else {
            drawBg(ctx, bg, 1f);
        }
        // затемнение слева под кнопки и виньетка
        for (int i = 0; i < 28; i++) {
            int a = (int) (200 * (1f - i / 28f));
            ctx.fill(i * 12, 0, (i + 1) * 12, height, a << 24);
        }
        ctx.fillGradient(0, 0, width, height / 6, 0xA0000000, 0);
        ctx.fillGradient(0, height - height / 5, width, height, 0, 0xB0000000);
        for (int y = 0; y < height; y += 3) ctx.fill(0, y, width, y + 1, 0x28000000);
        if (RND.nextInt(90) == 0) ctx.fill(0, RND.nextInt(height), width, RND.nextInt(height) + 2, 0x30FFFFFF);

        // заголовок с лёгким дрожанием
        ctx.getMatrices().push();
        int jit = RND.nextInt(40) == 0 ? RND.nextInt(5) - 2 : 0;
        ctx.getMatrices().translate(36 + jit, height / 2 - 92, 0);
        ctx.getMatrices().scale(3.0f, 3.0f, 1.0f);
        ctx.drawTextWithShadow(textRenderer, "HOLLOW BETA", 0, 0, 0xFFE8E8E8);
        ctx.getMatrices().pop();
        ctx.drawTextWithShadow(textRenderer, subtitle, 38, height / 2 - 62, 0xFF9A2A2A);

        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawTextWithShadow(textRenderer, "Minecraft 1.20.1  ·  Hollow Beta 2.0.0", 8, height - 22, 0x90C0C0C0);
        ctx.drawTextWithShadow(textRenderer, "By BogdanAstro", 8, height - 11, 0x90C0C0C0);
    }
}
