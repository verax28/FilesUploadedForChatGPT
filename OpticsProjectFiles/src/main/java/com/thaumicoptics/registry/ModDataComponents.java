package com.thaumicoptics.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumicoptics.ThaumicOptics;
import com.thaumicoptics.content.link.ChannelKey;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item data components: mirror acquaintance, panel pair, table binding and call membership. */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(ThaumicOptics.MOD_ID);

    /** The camera a display item has been introduced to. */
    public static final java.util.function.Supplier<DataComponentType<ChannelKey>> CHANNEL_BINDING =
            COMPONENTS.registerComponentType("channel_binding", builder -> builder
                    .persistent(ChannelKey.CODEC)
                    .networkSynchronized(ChannelKey.STREAM_CODEC));

    /** The panel a hand mirror (or display item) is currently paired with. */
    public static final java.util.function.Supplier<DataComponentType<GlobalPos>> PANEL_LINK =
            COMPONENTS.registerComponentType("panel_link", builder -> builder
                    .persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC));

    /** The farseer table a navigator tablet follows. */
    public static final java.util.function.Supplier<DataComponentType<TableBinding>> TABLE_BINDING =
            COMPONENTS.registerComponentType("table_binding", builder -> builder
                    .persistent(TableBinding.CODEC)
                    .networkSynchronized(TableBinding.STREAM_CODEC));

    /** The silver call network a pocket mirror belongs to. */
    public static final java.util.function.Supplier<DataComponentType<UUID>> CALL_NETWORK =
            COMPONENTS.registerComponentType("call_network", builder -> builder
                    .persistent(UUIDUtil.CODEC)
                    .networkSynchronized(UUIDUtil.STREAM_CODEC));

    public record TableBinding(GlobalPos table, int radius, boolean hologram) {
        public static final Codec<TableBinding> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.CODEC.fieldOf("table").forGetter(TableBinding::table),
                Codec.INT.fieldOf("radius").forGetter(TableBinding::radius),
                Codec.BOOL.fieldOf("hologram").forGetter(TableBinding::hologram)
        ).apply(instance, TableBinding::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, TableBinding> STREAM_CODEC = StreamCodec.composite(
                GlobalPos.STREAM_CODEC, TableBinding::table,
                net.minecraft.network.codec.ByteBufCodecs.VAR_INT, TableBinding::radius,
                net.minecraft.network.codec.ByteBufCodecs.BOOL, TableBinding::hologram,
                TableBinding::new
        );
    }

    private ModDataComponents() {
    }
}
