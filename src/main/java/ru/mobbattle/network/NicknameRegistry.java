package ru.mobbattle.network;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Case-insensitive, persistent nickname ownership independent of online status. */
public final class NicknameRegistry {
    private final Map<UUID, String> byPlayer = new HashMap<>();
    private final Map<String, UUID> ownerByNormalizedName = new HashMap<>();

    public boolean claim(UUID playerId, String nickname) {
        if (playerId == null || nickname == null) return false;
        String clean = nickname.trim();
        if (!clean.matches("[A-Za-z0-9_]{1,5}")) return false;
        String key = normalize(clean);
        UUID owner = ownerByNormalizedName.get(key);
        if (owner != null && !owner.equals(playerId)) return false;

        String previous = byPlayer.put(playerId, clean);
        if (previous != null) {
            String previousKey = normalize(previous);
            if (!previousKey.equals(key)) ownerByNormalizedName.remove(previousKey, playerId);
        }
        ownerByNormalizedName.put(key, playerId);
        return true;
    }

    /** Imports a legacy player-data nickname without stealing an existing reservation. */
    public boolean importLegacy(UUID playerId, String nickname) {
        if (playerId == null || nickname == null || nickname.isBlank()) return true;
        String existing = byPlayer.get(playerId);
        if (existing != null) return normalize(existing).equals(normalize(nickname));
        return claim(playerId, nickname);
    }

    public String get(UUID playerId) { return byPlayer.get(playerId); }

    public Map<UUID, String> snapshot() { return Map.copyOf(byPlayer); }

    public void restore(UUID playerId, String nickname) {
        // Invalid or conflicting legacy entries are ignored rather than corrupting the index.
        claim(playerId, nickname);
    }

    private static String normalize(String nickname) { return nickname.toLowerCase(Locale.ROOT); }
}
