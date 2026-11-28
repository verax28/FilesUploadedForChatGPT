package com.thaumicoptics.content.item;

import com.thaumicoptics.content.blockentity.DisplayBlockEntity;
import com.thaumicoptics.content.link.CallRegistry;
import com.thaumicoptics.registry.ModDataComponents;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The call hand mirror: a member of a silver network small enough to live in a pocket. It trembles
 * when its network rings and, with a right click, opens the line from anywhere.
 */
public class CallHandMirrorItem extends Item {
    public CallHandMirrorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof DisplayBlockEntity display) || !display.isCallMirror()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        UUID network = display.network();
        if (network == null) {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        stack.set(ModDataComponents.CALL_NETWORK.get(), network);
        if (level instanceof ServerLevel serverLevel) {
            CallRegistry.get(serverLevel).register(network, net.minecraft.core.GlobalPos.of(
                    level.dimension(), display.getBlockPos()));
        }
        player.displayClientMessage(Component.translatable("message.thaumicoptics.mirror_joined"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        UUID network = stack.get(ModDataComponents.CALL_NETWORK.get());
        if (network == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.mirror_unbound"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(stack);
        }
        CallRegistry registry = CallRegistry.get(serverLevel);
        if (registry.answerPocket(serverLevel, network, serverPlayer)) {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.answered"), true);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
        } else {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.no_call"), true);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        UUID network = stack.get(ModDataComponents.CALL_NETWORK.get());
        return network != null && com.thaumicoptics.client.ClientCallState.isRinging(network);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        UUID network = stack.get(ModDataComponents.CALL_NETWORK.get());
        if (network == null) {
            tooltip.add(Component.translatable("tooltip.thaumicoptics.hand_mirror.unbound"));
        } else {
            tooltip.add(Component.translatable("tooltip.thaumicoptics.hand_mirror.bound"));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Nullable
    public static UUID networkOf(ItemStack stack) {
        return stack.get(ModDataComponents.CALL_NETWORK.get());
    }
}
