package net.bogdanastro.hollowbeta;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
    public static final SoundEvent WHISPER     = reg("whisper");
    public static final SoundEvent KNOCK       = reg("knock");
    public static final SoundEvent BELL        = reg("bell");
    public static final SoundEvent HEARTBEAT   = reg("heartbeat");
    public static final SoundEvent SCREAM      = reg("scream");
    public static final SoundEvent STATIC      = reg("static");
    public static final SoundEvent DRONE       = reg("drone");
    public static final SoundEvent BREATH      = reg("breath");
    public static final SoundEvent STINGER     = reg("stinger");
    public static final SoundEvent MENU_SELECT = reg("menu_select");
    public static final SoundEvent MENU_CLICK  = reg("menu_click");
    public static final SoundEvent MUSICBOX    = reg("musicbox");
    public static final SoundEvent PIANO       = reg("piano");
    public static final SoundEvent RADIO       = reg("radio");
    public static final SoundEvent CREAK       = reg("creak");
    public static final SoundEvent GLITCH      = reg("glitch");
    public static final SoundEvent TINNITUS    = reg("tinnitus");
    public static final SoundEvent WIND        = reg("wind");
    public static final SoundEvent STEP_A      = reg("step_a");
    public static final SoundEvent STEP_B      = reg("step_b");
    public static final SoundEvent STEP_C      = reg("step_c");
    public static final SoundEvent SHELF       = reg("shelf");
    public static final SoundEvent LAUGH       = reg("laugh");
    public static final SoundEvent DOOR_SLAM   = reg("door_slam");
    public static final SoundEvent IMPACT      = reg("impact");
    public static final SoundEvent SCREECH     = reg("screech");
    public static final SoundEvent RUMBLE      = reg("rumble");
    public static final SoundEvent BUZZ        = reg("buzz");
    public static final SoundEvent DRIP        = reg("drip");
    public static final SoundEvent SCREAM2     = reg("scream2");
    public static final SoundEvent SCREAM3     = reg("scream3");
    public static final SoundEvent MEGA_MUSIC  = reg("mega_music");

    private static SoundEvent reg(String name) {
        Identifier id = HollowBeta.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void register() {}

    private ModSounds() {}
}
