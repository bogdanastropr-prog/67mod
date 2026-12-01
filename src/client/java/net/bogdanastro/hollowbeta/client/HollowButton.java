package net.bogdanastro.hollowbeta.client;

import net.bogdanastro.hollowbeta.HollowConfig;
import net.bogdanastro.hollowbeta.ModSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.text.Text;

/** Прозрачная кнопка меню: текст слева, при наведении — звук выбора, красная черта и сдвиг. */
public class HollowButton extends ButtonWidget {
    private boolean wasHovered = false;

    public HollowButton(int x, int y, int w, int h, Text message, PressAction onPress) {
        super(x, y, w, h, message, onPress, DEFAULT_NARRATION_SUPPLIER);
    }

    @Override
    public void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean hov = this.isHovered() && this.active;
        if (hov && !wasHovered && HollowConfig.get().menuHoverSound) {
            mc.getSoundManager().play(PositionedSoundInstance.master(ModSounds.MENU_SELECT, 1.0f, 0.8f));
        }
        wasHovered = hov;
        int color = !this.active ? 0x60808080 : (hov ? 0xFFFFFFFF : 0xC0C0C0C0);
        int off = hov ? 7 : 0;
        if (hov) ctx.fill(getX() - 5, getY() + 2, getX() - 3, getY() + getHeight() - 2, 0xFFCC1A1A);
        String label = (hov ? "> " : "") + getMessage().getString();
        ctx.drawTextWithShadow(mc.textRenderer, label, getX() + off, getY() + (getHeight() - 8) / 2, color);
    }

    @Override
    public void playDownSound(SoundManager soundManager) {
        soundManager.play(PositionedSoundInstance.master(ModSounds.MENU_CLICK, 1.0f, 0.9f));
    }
}
