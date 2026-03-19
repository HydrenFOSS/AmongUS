package com.hydrenlabs.amongus.listeners;

import com.hydrenlabs.amongus.MaazMong;
import com.hydrenlabs.amongus.game.GameInstance;
import com.hydrenlabs.amongus.game.GamePlayer;
import com.hydrenlabs.amongus.game.GameState;
import com.hydrenlabs.amongus.ui.VotingGUI;
import com.hydrenlabs.amongus.vote.VoteManager;
import com.hydrenlabs.amongus.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.UUID;

public class InventoryListener implements Listener {

    private final MaazMong plugin;

    public InventoryListener(MaazMong plugin) {
        this.plugin = plugin;
    }

    /**
     * Handle clicks inside the voting GUI.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();

        String title = ChatColor.stripColor(event.getView().getTitle());
        String guiTitle = ChatColor.stripColor(VotingGUI.GUI_TITLE_PREFIX + "Choose wisely");

        if (!title.equals(guiTitle)) return;

        // Cancel ALL clicks inside this GUI to prevent item movement
        event.setCancelled(true);

        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        GameInstance game = plugin.getGameManager().getGameForPlayer(player);
        if (game == null || game.getState() != GameState.VOTING) return;

        GamePlayer voterGp = game.getGamePlayer(player.getUniqueId());
        if (voterGp == null || !voterGp.isAlive()) return;

        if (voterGp.hasVoted()) {
            MessageUtil.send(player, "&cYou have already voted!");
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        UUID targetUuid;

        if (clicked.getType() == Material.BARRIER) {
            // Skip vote
            targetUuid = VoteManager.SKIP_UUID;
        } else if (clicked.getType() == Material.PLAYER_HEAD) {
            // Get target from skull meta
            SkullMeta skullMeta = (SkullMeta) meta;
            if (skullMeta.getOwningPlayer() == null) return;

            targetUuid = skullMeta.getOwningPlayer().getUniqueId();

            // Validate the target is in the game and alive
            GamePlayer targetGp = game.getGamePlayer(targetUuid);
            if (targetGp == null || !targetGp.isAlive()) {
                MessageUtil.send(player, "&cThat player cannot be voted.");
                return;
            }

            // Self-vote check
            if (!game.isAllowSelfVote() && targetUuid.equals(player.getUniqueId())) {
                MessageUtil.send(player, "&cYou cannot vote for yourself.");
                return;
            }
        } else {
            return;
        }

        boolean cast = game.castVote(player.getUniqueId(), targetUuid);
        if (cast) {
            String targetName = targetUuid.equals(VoteManager.SKIP_UUID) ? "Skip" :
                    (game.getGamePlayer(targetUuid) != null ? game.getGamePlayer(targetUuid).getName() : "Unknown");
            MessageUtil.send(player, "&aVote cast for &e" + targetName + "&a.");
        } else {
            MessageUtil.send(player, "&cYour vote could not be recorded.");
        }
    }

    /**
     * Prevent dragging items in the voting GUI.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        String title = ChatColor.stripColor(event.getView().getTitle());
        String guiTitle = ChatColor.stripColor(VotingGUI.GUI_TITLE_PREFIX + "Choose wisely");
        if (title.equals(guiTitle)) {
            event.setCancelled(true);
        }
    }

    /**
     * Prevent game players from dropping items during gameplay.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        GameInstance game = plugin.getGameManager().getGameForPlayer(player);
        if (game != null && (game.getState() == GameState.IN_GAME
                || game.getState() == GameState.MEETING
                || game.getState() == GameState.VOTING)) {
            event.setCancelled(true);
        }
    }
}
