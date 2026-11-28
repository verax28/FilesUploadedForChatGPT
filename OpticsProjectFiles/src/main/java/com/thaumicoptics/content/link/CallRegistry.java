package com.thaumicoptics.content.link;

import com.thaumicoptics.ThaumicOptics;
import com.thaumicoptics.config.TOConfig;
import com.thaumicoptics.compat.ThaumaturgeCompat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The silver call network: which mirrors belong to a network, who is ringing, and who is talking.
 * The server is the only authority here — clients learn about calls through block updates and notices.
 */
public class CallRegistry extends SavedData {
    private static final String DATA_NAME = "thaumicoptics_calls";
    private static final long SESSION_TIMEOUT = 6000L;
    private static final long CHARGE_INTERVAL = 1200L;

    public static final class Session {
        public final UUID network;
        public final GlobalPos initiator;
        public final Set<GlobalPos> ringing = new HashSet<>();
        public final Set<GlobalPos> talking = new HashSet<>();
        public final Set<UUID> pocketRinging = new HashSet<>();
        public final Set<UUID> voice = new HashSet<>();
        public long startedAt;
        public long lastCharge;

        Session(UUID network, GlobalPos initiator, long now) {
            this.network = network;
            this.initiator = initiator;
            this.startedAt = now;
            this.lastCharge = now;
            this.talking.add(initiator);
        }

        public int participantCount() {
            return talking.size() + voice.size();
        }
    }

    private final Map<UUID, Set<GlobalPos>> members = new HashMap<>();
    private final Map<UUID, Session> sessions = new HashMap<>();

    public static CallRegistry get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CallRegistry::new, CallRegistry::load, null), DATA_NAME);
    }

    public void register(UUID network, GlobalPos mirror) {
        members.computeIfAbsent(network, key -> new HashSet<>()).add(mirror);
        setDirty();
    }

    public void unregister(UUID network, GlobalPos mirror) {
        Set<GlobalPos> set = members.get(network);
        if (set != null && set.remove(mirror)) {
            setDirty();
        }
    }

    public Set<GlobalPos> membersOf(UUID network) {
        return members.getOrDefault(network, Set.of());
    }

    @Nullable
    public Session session(@Nullable UUID network) {
        return network == null ? null : sessions.get(network);
    }

    public Session start(ServerLevel level, UUID network, GlobalPos initiator) {
        Session session = new Session(network, initiator, level.getGameTime());
        for (GlobalPos member : membersOf(network)) {
            if (!member.equals(initiator)) {
                session.ringing.add(member);
            }
        }
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            UUID pocket = pocketNetwork(player);
            if (network.equals(pocket)) {
                session.pocketRinging.add(player.getUUID());
            }
        }
        sessions.put(network, session);
        setDirty();
        return session;
    }

    public boolean answer(ServerLevel level, UUID network, GlobalPos mirror) {
        Session session = session(network);
        if (session == null) {
            return false;
        }
        if (session.talking.contains(mirror)) {
            return true;
        }
        if (session.participantCount() >= TOConfig.CALL_MAX_PARTICIPANTS.get()) {
            return false;
        }
        session.ringing.remove(mirror);
        session.talking.add(mirror);
        setDirty();
        return true;
    }

    public boolean answerPocket(ServerLevel level, UUID network, ServerPlayer player) {
        Session session = session(network);
        if (session == null) {
            return false;
        }
        if (session.participantCount() >= TOConfig.CALL_MAX_PARTICIPANTS.get()) {
            return false;
        }
        session.pocketRinging.remove(player.getUUID());
        session.voice.add(player.getUUID());
        setDirty();
        return true;
    }

    public void hangup(UUID network, GlobalPos mirror) {
        Session session = session(network);
        if (session == null) {
            return;
        }
        session.talking.remove(mirror);
        session.ringing.remove(mirror);
        if (session.talking.isEmpty() && session.voice.isEmpty()) {
            sessions.remove(network);
        }
        setDirty();
    }

    public void hangupPocket(UUID network, UUID player) {
        Session session = session(network);
        if (session == null) {
            return;
        }
        session.voice.remove(player);
        session.pocketRinging.remove(player);
        if (session.talking.isEmpty() && session.voice.isEmpty()) {
            sessions.remove(network);
        }
        setDirty();
    }

    @Nullable
    public static UUID pocketNetwork(ServerPlayer player) {
        for (var stack : player.getInventory().items) {
            if (stack.getItem() instanceof com.thaumicoptics.content.item.CallHandMirrorItem) {
                UUID network = stack.get(com.thaumicoptics.registry.ModDataComponents.CALL_NETWORK.get());
                if (network != null) {
                    return network;
                }
            }
        }
        return null;
    }

    /** Called from the level tick: expires stale calls and charges their vis. */
    public void tick(ServerLevel level) {
        if (sessions.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        List<UUID> expired = new ArrayList<>();
        for (Session session : sessions.values()) {
            if (now - session.startedAt > SESSION_TIMEOUT) {
                expired.add(session.network);
                continue;
            }
            if (now - session.lastCharge >= CHARGE_INTERVAL) {
                session.lastCharge = now;
                double cost = TOConfig.CALL_VIS_PER_MINUTE.get();
                if (session.initiator.dimension() == level.dimension()) {
                    ThaumaturgeCompat.drainVis(level, session.initiator.pos(), cost);
                }
            }
        }
        for (UUID network : expired) {
            sessions.remove(network);
            setDirty();
            ThaumicOptics.LOGGER.debug("Silver call {} faded", network);
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag memberList = new ListTag();
        members.forEach((network, positions) -> positions.forEach(pos -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("network", network);
            writePos(entry, pos);
            memberList.add(entry);
        }));
        tag.put("members", memberList);

        ListTag sessionList = new ListTag();
        for (Session session : sessions.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("network", session.network);
            writePos(entry, session.initiator);
            entry.putLong("startedAt", session.startedAt);
            entry.putLong("lastCharge", session.lastCharge);
            ListTag ring = new ListTag();
            session.ringing.forEach(pos -> {
                CompoundTag p = new CompoundTag();
                writePos(p, pos);
                ring.add(p);
            });
            entry.put("ringing", ring);
            ListTag talk = new ListTag();
            session.talking.forEach(pos -> {
                CompoundTag p = new CompoundTag();
                writePos(p, pos);
                talk.add(p);
            });
            entry.put("talking", talk);
            ListTag voice = new ListTag();
            for (UUID id : session.voice) {
                CompoundTag p = new CompoundTag();
                p.putUUID("id", id);
                voice.add(p);
            }
            entry.put("voice", voice);
            ListTag pockets = new ListTag();
            for (UUID id : session.pocketRinging) {
                CompoundTag p = new CompoundTag();
                p.putUUID("id", id);
                pockets.add(p);
            }
            entry.put("pockets", pockets);
            sessionList.add(entry);
        }
        tag.put("sessions", sessionList);
        return tag;
    }

    public static CallRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        CallRegistry registry = new CallRegistry();
        ListTag memberList = tag.getList("members", Tag.TAG_COMPOUND);
        for (int i = 0; i < memberList.size(); i++) {
            CompoundTag entry = memberList.getCompound(i);
            GlobalPos pos = readPos(entry);
            if (pos != null && entry.hasUUID("network")) {
                registry.members.computeIfAbsent(entry.getUUID("network"), key -> new HashSet<>()).add(pos);
            }
        }
        ListTag sessionList = tag.getList("sessions", Tag.TAG_COMPOUND);
        for (int i = 0; i < sessionList.size(); i++) {
            CompoundTag entry = sessionList.getCompound(i);
            GlobalPos initiator = readPos(entry);
            if (initiator == null || !entry.hasUUID("network")) {
                continue;
            }
            Session session = new Session(entry.getUUID("network"), initiator, entry.getLong("startedAt"));
            session.lastCharge = entry.getLong("lastCharge");
            ListTag ring = entry.getList("ringing", Tag.TAG_COMPOUND);
            for (int j = 0; j < ring.size(); j++) {
                GlobalPos pos = readPos(ring.getCompound(j));
                if (pos != null) {
                    session.ringing.add(pos);
                }
            }
            ListTag talk = entry.getList("talking", Tag.TAG_COMPOUND);
            for (int j = 0; j < talk.size(); j++) {
                GlobalPos pos = readPos(talk.getCompound(j));
                if (pos != null) {
                    session.talking.add(pos);
                }
            }
            ListTag voice = entry.getList("voice", Tag.TAG_COMPOUND);
            for (int j = 0; j < voice.size(); j++) {
                session.voice.add(voice.getCompound(j).getUUID("id"));
            }
            ListTag pockets = entry.getList("pockets", Tag.TAG_COMPOUND);
            for (int j = 0; j < pockets.size(); j++) {
                session.pocketRinging.add(pockets.getCompound(j).getUUID("id"));
            }
            registry.sessions.put(session.network, session);
        }
        return registry;
    }

    private static void writePos(CompoundTag tag, GlobalPos pos) {
        tag.putString("dim", pos.dimension().location().toString());
        tag.putLong("pos", pos.pos().asLong());
    }

    @Nullable
    private static GlobalPos readPos(CompoundTag tag) {
        ResourceLocation dim = ResourceLocation.tryParse(tag.getString("dim"));
        if (dim == null) {
            return null;
        }
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dim);
        return GlobalPos.of(key, BlockPos.of(tag.getLong("pos")));
    }
}
