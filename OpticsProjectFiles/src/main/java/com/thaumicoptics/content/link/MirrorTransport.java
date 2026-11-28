package com.thaumicoptics.content.link;

import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.compat.ThaumaturgeCompat;
import com.thaumicoptics.content.block.RevelationDisplayBlock;
import com.thaumicoptics.content.blockentity.DisplayBlockEntity;
import com.thaumicoptics.registry.ModDataComponents;
import com.thaumicoptics.registry.ModPayloads;
import com.thaumicoptics.network.CallNotice;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server-side mirror transport: paired sheets exchange items, and a sheet tall enough to walk through
 * is a doorway. Passage is teleportation, never a through-rendered portal.
 */
public final class MirrorTransport {
    private static Item linkingToken;

    /** Thaumaturge's hand mirror, used as the token of the pairing gesture. */
    @Nullable
    public static Item linkingToken() {
        if (linkingToken == null) {
            Item found = BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath("thaumaturge", "hand_mirror"));
            if (found != Items.AIR) {
                linkingToken = found;
            }
        }
        return linkingToken;
    }

    public static boolean isLinkingToken(ItemStack stack) {
        Item token = linkingToken();
        return token != null && stack.getItem() == token;
    }

    /** The canonical gesture: meet one panel, then meet another, and the two sheets are a pair. */
    public static ItemInteractionResult bindPanel(Level level, BlockPos pos, DisplayBlockEntity display,
                                                  Player player, ItemStack stack) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!player.isShiftKeyDown()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        GlobalPos here = GlobalPos.of(level.dimension(), pos);
        GlobalPos previous = stack.get(ModDataComponents.PANEL_LINK.get());
        if (previous == null) {
            stack.set(ModDataComponents.PANEL_LINK.get(), here);
            player.displayClientMessage(Component.translatable("message.thaumicoptics.pair_first"), true);
            return ItemInteractionResult.CONSUME;
        }
        if (previous.equals(here)) {
            stack.remove(ModDataComponents.PANEL_LINK.get());
            player.displayClientMessage(Component.translatable("message.thaumicoptics.pair_cleared"), true);
            return ItemInteractionResult.CONSUME;
        }
        if (previous.dimension() != level.dimension()) {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.pair_dimension"), true);
            return ItemInteractionResult.CONSUME;
        }
        if (!(level.getBlockEntity(previous.pos()) instanceof DisplayBlockEntity other)) {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.pair_missing"), true);
            stack.remove(ModDataComponents.PANEL_LINK.get());
            return ItemInteractionResult.CONSUME;
        }
        display.setPair(previous);
        other.setPair(here);
        stack.remove(ModDataComponents.PANEL_LINK.get());
        player.displayClientMessage(Component.translatable("message.thaumicoptics.paired"), true);
        return ItemInteractionResult.CONSUME;
    }

    /** Sends part of a held stack through a paired sheet. */
    public static ItemInteractionResult sendItem(Level level, BlockPos pos, DisplayBlockEntity display,
                                                 Player player, ItemStack stack) {
        if (!TOConfig.ALLOW_TRANSPORT.get()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        MirrorPanels.Panel panel = display.panel();
        int area = panel == null ? 1 : Math.max(1, panel.area());
        int limit = Math.min(64, area * TOConfig.TRANSPORT_ITEMS_PER_BLOCK.get());
        int count = Math.min(limit, stack.getCount());
        double cost = Math.ceil(count / 16.0D);
        if (!ThaumaturgeCompat.drainVis(level, pos, cost)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.no_vis"), true);
            }
            return ItemInteractionResult.CONSUME;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        Optional<DisplayBlockEntity> partner = partnerOf(level, display);
        if (partner.isEmpty()) {
            return ItemInteractionResult.CONSUME;
        }
        ItemStack sent = stack.copyWithCount(count);
        stack.shrink(count);
        eject(level, partner.get(), sent);
        player.displayClientMessage(Component.translatable("message.thaumicoptics.sent", sent.getHoverName()), true);
        return ItemInteractionResult.CONSUME;
    }

    /** Walks the player through a paired sheet. */
    public static InteractionResult pass(Level level, BlockPos pos, DisplayBlockEntity display, Player player) {
        if (!TOConfig.ALLOW_PASSAGE.get()) {
            return InteractionResult.PASS;
        }
        MirrorPanels.Panel panel = display.panel();
        MirrorPanels.Panel source = panel == null ? null : panel;
        boolean doorway = source != null && source.isDoorway();
        if (!doorway && !player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.too_narrow"), true);
            }
            return InteractionResult.CONSUME;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Optional<DisplayBlockEntity> partner = partnerOf(level, display);
        if (partner.isEmpty()) {
            return InteractionResult.CONSUME;
        }
        MirrorPanels.Panel destination = partner.get().panel();
        if (destination == null || !destination.isDoorway()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.too_narrow"), true);
            }
            return InteractionResult.CONSUME;
        }
        if (!ThaumaturgeCompat.drainVis(level, pos, TOConfig.PASSAGE_VIS_COST.get())) {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.no_vis"), true);
            return InteractionResult.CONSUME;
        }
        Vec3 exit = frontOf(level, destination);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.teleportTo((ServerLevel) level, exit.x, exit.y, exit.z,
                    destination.facing().toYRot(), 0.0F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 0.6F);
            level.playSound(null, BlockPos.containing(exit), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.4F);
        }
        return InteractionResult.CONSUME;
    }

    /** Call mirror interaction: start, answer, join or leave a call. */
    public static InteractionResult useCallMirror(Level level, BlockPos pos, DisplayBlockEntity display, Player player) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        UUID network = display.network();
        if (network == null) {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.no_network"), true);
            return InteractionResult.CONSUME;
        }
        GlobalPos self = GlobalPos.of(level.dimension(), pos);
        CallRegistry registry = CallRegistry.get(serverLevel);
        registry.register(network, self);
        CallRegistry.Session session = registry.session(network);
        if (session == null) {
            registry.start(serverLevel, network, self);
            notifyPockets(serverLevel, network, CallNotice.RINGING);
            player.displayClientMessage(Component.translatable("message.thaumicoptics.ringing"), true);
            return InteractionResult.CONSUME;
        }
        if (session.ringing.contains(self)) {
            if (registry.answer(serverLevel, network, self)) {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.answered"), true);
                notifyPockets(serverLevel, network, CallNotice.CONNECTED);
            } else {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.call_full"), true);
            }
            return InteractionResult.CONSUME;
        }
        if (session.talking.contains(self)) {
            registry.hangup(network, self);
            notifyPockets(serverLevel, network, CallNotice.ENDED);
            player.displayClientMessage(Component.translatable("message.thaumicoptics.hung_up"), true);
            return InteractionResult.CONSUME;
        }
        if (registry.answer(serverLevel, network, self)) {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.joined"), true);
        } else {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.call_full"), true);
        }
        return InteractionResult.CONSUME;
    }

    /** Keeps a call mirror's local state in step with the registry. */
    public static void tickCall(Level level, BlockPos pos, DisplayBlockEntity display) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        UUID network = display.network();
        if (network == null) {
            display.setCallState(0, null);
            return;
        }
        CallRegistry.Session session = CallRegistry.get(serverLevel).session(network);
        if (session == null) {
            display.setCallState(0, null);
            return;
        }
        GlobalPos self = GlobalPos.of(level.dimension(), pos);
        if (session.ringing.contains(self)) {
            display.setCallState(1, session.initiator);
        } else if (session.talking.contains(self)) {
            GlobalPos partner = session.talking.stream()
                    .filter(other -> !other.equals(self))
                    .findFirst()
                    .orElse(session.initiator.equals(self) ? null : session.initiator);
            display.setCallState(2, partner);
        } else {
            display.setCallState(0, null);
        }
    }

    public static void notifyPockets(ServerLevel level, UUID network, int kind) {
        if (!TOConfig.POCKET_MIRROR_CALLS.get()) {
            return;
        }
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (network.equals(CallRegistry.pocketNetwork(player))) {
                PacketDistributor.sendToPlayer(player, new CallNotice(kind, network));
            }
        }
    }

    public static Optional<DisplayBlockEntity> partnerOf(Level level, DisplayBlockEntity display) {
        GlobalPos pair = display.pair();
        if (pair == null || pair.dimension() != level.dimension() || !level.isLoaded(pair.pos())) {
            return Optional.empty();
        }
        return level.getBlockEntity(pair.pos()) instanceof DisplayBlockEntity other ? Optional.of(other) : Optional.empty();
    }

    /** Where a traveller or an item leaves a sheet: just in front of its face. */
    public static Vec3 frontOf(Level level, MirrorPanels.Panel panel) {
        BlockPos origin = panel.origin();
        BlockPos centre = origin
                .relative(panel.right(), panel.width() / 2)
                .relative(panel.up(), panel.height() / 2);
        Vec3 normal = Vec3.atLowerCornerOf(panel.facing().getNormal());
        return new Vec3(centre.getX() + 0.5D, centre.getY() + 0.05D, centre.getZ() + 0.5D).add(normal.scale(0.9D));
    }

    private static void eject(Level level, DisplayBlockEntity display, ItemStack stack) {
        MirrorPanels.Panel panel = display.panel();
        if (panel == null) {
            BlockPos pos = display.getBlockPos();
            spawn(level, new Vec3(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D), stack);
            return;
        }
        Vec3 front = frontOf(level, panel);
        spawn(level, front, stack);
    }

    private static void spawn(Level level, Vec3 at, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, at.x, at.y, at.z, stack);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.setNoPickUpDelay();
        level.addFreshEntity(entity);
    }

    private MirrorTransport() {
    }
}
