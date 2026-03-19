package com.hydrenlabs.amongus.game;

import org.bukkit.Location;

import java.util.UUID;

/**
 * Represents a dead body left on the ground after a kill.
 */
public class DeadBody {

    private final UUID victimUuid;
    private final String victimName;
    private final Location location;
    private boolean reported;

    public DeadBody(UUID victimUuid, String victimName, Location location) {
        this.victimUuid = victimUuid;
        this.victimName = victimName;
        this.location = location.clone();
        this.reported = false;
    }

    public UUID getVictimUuid() { return victimUuid; }
    public String getVictimName() { return victimName; }
    public Location getLocation() { return location; }

    public boolean isReported() { return reported; }
    public void setReported(boolean reported) { this.reported = reported; }
}
