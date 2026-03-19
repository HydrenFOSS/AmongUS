package com.hydrenlabs.amongus.listeners;

import com.hydrenlabs.amongus.MaazMong;
import com.hydrenlabs.amongus.game.GameInstance;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerKickEvent;

public class PlayerListener implements Listener {

    private final MaazMong plugin;

    public PlayerListener(MaazMong plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent event) {
        GameInstance game = plugin.getGameManager().getGameForPlayer(event.getPlayer());
        if (game != null) {
            game.removePlayer(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onKick(PlayerKickEvent event) {
        GameInstance game = plugin.getGameManager().getGameForPlayer(event.getPlayer());
        if (game != null) {
            game.removePlayer(event.getPlayer());
        }
    }
}
