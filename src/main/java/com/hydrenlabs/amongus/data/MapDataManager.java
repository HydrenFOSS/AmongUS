package com.hydrenlabs.amongus.data;

import com.hydrenlabs.amongus.MaazMong;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * Loads and saves ArenaMap objects to maps.yml in the plugin data folder.
 */
public class MapDataManager {

    private final MaazMong plugin;
    private final File mapsFile;
    private final Map<String, ArenaMap> maps = new HashMap<>();

    public MapDataManager(MaazMong plugin) {
        this.plugin = plugin;
        this.mapsFile = new File(plugin.getDataFolder(), "maps.yml");
    }

    public void loadAll() {
        if (!mapsFile.exists()) return;

        FileConfiguration config = YamlConfiguration.loadConfiguration(mapsFile);
        if (!config.isConfigurationSection("maps")) return;

        for (String id : config.getConfigurationSection("maps").getKeys(false)) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> raw = (Map<String, Object>) config.get("maps." + id);
                if (raw != null) {
                    ArenaMap arena = ArenaMap.deserialize(raw);
                    maps.put(arena.getId(), arena);
                    plugin.getLogger().info("Loaded map: " + arena.getId());
                }
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Failed to load map with id: " + id, e);
            }
        }
    }

    public void saveAll() {
        FileConfiguration config = new YamlConfiguration();
        for (ArenaMap arena : maps.values()) {
            config.set("maps." + arena.getId(), arena.serialize());
        }
        try {
            config.save(mapsFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save maps.yml", e);
        }
    }

    public void saveMap(ArenaMap arena) {
        maps.put(arena.getId(), arena);
        saveAll();
    }

    public ArenaMap getMap(String id) {
        return maps.get(id);
    }

    public boolean hasMap(String id) {
        return maps.containsKey(id);
    }

    public Collection<ArenaMap> getAllMaps() {
        return maps.values();
    }
}
