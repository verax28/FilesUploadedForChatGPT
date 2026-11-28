package com.thaumicoptics.client;

import com.thaumicoptics.network.CallNotice;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Which silver networks are ringing for this client. */
public final class ClientCallState {
    private static final Set<UUID> RINGING = new HashSet<>();

    public static void accept(CallNotice notice) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        switch (notice.kind()) {
            case CallNotice.RINGING -> {
                RINGING.add(notice.network());
                minecraft.player.displayClientMessage(Component.translatable("message.thaumicoptics.pocket_ringing"), true);
                minecraft.level.playLocalSound(minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.9F, false);
            }
            case CallNotice.CONNECTED -> {
                RINGING.remove(notice.network());
                minecraft.player.displayClientMessage(Component.translatable("message.thaumicoptics.pocket_open"), true);
            }
            default -> RINGING.remove(notice.network());
        }
    }

    public static boolean isRinging(UUID network) {
        return RINGING.contains(network);
    }

    private ClientCallState() {
    }
}
