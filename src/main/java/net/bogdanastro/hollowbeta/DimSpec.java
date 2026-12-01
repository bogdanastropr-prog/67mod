package net.bogdanastro.hollowbeta;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Описание одного измерения Hollow Beta (таблица генерируется tools/gen_dims.py). */
public final class DimSpec {
    public enum Pattern { ROOMS, MAZE, PILLARS, POOL, FLOOD, FIELD, CITY, STAIRS, PLAIN, CAVE }
    public enum Style { DOOR, HOLE, MIRROR, WELL, STAIRS, TV, TREE, FALL }
    public enum Amb { LIBRARY, BUZZ, DRIP, HUM, RADIO, BELLS, WIND, TINNITUS, ECHO, WHISPERS, HEART, MUZAK, CREAK, MUSICBOX, KNOCKS, BREATHING, GLITCH, RUMBLE, DRONE }

    public final String id, name;
    public final Pattern pattern;
    public final int floorY, h;
    public final Style style;
    public final Amb amb;
    public final boolean indoor;
    private final String wallId, floorId, ceilId, accId;
    private BlockState wall, floor, ceil, acc;

    public DimSpec(String id, String name, Pattern pattern, int floorY, int h, String wall, String floor, String ceil, String acc, Style style, Amb amb, boolean indoor) {
        this.id = id;
        this.name = name;
        this.pattern = pattern;
        this.floorY = floorY;
        this.h = h;
        this.wallId = wall;
        this.floorId = floor;
        this.ceilId = ceil;
        this.accId = acc;
        this.style = style;
        this.amb = amb;
        this.indoor = indoor;
    }

    private static BlockState state(String id) {
        BlockState s = Registries.BLOCK.get(new Identifier(id)).getDefaultState();
        return s == null ? Blocks.STONE.getDefaultState() : s;
    }

    public synchronized BlockState wall() { if (wall == null) wall = state(wallId); return wall; }
    public synchronized BlockState floor() { if (floor == null) floor = state(floorId); return floor; }
    public synchronized BlockState ceil() { if (ceil == null) ceil = state(ceilId); return ceil; }
    public synchronized BlockState acc() { if (acc == null) acc = state(accId); return acc; }

    public boolean isLibrary() { return id.equals("library"); }
    public boolean isUnder() { return id.startsWith("under_"); }

    /** Чанк, в котором стоит выход из измерения (детерминированно). */
    public int[] exitChunk() {
        int idx = DimSpecs.indexOf(id);
        if (isLibrary()) return new int[]{12, -9};
        return new int[]{3 + (idx * 7) % 5, -2 - (idx * 3) % 4};
    }
}
