package com.hydrenlabs.amongus.util;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.Collection;

public class MessageUtil {

    public static String color(String msg) {
        return ChatColor.translateAlternateColorCodes('&', msg);
    }

    public static void send(Player player, String msg) {
        player.sendMessage(color(msg));
    }

    public static void broadcast(Collection<Player> players, String msg) {
        String colored = color(msg);
        for (Player p : players) {
            p.sendMessage(colored);
        }
    }

    public static void title(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        player.sendTitle(color(title), color(subtitle), fadeIn, stay, fadeOut);
    }

    public static void titleAll(Collection<Player> players, String title, String subtitle) {
        for (Player p : players) {
            title(p, title, subtitle, 10, 60, 20);
        }
    }

    public static void titleAll(Collection<Player> players, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        for (Player p : players) {
            title(p, title, subtitle, fadeIn, stay, fadeOut);
        }
    }

    public static void actionBar(Player player, String msg) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(color(msg)));
    }

    public static void actionBarAll(Collection<Player> players, String msg) {
        for (Player p : players) {
            actionBar(p, msg);
        }
    }

    /**
     * Build a string from config with {placeholder} replacements.
     */
    public static String format(String template, Object... pairs) {
        String result = template;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            result = result.replace("{" + pairs[i] + "}", String.valueOf(pairs[i + 1]));
        }
        return result;
    }
}