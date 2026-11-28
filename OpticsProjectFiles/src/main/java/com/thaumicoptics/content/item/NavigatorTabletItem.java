package com.thaumicoptics.content.item;

import com.thaumicoptics.content.block.FarseerTableBlock;
import com.thaumicoptics.content.blockentity.FarseerTableBlockEntity;
import com.thaumicoptics.registry.ModDataComponents;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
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
 * The navigator tablet: a hand mirror bound to a farseer table. It shows the same picture once a
 * second, so a captain can leave the bridge without losing the horizon.
 */
public class NavigatorTabletItem extends Item {
    public NavigatorTabletItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof FarseerTableBlock)
                || !(level.getBlockEntity(pos) instanceof FarseerTableBlockEntity table)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        context.getItemInHand().set(ModDataComponents.TABLE_BINDING.get(),
                new ModDataComponents.TableBinding(GlobalPos.of(level.dimension(), pos), table.radius(), table.hologram()));
        player.displayClientMessage(Component.translatable("message.thaumicoptics.tablet_bound"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ModDataComponents.TableBinding binding = stack.get(ModDataComponents.TABLE_BINDING.get());
        if (binding == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.thaumicoptics.tablet_unbound"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) {
            com.thaumicoptics.client.NavigatorTabletScreen.open(binding);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ModDataComponents.TableBinding binding = stack.get(ModDataComponents.TABLE_BINDING.get());
        if (binding == null) {
            tooltip.add(Component.translatable("tooltip.thaumicoptics.tablet.unbound"));
        } else {
            tooltip.add(Component.translatable("tooltip.thaumicoptics.tablet.bound", binding.radius()));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
