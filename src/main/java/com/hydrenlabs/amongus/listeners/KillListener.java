package com.hydrenlabs.amongus.listeners;

import com.hydrenlabs.amongus.MaazMong;
import com.hydrenlabs.amongus.game.GameInstance;
import com.hydrenlabs.amongus.game.GamePlayer;
import com.hydrenlabs.amongus.game.GameState;
import com.hydrenlabs.amongus.util.ItemUtil;
import com.hydrenlabs.amongus.util.MessageUtil;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public class KillListener implements Listener {

    private final MaazMong plugin;

    public KillListener(MaazMong plugin) {
        this.plugin = plugin;
    }

    /**
     * Intercept right-click on a player entity with the kill sword.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        // Only main hand interactions
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player killer = event.getPlayer();
        Entity target = event.getRightClicked();

        if (!(target instanceof Player)) return;
        if (!ItemUtil.isKillSword(killer.getInventory().getItemInMainHand())) return;

        event.setCancelled(true); // Prevent any default right-click behaviour

        Player victim = (Player) target;

        if (killer.getUniqueId().equals(victim.getUniqueId())) {
            MessageUtil.send(killer, "&cYou cannot kill yourself.");
            return;
        }

        GameInstance game = plugin.getGameManager().getGameForPlayer(killer);
        if (game == null) return;

        if (game.getState() == GameState.MEETING || game.getState() == GameState.VOTING) {
            MessageUtil.send(killer, "&cYou cannot kill during a meeting.");
            return;
        }

        GamePlayer killerGp = game.getGamePlayer(killer.getUniqueId());
        if (killerGp == null || !killerGp.isImpostor()) {
            MessageUtil.send(killer, "&cOnly impostors can kill.");
            return;
        }

        if (!game.hasPlayer(victim.getUniqueId())) {
            MessageUtil.send(killer, "&cThat player is not in your game.");
            return;
        }

        game.attemptKill(killer, victim);
    }

    /**
     * Cancel all normal PvP damage between game players so the sword
     * doesn't deal actual damage through the normal attack system.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof Player)) return;

        Player attacker = (Player) event.getDamager();
        GameInstance game = plugin.getGameManager().getGameForPlayer(attacker);

        if (game != null) {
            // Fully cancel normal damage inside any game state
            event.setCancelled(true);
        }
    }

    /**
     * Prevent spectators (dead players) from interacting with anything.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpectatorInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        GameInstance game = plugin.getGameManager().getGameForPlayer(player);
        if (game == null) return;

        GamePlayer gp = game.getGamePlayer(player.getUniqueId());
        if (gp != null && !gp.isAlive()) {
            event.setCancelled(true);
        }
    }
}
