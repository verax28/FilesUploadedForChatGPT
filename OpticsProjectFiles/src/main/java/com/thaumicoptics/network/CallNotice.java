package com.thaumicoptics.network;

import com.thaumicoptics.ThaumicOptics;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: a silver call is ringing, connected or over. */
public record CallNotice(int kind, UUID network) implements CustomPacketPayload {
    public static final int RINGING = 0;
    public static final int CONNECTED = 1;
    public static final int ENDED = 2;

    public static final CustomPacketPayload.Type<CallNotice> TYPE =
            new CustomPacketPayload.Type<>(ThaumicOptics.id("call_notice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CallNotice> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CallNotice::kind,
            UUIDUtil.STREAM_CODEC, CallNotice::network,
            CallNotice::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
