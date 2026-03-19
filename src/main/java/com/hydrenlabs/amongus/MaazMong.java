package com.hydrenlabs.amongus;

import com.hydrenlabs.amongus.commands.MongCommand;
import com.hydrenlabs.amongus.data.MapDataManager;
import com.hydrenlabs.amongus.game.GameManager;
import com.hydrenlabs.amongus.listeners.*;
import org.bukkit.plugin.java.JavaPlugin;

public class MaazMong extends JavaPlugin {

    private static MaazMong instance;
    private MapDataManager mapDataManager;
    private GameManager gameManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        // Init managers
        this.mapDataManager = new MapDataManager(this);
        this.mapDataManager.loadAll();

        this.gameManager = new GameManager(this);

        // Register command
        MongCommand mongCommand = new MongCommand(this);
        getCommand("mong").setExecutor(mongCommand);
        getCommand("mong").setTabCompleter(mongCommand);

        // Register listeners
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new KillListener(this), this);
        getServer().getPluginManager().registerEvents(new InventoryListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(new ReportListener(this), this);

        getLogger().info("maazmong enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (gameManager != null) {
            gameManager.stopAll();
        }
        getLogger().info("maazmong disabled.");
    }

    public static MaazMong getInstance() {
        return instance;
    }

    public MapDataManager getMapDataManager() {
        return mapDataManager;
    }

    public GameManager getGameManager() {
        return gameManager;
    }
}
