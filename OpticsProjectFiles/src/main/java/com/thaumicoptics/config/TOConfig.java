package com.thaumicoptics.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Every balance number from the design document, exposed to modpacks. */
public final class TOConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    // --- Mirror eye (5.1) ---
    public static final ModConfigSpec.IntValue EYE_RANGE = B
            .comment("Default sight range of a mirror eye, in blocks (16-128).")
            .defineInRange("eyeRange", 64, 16, 128);
    public static final ModConfigSpec.IntValue EYE_MAX_ZOOM = B
            .comment("Highest zoom step of a mirror eye.")
            .defineInRange("eyeMaxZoom", 8, 1, 8);

    // --- Revelation display (5.2) ---
    public static final ModConfigSpec.IntValue CHANNELS_PER_DISPLAY = B
            .comment("How many camera channels one revelation display can hold.")
            .defineInRange("channelsPerDisplay", 4, 1, 8);
    public static final ModConfigSpec.IntValue MAX_PANEL_SIZE = B
            .comment("Largest stitched mirror panel along one axis.")
            .defineInRange("maxPanelSize", 8, 1, 16);
    public static final ModConfigSpec.IntValue CHANNEL_REFRESH_PER_SECOND = B
            .comment("How often a channel picture is refreshed per second.")
            .defineInRange("channelRefreshPerSecond", 5, 1, 20);
    public static final ModConfigSpec.IntValue MAX_ACTIVE_CHANNELS_PER_CLIENT = B
            .comment("Render budget: channels drawn at once on a client.")
            .defineInRange("maxActiveChannelsPerClient", 4, 1, 16);
    public static final ModConfigSpec.IntValue CAPTURE_RESOLUTION = B
            .comment("Resolution of a channel picture, in pixels per side.")
            .defineInRange("captureResolution", 64, 16, 256);

    // --- Spider eye (5.5) ---
    public static final ModConfigSpec.IntValue SPIDER_EYES_PER_DAY = B
            .comment("Spider eyes a spider eye camera eats per in-game day.")
            .defineInRange("spiderEyesPerDay", 1, 0, 8);
    public static final ModConfigSpec.IntValue SPIDER_BLIND_LIGHT = B
            .comment("Light level at which the spider eye is dazzled.")
            .defineInRange("spiderBlindLight", 12, 0, 15);
    public static final ModConfigSpec.IntValue SPIDER_EYE_STOCK = B
            .comment("How many eyes the spider eye can hold when full.")
            .defineInRange("spiderEyeStock", 4, 1, 16);

    // --- Farseer table (5.3) ---
    public static final ModConfigSpec.IntValue FARSEER_DEFAULT_RADIUS = B
            .comment("Default farseer radius in blocks.")
            .defineInRange("farseerDefaultRadius", 128, 32, 512);
    public static final ModConfigSpec.IntValue FARSEER_MIN_RADIUS = B
            .comment("Smallest farseer radius.")
            .defineInRange("farseerMinRadius", 16, 16, 512);
    public static final ModConfigSpec.IntValue FARSEER_MAX_RADIUS = B
            .comment("Largest farseer radius.")
            .defineInRange("farseerMaxRadius", 512, 32, 512);
    public static final ModConfigSpec.IntValue FARSEER_RADIUS_STEP = B
            .comment("How much one wand tap adds to the farseer radius.")
            .defineInRange("farseerRadiusStep", 16, 8, 128);
    public static final ModConfigSpec.IntValue FARSEER_HOLOGRAM_MAX_RADIUS = B
            .comment("Hologram mode is capped at this radius for a lone table.")
            .defineInRange("farseerHologramMaxRadius", 256, 32, 512);
    public static final ModConfigSpec.IntValue HOLOGRAM_CLUSTER_EXTRA_RADIUS = B
            .comment("Extra farseer radius unlocked per table linked into a hologram cluster.")
            .defineInRange("hologramClusterExtraRadius", 64, 0, 256);
    public static final ModConfigSpec.DoubleValue FARSEER_VIS_PER_SECOND = B
            .comment("Vis drained per second by a farseer table, per 128 blocks of radius.")
            .defineInRange("farseerVisPerSecond", 0.25D, 0.0D, 16.0D);

    // --- Call network (5.4) ---
    public static final ModConfigSpec.IntValue CALL_MAX_PARTICIPANTS = B
            .comment("Participants in one shared call.")
            .defineInRange("callMaxParticipants", 4, 2, 4);
    public static final ModConfigSpec.BooleanValue POCKET_MIRROR_CALLS = B
            .comment("Allow a call hand mirror in the inventory to ring and answer from anywhere.")
            .define("pocketMirrorCalls", true);
    public static final ModConfigSpec.DoubleValue CALL_VIS_PER_MINUTE = B
            .comment("Vis a call costs its caller per minute.")
            .defineInRange("callVisPerMinute", 1.0D, 0.0D, 16.0D);

    // --- Mirror transport (5.6) ---
    public static final ModConfigSpec.BooleanValue ALLOW_PASSAGE = B
            .comment("Allow walking through a paired mirror panel.")
            .define("allowPassage", true);
    public static final ModConfigSpec.BooleanValue ALLOW_TRANSPORT = B
            .comment("Allow sending item stacks through a paired mirror panel.")
            .define("allowTransport", true);
    public static final ModConfigSpec.DoubleValue PASSAGE_VIS_COST = B
            .comment("Vis paid by the traveller for one passage.")
            .defineInRange("passageVisCost", 1.0D, 0.0D, 32.0D);
    public static final ModConfigSpec.IntValue TRANSPORT_ITEMS_PER_BLOCK = B
            .comment("Items sent per mirrored block of panel for one gesture.")
            .defineInRange("transportItemsPerBlock", 4, 1, 16);

    public static final ModConfigSpec SPEC = B.build();

    private TOConfig() {
    }
}
