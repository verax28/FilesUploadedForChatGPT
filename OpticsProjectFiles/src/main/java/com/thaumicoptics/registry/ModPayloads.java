package com.thaumicoptics.registry;

import com.thaumicoptics.content.blockentity.FarseerTableBlockEntity;
import com.thaumicoptics.network.CallNotice;
import com.thaumicoptics.network.FarseerGesture;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Network registration: the silver call notice (server → client) and farseer gestures (client → server). */
public final class ModPayloads {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(CallNotice.TYPE, CallNotice.CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.thaumicoptics.client.ClientCallState.accept(payload)));
        registrar.playToServer(FarseerGesture.TYPE, FarseerGesture.CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> handleGesture(payload, (ServerPlayer) context.player())));
    }

    /** Alt gestures bypass the block's own use handler (Alt never reaches the server), so they land here. */
    private static void handleGesture(FarseerGesture gesture, ServerPlayer player) {
        if (!(player.level().getBlockEntity(gesture.pos()) instanceof FarseerTableBlockEntity table)) {
            return;
        }
        if (player.distanceToSqr(Vec3.atCenterOf(gesture.pos())) > 64.0D) {
            return;
        }
        if (gesture.action() == FarseerGesture.HOLOGRAM) {
            boolean holo = table.leaderTable().toggleHologram();
            // Ctrl is the sneak key here, so a gesture click is always a sneak-click; the pillar itself shows
            // the mode, and echoing it would only repeat what the player already sees.
            if (!player.isShiftKeyDown()) {
                player.displayClientMessage(Component.translatable(holo
                        ? "message.thaumicoptics.hologram" : "message.thaumicoptics.map"), true);
            }
            return;
        }
        if (table.inCluster()) {
            table.leaveCluster();
            player.displayClientMessage(Component.translatable("message.thaumicoptics.table_left"), true);
            return;
        }
        FarseerTableBlockEntity neighbour = FarseerTableBlockEntity.nearestTable(
                player.level(), table.blockPos(), 16);
        if (neighbour == null) {
            player.displayClientMessage(Component.translatable("message.thaumicoptics.table_alone"), true);
            return;
        }
        neighbour.leaderTable().joinTable(table);
        player.displayClientMessage(Component.translatable("message.thaumicoptics.table_joined"), true);
    }

    private ModPayloads() {
    }
}
