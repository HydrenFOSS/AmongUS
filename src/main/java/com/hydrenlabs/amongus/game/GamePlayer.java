package com.hydrenlabs.amongus.game;

import com.hydrenlabs.amongus.role.PlayerRole;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Wraps a Bukkit Player with game-specific state.
 */
public class GamePlayer {

    private final UUID uuid;
    private final String name;
    private PlayerRole role;
    private boolean alive;
    private boolean hasVoted;
    private long killCooldownExpiry; // System.currentTimeMillis() when cooldown expires

    public GamePlayer(Player player) {
        this.uuid = player.getUniqueId();
        this.name = player.getName();
        this.alive = true;
        this.hasVoted = false;
        this.killCooldownExpiry = 0;
    }

    public UUID getUuid() { return uuid; }
    public String getName() { return name; }

    public PlayerRole getRole() { return role; }
    public void setRole(PlayerRole role) { this.role = role; }

    public boolean isAlive() { return alive; }
    public void setAlive(boolean alive) { this.alive = alive; }

    public boolean isImpostor() { return role == PlayerRole.IMPOSTOR; }
    public boolean isCrewmate() { return role == PlayerRole.CREWMATE; }

    public boolean hasVoted() { return hasVoted; }
    public void setHasVoted(boolean hasVoted) { this.hasVoted = hasVoted; }

    public boolean isKillOnCooldown() {
        return System.currentTimeMillis() < killCooldownExpiry;
    }

    public long getRemainingCooldownSeconds() {
        long remaining = killCooldownExpiry - System.currentTimeMillis();
        return Math.max(0, remaining / 1000);
    }

    public void startKillCooldown(int seconds) {
        this.killCooldownExpiry = System.currentTimeMillis() + (seconds * 1000L);
    }

    public void resetVote() {
        this.hasVoted = false;
    }
}
