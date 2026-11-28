package com.thaumicoptics.client.vision;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

/**
 * How a mirror sees. A channel picture is composed on the CPU from the world around the camera: a
 * silver-fogged perspective for mirror eyes, a colder wide panorama for spider eyes, and a plain
 * bird's-eye projection for the farseer table. This is deliberately a bounded, cheap sampler (the
 * frame budget in the design document is a gameplay rule, not an excuse), and it is the one place to
 * replace with an off-screen GPU capture later.
 */
public final class AuraSight {
    private static final Vec3 WORLD_UP = new Vec3(0.0D, 1.0D, 0.0D);

    /** Renders a perspective view from {@code eye} into an ARGB buffer (row 0 is the top row). */
    public static void camera(ClientLevel level, Vec3 eye, Vec3 forward, float fovDegrees, int range,
                              boolean spider, int light, int[] out, int size) {
        Vec3 f = forward.normalize();
        Vec3 right = f.cross(WORLD_UP);
        if (right.lengthSqr() < 1.0E-6D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        }
        right = right.normalize();
        Vec3 up = right.cross(f).normalize();
        double tan = Math.tan(Math.toRadians(fovDegrees) * 0.5D);
        int fog = spider ? 0xFF0B0E14 : 0xFF20232B;
        int sky = spider ? 0xFF2A2440 : 0xFF7C8AA5;
        boolean dazzled = spider && light > 12;

        for (int py = 0; py < size; py++) {
            double v = 1.0D - (py + 0.5D) / size * 2.0D;
            for (int px = 0; px < size; px++) {
                double u = (px + 0.5D) / size * 2.0D - 1.0D;
                Vec3 dir = f.add(right.scale(u * tan)).add(up.scale(v * tan)).normalize();
                int color = trace(level, eye, dir, range, spider ? 0.85D : 1.0D);
                if (color == 0) {
                    double h = Mth.clamp(dir.y * 0.5D + 0.5D, 0.0D, 1.0D);
                    color = blend(sky, 0xFFFFFFFF, (float) (h * 0.35D));
                }
                // distance haze: the silver edge of the mirror
                color = blend(color, fog, 0.12F);
                if (dazzled) {
                    // daylight burns a spider's eyes: a pale wash over the whole frame
                    color = blend(color, 0xFFE8F0F8, 0.28F);
                }
                out[py * size + px] = color;
            }
        }
        if (spider) {
            applySpiderLook(out, size);
        }
    }

    /**
     * Renders a top-down map of {@code radius} blocks around {@code centre}.
     *
     * The map uses a calibrated mid-grey sampling pass for the farseer table and the hologram so the relief
     * does not inherit the surrounding world's tint and stays readable in any light.
     */
    public static void map(ClientLevel level, BlockPos centre, int radius, int[] out, int size) {
        int baseHeight = level.getHeight(Heightmap.Types.WORLD_SURFACE, centre.getX(), centre.getZ());
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double fx = (px + 0.5D) / size * 2.0D - 1.0D;
                double fz = (py + 0.5D) / size * 2.0D - 1.0D;
                int x = centre.getX() + Mth.floor(fx * radius);
                int z = centre.getZ() + Mth.floor(fz * radius);
                int color = sampleSurface(level, x, z, baseHeight);
                out[py * size + px] = color;
            }
        }
        // the table's own mark
        int mid = size / 2;
        for (int i = -2; i <= 2; i++) {
            put(out, size, mid + i, mid, 0xFFE8E4D8);
            put(out, size, mid, mid + i, 0xFFE8E4D8);
        }
    }

    /**
     * Samples the surface height of an {@code nx × nz} grid over {@code radius} blocks around {@code centre} and
     * writes how far each cell stands above the lowest cell of the area into {@code out} (1 = level with the
     * lowest ground, capped at 255), or 0 for a cell whose chunk is not loaded. The values are not stretched to
     * fill the range on purpose: one block of land is always the same slice of relief, so a village's cottages
     * stay small next to a mountain range instead of becoming towers of their own.
     */
    public static void heights(ClientLevel level, BlockPos centre, int radius, int nx, int nz, int[] out) {
        int[] raw = new int[nx * nz];
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int pz = 0; pz < nz; pz++) {
            for (int px = 0; px < nx; px++) {
                int x = centre.getX() + Mth.floor((((px + 0.5D) / nx) * 2.0D - 1.0D) * radius);
                int z = centre.getZ() + Mth.floor((((pz + 0.5D) / nz) * 2.0D - 1.0D) * radius);
                int index = pz * nx + px;
                if (!level.isLoaded(new BlockPos(x, centre.getY(), z))) {
                    raw[index] = Integer.MIN_VALUE;
                    continue;
                }
                int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                raw[index] = height;
                if (height < min) {
                    min = height;
                }
                if (height > max) {
                    max = height;
                }
            }
        }
        if (max < min) {
            java.util.Arrays.fill(out, 0);
            return;
        }
        for (int i = 0; i < nx * nz; i++) {
            int height = raw[i];
            if (height == Integer.MIN_VALUE) {
                out[i] = 0;
                continue;
            }
            out[i] = Math.min(255, 1 + height - min);
        }
    }

    /** The muted ripple of a mirror that has no signal. */
    public static void ripple(int[] out, int size, long seed) {
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double wave = Math.sin((x * 0.35D) + (y * 0.21D) + seed * 0.0017D)
                        + Math.sin((x * 0.11D) - (y * 0.17D) + seed * 0.0031D);
                int value = (int) (22 + wave * 12);
                out[y * size + x] = 0xFF000000 | (value << 16) | ((value + 8) << 8) | (value + 18);
            }
        }
    }

    private static int trace(ClientLevel level, Vec3 eye, Vec3 dir, int range, double density) {
        double step = 1.0D;
        for (double t = 0.6D; t <= range; t += step) {
            Vec3 at = eye.add(dir.scale(t));
            BlockPos pos = BlockPos.containing(at);
            if (!level.isLoaded(pos)) {
                return 0;
            }
            BlockState state = level.getBlockState(pos);
            MapColor mapColor;
            if (!state.getFluidState().isEmpty()) {
                mapColor = MapColor.WATER;
            } else if (!state.isAir() && !state.getCollisionShape(level, pos).isEmpty()) {
                mapColor = state.getMapColor(level, pos);
            } else {
                continue;
            }
            int brightness = level.getBrightness(LightLayer.SKY, pos);
            int rgb = fromMapColor(mapColor, brightness > 11 ? MapColor.Brightness.HIGH
                    : brightness > 6 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOW);
            double shade = Mth.clamp(t / (range * density), 0.0D, 1.0D) * 0.55D;
            return blend(rgb, 0xFF10121A, (float) shade);
        }
        return 0;
    }

    private static int sampleSurface(ClientLevel level, int x, int z, int baseHeight) {
        if (!level.isLoaded(new BlockPos(x, baseHeight, z))) {
            return 0xFF14161B;
        }
        int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos pos = new BlockPos(x, height - 1, z);
        BlockState state = level.getBlockState(pos);
        MapColor mapColor = state.getFluidState().isEmpty() ? state.getMapColor(level, pos) : MapColor.WATER;
        MapColor.Brightness brightness;
        int diff = height - baseHeight;
        if (diff > 6) {
            brightness = MapColor.Brightness.HIGH;
        } else if (diff > 1) {
            brightness = MapColor.Brightness.HIGH;
        } else if (diff < -6) {
            brightness = MapColor.Brightness.LOWEST;
        } else if (diff < -1) {
            brightness = MapColor.Brightness.LOW;
        } else {
            brightness = MapColor.Brightness.NORMAL;
        }
        return MID_GREY;
    }

    /**
     * Map colours are packed ABGR (blue in the high byte) because the map texture stores them that way, while
     * every picture in the mod is built as ARGB. Without this swap water (0x4040FF) comes out red.
     */
    private static final int MID_GREY = 0xFF808080;

    private static int fromMapColor(MapColor mapColor, MapColor.Brightness brightness) {
        int abgr = mapColor.calculateRGBColor(brightness);
        int blue = (abgr >> 16) & 0xFF;
        int green = (abgr >> 8) & 0xFF;
        int red = abgr & 0xFF;
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static void applySpiderLook(int[] pixels, int size) {
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int index = y * size + x;
                int c = pixels[index];
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;
                // cold, slightly shifted spectrum
                r = (int) (r * 0.62D + 8);
                g = (int) (g * 0.86D + 4);
                b = (int) Math.min(255, b * 1.18D + 12);
                double dx = (x - size * 0.5D) / (size * 0.5D);
                double dy = (y - size * 0.5D) / (size * 0.5D);
                double vignette = Math.min(1.0D, (dx * dx + dy * dy) * 0.45D);
                r = (int) (r * (1.0D - vignette * 0.7D));
                g = (int) (g * (1.0D - vignette * 0.7D));
                b = (int) (b * (1.0D - vignette * 0.6D));
                pixels[index] = 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
            }
        }
    }

    private static void put(int[] out, int size, int x, int y, int color) {
        if (x >= 0 && y >= 0 && x < size && y < size) {
            out[y * size + x] = color;
        }
    }

    private static int blend(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF;
        int ab = a & 0xFF;
        int br = (b >> 16) & 0xFF;
        int bg = (b >> 8) & 0xFF;
        int bb = b & 0xFF;
        return 0xFF000000
                | (clamp((int) (ar + (br - ar) * t)) << 16)
                | (clamp((int) (ag + (bg - ag) * t)) << 8)
                | clamp((int) (ab + (bb - ab) * t));
    }

    private static int clamp(int value) {
        return Mth.clamp(value, 0, 255);
    }

    private AuraSight() {
    }
}
