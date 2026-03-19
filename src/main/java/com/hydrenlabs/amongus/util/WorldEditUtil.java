package com.hydrenlabs.amongus.util;

import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.session.SessionManager;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Utility for retrieving a player's WorldEdit selection as Bukkit Locations.
 * Returns null if selection is invalid or missing.
 */
public class WorldEditUtil {

    /**
     * Get the minimum corner of the player's current selection.
     * Returns null if no valid selection exists.
     */
    public static Location getMin(Player player) {
        return getCorner(player, true);
    }

    /**
     * Get the maximum corner of the player's current selection.
     * Returns null if no valid selection exists.
     */
    public static Location getMax(Player player) {
        return getCorner(player, false);
    }

    private static Location getCorner(Player player, boolean min) {
        try {
            com.sk89q.worldedit.entity.Player wePlayer = BukkitAdapter.adapt(player);
            SessionManager sessionManager = WorldEdit.getInstance().getSessionManager();
            LocalSession session = sessionManager.get(wePlayer);

            if (session == null) return null;

            com.sk89q.worldedit.world.World weWorld = BukkitAdapter.adapt(player.getWorld());
            Region region = session.getSelection(weWorld);

            if (region == null) return null;

            BlockVector3 vec = min ? region.getMinimumPoint() : region.getMaximumPoint();
            World world = player.getWorld();
            return new Location(world, vec.getX(), vec.getY(), vec.getZ());
        } catch (Exception e) {
            // No selection, incomplete selection, or WorldEdit not available
            return null;
        }
    }

    /**
     * Returns true if the player has a complete (both positions set) selection.
     */
    public static boolean hasSelection(Player player) {
        return getMin(player) != null && getMax(player) != null;
    }
}
