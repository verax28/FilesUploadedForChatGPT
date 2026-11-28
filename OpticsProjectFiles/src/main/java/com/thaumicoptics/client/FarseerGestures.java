package com.thaumicoptics.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.thaumicoptics.network.FarseerGesture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Reads the Ctrl / Shift modifiers on the client and reports a farseer gesture to the server.
 *
 * <p>Ctrl is used because Thaumaturge already owns sneak-use on the wand. Minecraft repeats the use
 * handler many times a second while the button is held, which would toggle the hologram back and forth
 * and flood the action bar, so a gesture is sent once per button press: the trigger re-arms only after
 * the button has been released.</p>
 */
public final class FarseerGestures {
    private static boolean armed = true;

    /** Re-arms the gesture once the player lets go of the right mouse button. */
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!Minecraft.getInstance().options.keyUse.isDown()) {
            armed = true;
        }
    }

    public static boolean ctrlHeld() {
        long window = Minecraft.getInstance().getWindow().getWindow();
        return InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_CONTROL);
    }

    public static boolean shiftHeld() {
        long window = Minecraft.getInstance().getWindow().getWindow();
        return InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    /** Sends at most one gesture per click, so holding the button does not repeat it. */
    public static void send(BlockPos pos, int action) {
        if (!armed) {
            return;
        }
        armed = false;
        PacketDistributor.sendToServer(new FarseerGesture(pos, action));
    }

    private FarseerGestures() {
    }
}
