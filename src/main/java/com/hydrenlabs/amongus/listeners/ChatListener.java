package com.hydrenlabs.amongus.listeners;

import com.hydrenlabs.amongus.MaazMong;
import com.hydrenlabs.amongus.game.GameInstance;
import com.hydrenlabs.amongus.game.GamePlayer;
import com.hydrenlabs.amongus.game.GameState;
import com.hydrenlabs.amongus.util.MessageUtil;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Iterator;

public class ChatListener implements Listener {

    private final MaazMong plugin;

    public ChatListener(MaazMong plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        GameInstance game = plugin.getGameManager().getGameForPlayer(player);
        if (game == null) return;

        GamePlayer gp = game.getGamePlayer(player.getUniqueId());
        if (gp == null) return;

        GameState state = game.getState();

        // Dead players can only talk to other dead players (ghost chat)
        if (!gp.isAlive()) {
            event.setCancelled(true);

            // Relay message only to other dead/spectator players in the game
            String ghostMsg = ChatColor.DARK_GRAY + "[GHOST] " + ChatColor.GRAY + player.getName() + ": " + event.getMessage();
            for (Player online : game.getOnlinePlayers()) {
                GamePlayer ogp = game.getGamePlayer(online.getUniqueId());
                if (ogp != null && !ogp.isAlive()) {
                    online.sendMessage(ghostMsg);
                }
            }
            // Also send back to sender so they see their own message
            player.sendMessage(ghostMsg);
            return;
        }

        // During voting phase, suppress chat (players should use the GUI)
        if (state == GameState.VOTING) {
            event.setCancelled(true);
            MessageUtil.send(player, "&cChat is locked during voting. Use the voting menu.");
            return;
        }

        // During IN_GAME (outside meetings), restrict to game-internal chat only
        if (state == GameState.IN_GAME) {
            event.setCancelled(true);
            String gameMsg = ChatColor.WHITE + player.getName() + ": " + event.getMessage();
            for (Player p : game.getOnlinePlayers()) {
                GamePlayer pgp = game.getGamePlayer(p.getUniqueId());
                if (pgp != null && pgp.isAlive()) {
                    p.sendMessage(gameMsg);
                }
            }
            return;
        }

        // During MEETING state — allow alive players to chat freely in game channel
        if (state == GameState.MEETING) {
            event.setCancelled(true);
            String meetMsg = ChatColor.YELLOW + "[MEETING] " + ChatColor.WHITE + player.getName() + ": " + event.getMessage();
            for (Player p : game.getOnlinePlayers()) {
                p.sendMessage(meetMsg);
            }
            return;
        }

        // WAITING / STARTING — scope chat to game players only
        if (state == GameState.WAITING || state == GameState.STARTING) {
            event.setCancelled(true);
            String lobbyMsg = ChatColor.AQUA + "[LOBBY] " + ChatColor.WHITE + player.getName() + ": " + event.getMessage();
            for (Player p : game.getOnlinePlayers()) {
                p.sendMessage(lobbyMsg);
            }
        }
    }
}
