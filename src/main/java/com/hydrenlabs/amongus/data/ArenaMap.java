package com.hydrenlabs.amongus.data;

import org.bukkit.Location;
import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds all persistent data for a configured Among Us map.
 */
public class ArenaMap implements ConfigurationSerializable {

    private final String id;
    private String name;
    private int maxPlayers;
    private int minPlayers;

    // WorldEdit region corners for the main map
    private Location regionMin;
    private Location regionMax;

    // WorldEdit region corners for the voting arena
    private Location votingMin;
    private Location votingMax;

    // Ordered list of voting seat positions (one per player slot)
    private final List<Location> userPlaces = new ArrayList<>();

    // Setup state flags
    private boolean votingArenaSelected = false;

    public ArenaMap(String id, String name, int maxPlayers, int minPlayers) {
        this.id = id;
        this.name = name;
        this.maxPlayers = maxPlayers;
        this.minPlayers = minPlayers;
    }

    // ---- Serialization ----

    @Override
    public Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("name", name);
        map.put("maxPlayers", maxPlayers);
        map.put("minPlayers", minPlayers);
        map.put("votingArenaSelected", votingArenaSelected);

        if (regionMin != null) map.put("regionMin", regionMin);
        if (regionMax != null) map.put("regionMax", regionMax);
        if (votingMin != null) map.put("votingMin", votingMin);
        if (votingMax != null) map.put("votingMax", votingMax);

        List<Map<String, Object>> places = new ArrayList<>();
        for (Location loc : userPlaces) {
            places.add(serializeLocation(loc));
        }
        map.put("userPlaces", places);

        return map;
    }

    @SuppressWarnings("unchecked")
    public static ArenaMap deserialize(Map<String, Object> map) {
        String id = (String) map.get("id");
        String name = (String) map.get("name");
        int maxPlayers = (int) map.get("maxPlayers");
        int minPlayers = (int) map.get("minPlayers");

        ArenaMap arena = new ArenaMap(id, name, maxPlayers, minPlayers);
        arena.votingArenaSelected = (boolean) map.getOrDefault("votingArenaSelected", false);

        if (map.containsKey("regionMin")) arena.regionMin = (Location) map.get("regionMin");
        if (map.containsKey("regionMax")) arena.regionMax = (Location) map.get("regionMax");
        if (map.containsKey("votingMin")) arena.votingMin = (Location) map.get("votingMin");
        if (map.containsKey("votingMax")) arena.votingMax = (Location) map.get("votingMax");

        if (map.containsKey("userPlaces")) {
            List<Map<String, Object>> placeData = (List<Map<String, Object>>) map.get("userPlaces");
            for (Map<String, Object> locMap : placeData) {
                arena.userPlaces.add(deserializeLocation(locMap));
            }
        }

        return arena;
    }

    private Map<String, Object> serializeLocation(Location loc) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("world", loc.getWorld().getName());
        m.put("x", loc.getX());
        m.put("y", loc.getY());
        m.put("z", loc.getZ());
        m.put("yaw", (double) loc.getYaw());
        m.put("pitch", (double) loc.getPitch());
        return m;
    }

    private static Location deserializeLocation(Map<String, Object> m) {
        String worldName = (String) m.get("world");
        org.bukkit.World world = org.bukkit.Bukkit.getWorld(worldName);
        double x = ((Number) m.get("x")).doubleValue();
        double y = ((Number) m.get("y")).doubleValue();
        double z = ((Number) m.get("z")).doubleValue();
        float yaw = ((Number) m.get("yaw")).floatValue();
        float pitch = ((Number) m.get("pitch")).floatValue();
        return new Location(world, x, y, z, yaw, pitch);
    }

    // ---- Getters / Setters ----

    public String getId() { return id; }
    public String getName() { return name; }
    public int getMaxPlayers() { return maxPlayers; }
    public int getMinPlayers() { return minPlayers; }

    public Location getRegionMin() { return regionMin; }
    public void setRegionMin(Location regionMin) { this.regionMin = regionMin; }

    public Location getRegionMax() { return regionMax; }
    public void setRegionMax(Location regionMax) { this.regionMax = regionMax; }

    public Location getVotingMin() { return votingMin; }
    public void setVotingMin(Location votingMin) { this.votingMin = votingMin; }

    public Location getVotingMax() { return votingMax; }
    public void setVotingMax(Location votingMax) { this.votingMax = votingMax; }

    public List<Location> getUserPlaces() { return userPlaces; }
    public void addUserPlace(Location loc) { userPlaces.add(loc); }
    public void clearUserPlaces() { userPlaces.clear(); }

    public boolean isVotingArenaSelected() { return votingArenaSelected; }
    public void setVotingArenaSelected(boolean votingArenaSelected) { this.votingArenaSelected = votingArenaSelected; }

    public boolean isFullyConfigured() {
        return votingArenaSelected && userPlaces.size() >= maxPlayers;
    }
}
