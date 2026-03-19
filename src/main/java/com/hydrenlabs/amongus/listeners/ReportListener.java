package com.hydrenlabs.amongus.listeners;

import com.hydrenlabs.amongus.MaazMong;
import com.hydrenlabs.amongus.game.GameInstance;
import com.hydrenlabs.amongus.game.GamePlayer;
import com.hydrenlabs.amongus.util.ItemUtil;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public class ReportListener implements Listener {

    private final MaazMong plugin;

    public ReportListener(MaazMong plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        // Only right-click actions, main hand only
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!ItemUtil.isReportItem(event.getItem())) return;

        event.setCancelled(true);

        org.bukkit.entity.Player player = event.getPlayer();
        GameInstance game = plugin.getGameManager().getGameForPlayer(player);
        if (game == null) return;

        GamePlayer gp = game.getGamePlayer(player.getUniqueId());
        if (gp == null || !gp.isAlive()) return;

        game.attemptReport(player);
    }
}
