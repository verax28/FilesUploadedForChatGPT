package com.thaumicoptics.client.vision;

import com.thaumicoptics.ThaumicOptics;
import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.content.blockentity.DisplayBlockEntity;
import com.thaumicoptics.content.blockentity.FarseerTableBlockEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps one small dynamic texture per sight: a camera channel, a call partner, a farseer table, or the
 * mute ripple of a mirror without signal. Pictures are refreshed at the configured channel rate, never
 * per frame.
 */
public final class ChannelTextures {
    private static final class Entry {
        final DynamicTexture texture;
        final ResourceLocation id;
        final int[] pixels;
        final int size;
        long last;
        int signature;

        Entry(DynamicTexture texture, ResourceLocation id, int[] pixels, int size) {
            this.texture = texture;
            this.id = id;
            this.pixels = pixels;
            this.size = size;
        }
    }

    private static final Map<ResourceLocation, Entry> CACHE = new HashMap<>();

    /** The heightmap behind a hologram relief, refreshed on the same one-second clock as the pictures. */
    private static final class Heights {
        final int[] values;
        long last;

        Heights(int nx, int nz) {
            this.values = new int[nx * nz];
        }
    }

    private static final Map<ResourceLocation, Heights> HEIGHTS = new HashMap<>();

    public static ResourceLocation channel(DisplayBlockEntity.ChannelView view) {
        int size = TOConfig.CAPTURE_RESOLUTION.get();
        Entry entry = entry(ThaumicOptics.id("channel/" + view.key.id()), size);
        long now = System.currentTimeMillis();
        int interval = Math.max(50, 1000 / Math.max(1, TOConfig.CHANNEL_REFRESH_PER_SECOND.get()));
        if (now - entry.last < interval) {
            return entry.id;
        }
        entry.last = now;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return entry.id;
        }
        BlockPos cameraPos = view.key.camera().pos();
        if (view.key.camera().dimension() != level.dimension() || !level.isLoaded(cameraPos) || !view.live) {
            AuraSight.ripple(entry.pixels, size, now);
            upload(entry);
            return entry.id;
        }
        BlockState state = level.getBlockState(cameraPos);
        Direction facing = state.hasProperty(com.thaumicoptics.content.block.AbstractMirrorPaneBlock.FACING)
                ? state.getValue(com.thaumicoptics.content.block.AbstractMirrorPaneBlock.FACING)
                : Direction.NORTH;
        Vec3 eye = Vec3.atCenterOf(cameraPos).add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.55D));
        Vec3 forward = direction(facing, view.pan, view.tilt);
        float fov = (float) (view.spider ? 110.0D : 70.0D / Math.max(1, view.zoom));
        int light = level.getMaxLocalRawBrightness(cameraPos);
        if (view.spider && light > TOConfig.SPIDER_BLIND_LIGHT.get()) {
            AuraSight.ripple(entry.pixels, size, now);
            upload(entry);
            return entry.id;
        }
        AuraSight.camera(level, eye, forward, fov, view.range, view.spider, light, entry.pixels, size);
        upload(entry);
        return entry.id;
    }

    /** The view out of a partner mirror during a call. */
    public static ResourceLocation partner(GlobalPos partner) {
        int size = TOConfig.CAPTURE_RESOLUTION.get();
        Entry entry = entry(ThaumicOptics.id("call/" + partner.pos().asLong()), size);
        long now = System.currentTimeMillis();
        if (now - entry.last < 200L) {
            return entry.id;
        }
        entry.last = now;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || partner.dimension() != level.dimension() || !level.isLoaded(partner.pos())) {
            AuraSight.ripple(entry.pixels, size, now);
            upload(entry);
            return entry.id;
        }
        BlockState state = level.getBlockState(partner.pos());
        Direction facing = state.hasProperty(com.thaumicoptics.content.block.AbstractMirrorPaneBlock.FACING)
                ? state.getValue(com.thaumicoptics.content.block.AbstractMirrorPaneBlock.FACING)
                : Direction.NORTH;
        Vec3 eye = Vec3.atCenterOf(partner.pos()).add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.55D));
        AuraSight.camera(level, eye, direction(facing, 0.0F, 0.0F), 85.0F, 48, false,
                level.getMaxLocalRawBrightness(partner.pos()), entry.pixels, size);
        upload(entry);
        return entry.id;
    }

    public static ResourceLocation ripple(int seed) {
        int size = 32;
        Entry entry = entry(ThaumicOptics.id("ripple/" + seed), size);
        long now = System.currentTimeMillis();
        if (now - entry.last < 150L) {
            return entry.id;
        }
        entry.last = now;
        AuraSight.ripple(entry.pixels, size, now);
        upload(entry);
        return entry.id;
    }

    /**
     * A farseer table's bird's-eye picture, or its frozen last frame when the vis ran out. Linked tables share
     * one picture: every table of a cluster keys its texture by the cluster's anchor and the shared radius, so
     * the bowls and the hologram all show the same frame of the same ground.
     */
    public static ResourceLocation table(FarseerTableBlockEntity table) {
        int size = 128;
        FarseerTableBlockEntity view = table.leaderTable();
        Entry entry = entry(ThaumicOptics.id("farseer/" + view.getBlockPos().asLong() + "/" + view.radius()), size);
        long now = System.currentTimeMillis();
        if (now - entry.last < 1000L) {
            return entry.id;
        }
        entry.last = now;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return entry.id;
        }
        if (!table.powered()) {
            // When the table has no vis, show a neutral, static bowl instead of freezing the last frame.
            AuraSight.map(level, view.getBlockPos(), view.radius(), entry.pixels, size);
            upload(entry);
            return entry.id;
        }
        AuraSight.map(level, view.getBlockPos(), view.radius(), entry.pixels, size);
        upload(entry);
        return entry.id;
    }

    /** Surface height of every cell of a hologram relief, as 0–255 (0 where the land is not loaded). */
    public static int[] heights(BlockPos centre, int radius, int nx, int nz) {
        ResourceLocation key = ThaumicOptics.id("relief/" + centre.asLong() + "/" + radius + "/" + nx + "x" + nz);
        Heights entry = HEIGHTS.computeIfAbsent(key, k -> new Heights(nx, nz));
        long now = System.currentTimeMillis();
        if (now - entry.last < 1000L) {
            return entry.values;
        }
        entry.last = now;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return entry.values;
        }
        AuraSight.heights(level, centre, radius, nx, nz, entry.values);
        return entry.values;
    }

    /** A plain map of a table's surroundings for the navigator tablet screen. */
    public static ResourceLocation tabletMap(GlobalPos table, int radius, int size) {
        Entry entry = entry(ThaumicOptics.id("tablet/" + table.pos().asLong() + "/" + radius), size);
        long now = System.currentTimeMillis();
        if (now - entry.last < 1000L) {
            return entry.id;
        }
        entry.last = now;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || table.dimension() != level.dimension()) {
            AuraSight.ripple(entry.pixels, size, now);
            upload(entry);
            return entry.id;
        }
        AuraSight.map(level, table.pos(), radius, entry.pixels, size);
        upload(entry);
        return entry.id;
    }

    private static Entry entry(ResourceLocation id, int size) {
        return CACHE.computeIfAbsent(id, key -> {
            DynamicTexture texture = new DynamicTexture(size, size, true);
            Minecraft.getInstance().getTextureManager().register(key, texture);
            return new Entry(texture, key, new int[size * size], size);
        });
    }

    private static void upload(Entry entry) {
        var image = entry.texture.getPixels();
        for (int y = 0; y < entry.size; y++) {
            for (int x = 0; x < entry.size; x++) {
                int argb = entry.pixels[y * entry.size + x];
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                // NativeImage stores ABGR
                image.setPixelRGBA(x, y, 0xFF000000 | (b << 16) | (g << 8) | r);
            }
        }
        entry.texture.upload();
    }

    /** The look direction of a pane after panorama and tilt are applied. */
    public static Vec3 direction(Direction facing, float pan, float tilt) {
        float baseYaw;
        float basePitch;
        if (facing == Direction.UP) {
            baseYaw = 0.0F;
            basePitch = -90.0F;
        } else if (facing == Direction.DOWN) {
            baseYaw = 0.0F;
            basePitch = 90.0F;
        } else {
            baseYaw = facing.toYRot();
            basePitch = 0.0F;
        }
        float yaw = (baseYaw + pan) * Mth.DEG_TO_RAD;
        float pitch = (basePitch + tilt) * Mth.DEG_TO_RAD;
        float cosPitch = Mth.cos(pitch);
        return new Vec3(-Mth.sin(yaw) * cosPitch, -Mth.sin(pitch), Mth.cos(yaw) * cosPitch);
    }

    private ChannelTextures() {
    }
}
