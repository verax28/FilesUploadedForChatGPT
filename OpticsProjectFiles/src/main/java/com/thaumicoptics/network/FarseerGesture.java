package com.thaumicoptics.network;

import com.thaumicoptics.ThaumicOptics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the player held Ctrl and right-clicked a farseer table. Ctrl is a client-only key,
 * so the server cannot see it in the block's own use handler; the client reports the gesture instead.
 */
public record FarseerGesture(BlockPos pos, int action) implements CustomPacketPayload {
    /** Ctrl + right-click: swap the flat map and the hologram. */
    public static final int HOLOGRAM = 0;
    /** Ctrl + Shift + right-click: link this table to a neighbour, or unlink it from its cluster. */
    public static final int CLUSTER = 1;

    public static final CustomPacketPayload.Type<FarseerGesture> TYPE =
            new CustomPacketPayload.Type<>(ThaumicOptics.id("farseer_gesture"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FarseerGesture> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FarseerGesture::pos,
            ByteBufCodecs.VAR_INT, FarseerGesture::action,
            FarseerGesture::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
