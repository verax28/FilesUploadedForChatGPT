package com.thaumicoptics.content.blockentity;

import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.content.link.ChannelKey;
import com.thaumicoptics.content.link.MirrorPanels;
import com.thaumicoptics.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A revelation display: a mirror that shows what an eye saw. It holds up to four channels, stitches
 * with its neighbours, can be paired with another sheet for transport and passage, and — once
 * upgraded to a call mirror — takes part in the silver call network.
 */
public class DisplayBlockEntity extends SyncedBlockEntity {
    /** One camera's sight, copied onto the display so far-away clients can draw it. */
    public static final class ChannelView {
        public ChannelKey key;
        public float pan;
        public float tilt;
        public int zoom = 1;
        public int range = 64;
        public boolean spider;
        public boolean live;
        public float light = 15.0F;
        public boolean hasFood = true;

        public ChannelView(ChannelKey key) {
            this.key = key;
        }
    }

    private final List<ChannelView> channels = new ArrayList<>();
    private int active;
    private boolean mosaic;
    private boolean enabled = true;
    private boolean callMirror;
    private UUID owner;
    private UUID network;
    @Nullable
    private GlobalPos pair;
    private int callState;
    @Nullable
    private GlobalPos callPartner;
    @Nullable
    private MirrorPanels.Panel cachedPanel;
    private long panelStamp;

    public DisplayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DISPLAY.get(), pos, state);
    }

    public List<ChannelView> channels() {
        return channels;
    }

    @Nullable
    public ChannelView activeChannel() {
        if (channels.isEmpty()) {
            return null;
        }
        return channels.get(Math.floorMod(active, channels.size()));
    }

    public int active() {
        return active;
    }

    public boolean mosaic() {
        return mosaic;
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean isCallMirror() {
        return callMirror;
    }

    public void setCallMirror(boolean value) {
        this.callMirror = value;
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    @Nullable
    public UUID network() {
        return network;
    }

    public void setNetwork(@Nullable UUID network) {
        this.network = network;
    }

    @Nullable
    public GlobalPos pair() {
        return pair;
    }

    public void setPair(@Nullable GlobalPos pair) {
        this.pair = pair;
        sync();
    }

    public int callState() {
        return callState;
    }

    @Nullable
    public GlobalPos callPartner() {
        return callPartner;
    }

    public void setCallState(int state, @Nullable GlobalPos partner) {
        if (this.callState != state || !java.util.Objects.equals(this.callPartner, partner)) {
            this.callState = state;
            this.callPartner = partner;
            sync();
        }
    }

    public boolean addChannel(ChannelView view) {
        if (channels.size() >= TOConfig.CHANNELS_PER_DISPLAY.get()) {
            return false;
        }
        if (channels.stream().anyMatch(existing -> existing.key.id().equals(view.key.id()))) {
            return false;
        }
        channels.add(view);
        sync();
        return true;
    }

    public void cycleChannel() {
        if (!channels.isEmpty()) {
            active = (active + 1) % channels.size();
            sync();
        }
    }

    public void toggleMosaic() {
        mosaic = !mosaic;
        sync();
    }

    public void toggleEnabled() {
        enabled = !enabled;
        sync();
    }

    /** Re-reads the cameras this display is acquainted with. Called on the server. */
    public void refreshChannels() {
        if (level == null || level.isClientSide) {
            return;
        }
        boolean changed = false;
        for (ChannelView view : channels) {
            boolean live = false;
            if (view.key.camera().dimension() == level.dimension()) {
                BlockPos cameraPos = view.key.camera().pos();
                if (level.isLoaded(cameraPos) && level.getBlockEntity(cameraPos) instanceof CameraBlockEntity camera) {
                    view.pan = camera.pan();
                    view.tilt = camera.tilt();
                    view.zoom = camera.zoom();
                    view.range = camera.range();
                    view.spider = camera.isSpider();
                    view.hasFood = camera.hasFood();
                    view.light = level.getLightEmission(cameraPos);
                    live = view.hasFood || !camera.isSpider();
                    changed = true;
                }
            }
            if (view.live != live) {
                view.live = live;
                changed = true;
            }
        }
        if (changed) {
            sync();
        }
    }

    public MirrorPanels.Panel panel() {
        if (level == null) {
            return null;
        }
        long now = level.getGameTime();
        if (cachedPanel == null || now - panelStamp > 40L || now < panelStamp) {
            cachedPanel = MirrorPanels.of(level, worldPosition);
            panelStamp = now;
        }
        return cachedPanel;
    }

    public void invalidatePanel() {
        cachedPanel = null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("active", active);
        tag.putBoolean("mosaic", mosaic);
        tag.putBoolean("enabled", enabled);
        tag.putBoolean("callMirror", callMirror);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        if (network != null) {
            tag.putUUID("network", network);
        }
        if (pair != null) {
            tag.putString("pairDim", pair.dimension().location().toString());
            tag.putLong("pairPos", pair.pos().asLong());
        }
        tag.putInt("callState", callState);
        if (callPartner != null) {
            tag.putString("partnerDim", callPartner.dimension().location().toString());
            tag.putLong("partnerPos", callPartner.pos().asLong());
        }
        ListTag list = new ListTag();
        for (ChannelView view : channels) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("channel", view.key.id());
            entry.putString("dim", view.key.camera().dimension().location().toString());
            entry.putLong("camera", view.key.camera().pos().asLong());
            entry.putFloat("pan", view.pan);
            entry.putFloat("tilt", view.tilt);
            entry.putInt("zoom", view.zoom);
            entry.putInt("range", view.range);
            entry.putBoolean("spider", view.spider);
            entry.putBoolean("live", view.live);
            entry.putBoolean("hasFood", view.hasFood);
            entry.putFloat("light", view.light);
            list.add(entry);
        }
        tag.put("channels", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        active = tag.getInt("active");
        mosaic = tag.getBoolean("mosaic");
        enabled = !tag.contains("enabled") || tag.getBoolean("enabled");
        callMirror = tag.getBoolean("callMirror");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        network = tag.hasUUID("network") ? tag.getUUID("network") : null;
        pair = readPos(tag, "pairDim", "pairPos");
        callState = tag.getInt("callState");
        callPartner = readPos(tag, "partnerDim", "partnerPos");
        channels.clear();
        ListTag list = tag.getList("channels", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation dim = ResourceLocation.tryParse(entry.getString("dim"));
            if (dim == null) {
                continue;
            }
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dim);
            ChannelKey channel = new ChannelKey(entry.getUUID("channel"),
                    GlobalPos.of(key, BlockPos.of(entry.getLong("camera"))));
            ChannelView view = new ChannelView(channel);
            view.pan = entry.getFloat("pan");
            view.tilt = entry.getFloat("tilt");
            view.zoom = Math.max(1, entry.getInt("zoom"));
            view.range = entry.getInt("range");
            view.spider = entry.getBoolean("spider");
            view.live = entry.getBoolean("live");
            view.hasFood = !entry.contains("hasFood") || entry.getBoolean("hasFood");
            view.light = entry.getFloat("light");
            channels.add(view);
        }
        cachedPanel = null;
    }

    @Nullable
    private static GlobalPos readPos(CompoundTag tag, String dimKey, String posKey) {
        if (!tag.contains(dimKey)) {
            return null;
        }
        ResourceLocation dim = ResourceLocation.tryParse(tag.getString(dimKey));
        if (dim == null) {
            return null;
        }
        return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(tag.getLong(posKey)));
    }
}
