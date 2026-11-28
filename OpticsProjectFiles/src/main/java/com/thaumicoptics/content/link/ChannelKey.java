package com.thaumicoptics.content.link;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * The identity of a sight channel: a camera and the id it broadcasts under. Displays remember the id,
 * never the coordinates, so a camera can be moved without breaking its acquaintances.
 */
public record ChannelKey(UUID id, GlobalPos camera) {
    public static final Codec<ChannelKey> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(ChannelKey::id),
            GlobalPos.CODEC.fieldOf("camera").forGetter(ChannelKey::camera)
    ).apply(instance, ChannelKey::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChannelKey> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ChannelKey::id,
            GlobalPos.STREAM_CODEC, ChannelKey::camera,
            ChannelKey::new
    );

    public static ChannelKey create(GlobalPos camera) {
        return new ChannelKey(UUID.randomUUID(), camera);
    }
}
