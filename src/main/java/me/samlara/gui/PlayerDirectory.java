package me.samlara.gui;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerDirectory {
    private static final ConcurrentHashMap<String, PlayerEntry> PLAYERS = new ConcurrentHashMap<>();

    private PlayerDirectory() {
    }

    public static void add(PlayerRef playerRef) {
        if (playerRef == null) {
            return;
        }
        String id = playerRef.getUuid().toString();
        String name = playerRef.getUsername();
        if (name.isBlank()) {
            name = "";
        }
        PLAYERS.put(id, new PlayerEntry(id, name, playerRef));
    }

    public static void remove(PlayerRef playerRef) {
        if (playerRef == null) {
            return;
        }
        PLAYERS.remove(playerRef.getUuid().toString());
    }

    public static void ensurePresent(PlayerRef playerRef) {
        if (playerRef == null) {
            return;
        }
        String id = playerRef.getUuid().toString();
        PLAYERS.computeIfAbsent(id, key -> {
            String name = playerRef.getUsername();
            if (name.isBlank()) {
                name = "";
            }
            return new PlayerEntry(key, name, playerRef);
        });
    }

    public static PlayerEntry getById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return PLAYERS.get(id);
    }

    public static List<PlayerEntry> snapshot() {
        List<PlayerEntry> players = new ArrayList<>(PLAYERS.values());
        players.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        return players;
    }

    public static final class PlayerEntry {
        final String id;
        final String name;
        final PlayerRef playerRef;

        private PlayerEntry(String id, String name, PlayerRef playerRef) {
            this.id = id;
            this.name = name == null ? "" : name;
            this.playerRef = playerRef;
        }
    }
}
