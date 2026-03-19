package com.hydrenlabs.amongus.ui;

import com.hydrenlabs.amongus.game.GamePlayer;
import com.hydrenlabs.amongus.vote.VoteManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/**
 * Builds and opens the voting GUI for a player.
 * Shows one head per alive player and a skip button.
 */
public class VotingGUI {

    public static final String GUI_TITLE_PREFIX = ChatColor.DARK_RED + "" + ChatColor.BOLD + "VOTE: ";
    private static final String SKIP_NAME = ChatColor.YELLOW + "Skip Vote";

    /**
     * Opens the voting inventory for a given voter.
     *
     * @param voter    the player receiving the GUI
     * @param alivePlayers all alive GamePlayers (candidates)
     * @param allowSelfVote whether the voter can vote for themselves
     * @param voteManager current vote state
     */
    public static void open(Player voter, List<GamePlayer> alivePlayers, boolean allowSelfVote, VoteManager voteManager) {
        // Calculate inventory size: slots for players + 1 skip button, rounded up to multiple of 9
        int size = Math.min(54, (int) Math.ceil((alivePlayers.size() + 1) / 9.0) * 9);
        if (size < 9) size = 9;

        Inventory inv = Bukkit.createInventory(null, size, GUI_TITLE_PREFIX + "Choose wisely");

        int slot = 0;
        for (GamePlayer gp : alivePlayers) {
            if (!gp.isAlive()) continue;
            if (!allowSelfVote && gp.getUuid().equals(voter.getUniqueId())) continue;

            Player target = Bukkit.getPlayer(gp.getUuid());

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.AQUA + gp.getName());
                if (target != null) meta.setOwningPlayer(target);

                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Click to vote out " + gp.getName());
                if (voteManager.hasVoted(voter.getUniqueId())) {
                    lore.add(ChatColor.RED + "You have already voted.");
                }
                meta.setLore(lore);
                head.setItemMeta(meta);
            }

            if (slot < size) {
                inv.setItem(slot++, head);
            }
        }

        // Skip vote item — always in last slot
        ItemStack skip = new ItemStack(Material.BARRIER);
        ItemMeta skipMeta = skip.getItemMeta();
        if (skipMeta != null) {
            skipMeta.setDisplayName(SKIP_NAME);
            skipMeta.setLore(Collections.singletonList(ChatColor.GRAY + "Skip the vote this round."));
            skip.setItemMeta(skipMeta);
        }
        inv.setItem(size - 1, skip);

        voter.openInventory(inv);
    }
}
