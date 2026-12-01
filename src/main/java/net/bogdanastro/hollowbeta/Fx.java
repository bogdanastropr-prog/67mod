package net.bogdanastro.hollowbeta;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Отправка эффектов экрана, действий на ПК и титров клиенту. */
public final class Fx {
    private Fx() {}

    // типы экранных эффектов
    public static final int JUMPSCARE = 0, GLITCH = 1, BLACKOUT = 2, STATIC = 3, REDFLASH = 4, PULSE = 5, TINT = 6, TEXT = 7;
    // типы действий на ПК
    public static final int PC_DIALOG = 0, PC_NOTE = 1, PC_FOLDERS = 2, PC_WALLPAPER = 3, PC_NOTEPAD = 4, PC_TITLE = 5, PC_RESTORE = 6, PC_SHAKE = 7, PC_BEEP = 8, PC_CASCADE = 9;

    public static void fx(ServerPlayerEntity p, int type, int ticks) {
        fx(p, type, ticks, -1);
    }

    /** arg: JUMPSCARE — номер картинки (-1 случайная); TINT — цвет RGB; TEXT — номер надписи. */
    public static void fx(ServerPlayerEntity p, int type, int ticks, int arg) {
        PacketByteBuf b = PacketByteBufs.create();
        b.writeVarInt(type);
        b.writeVarInt(ticks);
        b.writeInt(arg);
        ServerPlayNetworking.send(p, HollowBeta.FX_PACKET, b);
    }

    public static void pc(ServerPlayerEntity p, int type, String arg) {
        PacketByteBuf b = PacketByteBufs.create();
        b.writeVarInt(type);
        b.writeString(arg == null ? "" : arg);
        ServerPlayNetworking.send(p, HollowBeta.PC_PACKET, b);
    }

    public static void title(ServerPlayerEntity p, String title, String sub, int in, int stay, int out) {
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(in, stay, out));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(sub).formatted(Formatting.GRAY)));
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal(title).formatted(Formatting.DARK_RED)));
    }
}
