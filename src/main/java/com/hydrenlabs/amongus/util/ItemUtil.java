package com.hydrenlabs.amongus.util;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class ItemUtil {

    /**
     * Creates the impostor kill sword: Netherite Sword with Sharpness 255.
     */
    public static ItemStack buildKillSword() {
        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = sword.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.RED + "" + ChatColor.BOLD + "Kill");
            meta.addEnchant(Enchantment.SHARPNESS, 255, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
            meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Right-click a player to eliminate them.",
                ChatColor.DARK_GRAY + "You are an Impostor."
            ));
            sword.setItemMeta(meta);
        }
        return sword;
    }

    /**
     * Creates the "Report Body" item given to all crewmates.
     */
    public static ItemStack buildReportItem() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.YELLOW + "" + ChatColor.BOLD + "Report Body");
            meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Right-click near a dead body to report it.",
                ChatColor.DARK_GRAY + "This will start a meeting."
            ));
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Check if an item is the kill sword by display name.
     */
    public static boolean isKillSword(ItemStack item) {
        if (item == null || item.getType() != Material.NETHERITE_SWORD) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasDisplayName()
            && meta.getDisplayName().contains("Kill");
    }

    /**
     * Check if an item is the report item by display name.
     */
    public static boolean isReportItem(ItemStack item) {
        if (item == null || item.getType() != Material.PAPER) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasDisplayName()
            && meta.getDisplayName().contains("Report Body");
    }
}
