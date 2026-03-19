package com.hydrenlabs.amongus.game;

import com.hydrenlabs.amongus.MaazMong;
import com.hydrenlabs.amongus.data.ArenaMap;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Registry for all currently running GameInstances.
 * Also provides helper methods for player-to-game lookups.
 */
public class GameManager {

    private final MaazMong plugin;
    // mapId -> GameInstance
    private final Map<String, GameInstance> activeGames = new HashMap<>();

    public GameManager(MaazMong plugin) {
        this.plugin = plugin;
    }

    /**
     * Creates and registers a new game instance for the given map.
     * Returns null if a game already exists for that map or map isn't configured.
     */
    public GameInstance createGame(ArenaMap arena) {
        if (activeGames.containsKey(arena.getId())) return null;
        if (!arena.isFullyConfigured()) return null;

        GameInstance game = new GameInstance(plugin, arena);
        activeGames.put(arena.getId(), game);
        return game;
    }

    public GameInstance getGame(String mapId) {
        return activeGames.get(mapId);
    }

    public void removeGame(String mapId) {
        activeGames.remove(mapId);
    }

    /**
     * Find which game a player is currently in. Returns null if none.
     */
    public GameInstance getGameForPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        for (GameInstance game : activeGames.values()) {
            if (game.hasPlayer(uuid)) return game;
        }
        return null;
    }

    public boolean isPlayerInGame(Player player) {
        return getGameForPlayer(player) != null;
    }

    public Collection<GameInstance> getAllGames() {
        return Collections.unmodifiableCollection(activeGames.values());
    }

    /**
     * Force-stop all running games. Called on plugin disable.
     */
    public void stopAll() {
        for (GameInstance game : new HashMap<>(activeGames).values()) {
            game.forceStop();
        }
        activeGames.clear();
    }
}
