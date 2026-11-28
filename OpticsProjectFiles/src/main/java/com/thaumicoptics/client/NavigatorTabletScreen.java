package com.thaumicoptics.client;

import com.thaumicoptics.client.vision.ChannelTextures;
import com.thaumicoptics.registry.ModDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The navigator tablet: a hand-held copy of the farseer table's map. */
public class NavigatorTabletScreen extends Screen {
    private static final int MAP_SIZE = 168;
    private final ModDataComponents.TableBinding binding;

    private NavigatorTabletScreen(ModDataComponents.TableBinding binding) {
        super(Component.translatable("gui.thaumicoptics.navigator"));
        this.binding = binding;
    }

    public static void open(ModDataComponents.TableBinding binding) {
        Minecraft.getInstance().setScreen(new NavigatorTabletScreen(binding));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int x = (this.width - MAP_SIZE) / 2;
        int y = (this.height - MAP_SIZE) / 2;
        ResourceLocation texture = ChannelTextures.tabletMap(binding.table(), binding.radius(), 128);
        graphics.fill(x - 3, y - 3, x + MAP_SIZE + 3, y + MAP_SIZE + 3, 0xFF10131A);
        graphics.fill(x - 2, y - 2, x + MAP_SIZE + 2, y + MAP_SIZE + 2, 0xFF6E7684);
        graphics.blit(texture, x, y, MAP_SIZE, MAP_SIZE, 0.0F, 0.0F, 128, 128, 128, 128);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, y - 18, 0xE8E4D8);
        Component footer = Component.translatable("gui.thaumicoptics.navigator.radius", binding.radius());
        graphics.drawCenteredString(this.font, footer, this.width / 2, y + MAP_SIZE + 8, 0x9AA3B2);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
