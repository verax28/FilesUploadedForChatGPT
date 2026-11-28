package com.thaumicoptics.content.blockentity;

import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.content.block.SpiderEyeBlock;
import com.thaumicoptics.content.link.ChannelKey;
import com.thaumicoptics.registry.ModBlockEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A camera: a mirror eye or a spider eye. It owns the channel it broadcasts under and the attunement
 * numbers a wand changes.
 */
public class CameraBlockEntity extends SyncedBlockEntity {
    private UUID channelId = UUID.randomUUID();
    private float pan;
    private float tilt;
    private int zoom = 1;
    private int range = -1;
    private int stock = TOConfig.SPIDER_EYE_STOCK.get();
    private long lastFeedDay;

    public CameraBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CAMERA.get(), pos, state);
    }

    public boolean isSpider() {
        return getBlockState().getBlock() instanceof SpiderEyeBlock;
    }

    public UUID channelId() {
        return channelId;
    }

    public ChannelKey key() {
        return new ChannelKey(channelId, GlobalPos.of(level.dimension(), worldPosition));
    }

    public float pan() {
        return pan;
    }

    public float tilt() {
        return tilt;
    }

    public int zoom() {
        return zoom;
    }

    public int range() {
        return range < 0 ? TOConfig.EYE_RANGE.get() : range;
    }

    public int stock() {
        return stock;
    }

    public boolean hasFood() {
        return stock > 0;
    }

    public void cyclePan() {
        pan = (pan + 45.0F) % 360.0F;
    }

    public void cycleTilt() {
        tilt += 15.0F;
        if (tilt > 45.0F) {
            tilt = -45.0F;
        }
    }

    public void cycleZoom(int maxZoom) {
        zoom = zoom >= maxZoom ? 1 : zoom + 1;
    }

    public boolean feed(int maxStock) {
        if (stock >= maxStock) {
            return false;
        }
        stock++;
        return true;
    }

    public void consumeEye() {
        if (stock > 0) {
            stock--;
        }
    }

    public void serverTick() {
        if (level == null || level.isClientSide || !isSpider()) {
            return;
        }
        long day = level.getGameTime() / 24000L;
        if (day != lastFeedDay) {
            lastFeedDay = day;
            if (TOConfig.SPIDER_EYES_PER_DAY.get() > 0 && stock > 0) {
                consumeEye();
                sync();
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putUUID("channel", channelId);
        tag.putFloat("pan", pan);
        tag.putFloat("tilt", tilt);
        tag.putInt("zoom", zoom);
        tag.putInt("range", range);
        tag.putInt("stock", stock);
        tag.putLong("lastFeedDay", lastFeedDay);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("channel")) {
            channelId = tag.getUUID("channel");
        }
        pan = tag.getFloat("pan");
        tilt = tag.getFloat("tilt");
        zoom = Math.max(1, tag.getInt("zoom"));
        range = tag.contains("range") ? tag.getInt("range") : -1;
        stock = tag.contains("stock") ? tag.getInt("stock") : TOConfig.SPIDER_EYE_STOCK.get();
        lastFeedDay = tag.getLong("lastFeedDay");
    }
}
