package com.mcplatform.core;

import com.mcplatform.core.bridge.DataBridgeCommand;
import com.mcplatform.core.commands.EconomyCommands;
import com.mcplatform.core.commands.HomeCommand;
import com.mcplatform.core.commands.PermissionCommand;
import com.mcplatform.core.commands.TeleportCommands;
import com.mcplatform.core.commands.WarpCommand;
import com.mcplatform.core.db.Database;
import com.mcplatform.core.economy.EconomyAPI;
import com.mcplatform.core.listeners.PlaytimeTracker;
import com.mcplatform.core.permissions.PermissionManager;
import org.bukkit.plugin.java.JavaPlugin;

/** Entry point for the MCPlatformCore plugin. */
public class MCPlatformCore extends JavaPlugin {

    private Database database;
    private EconomyAPI economyAPI;
    private PermissionManager permissionManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        String dbFile = getConfig().getString("database.file", "plugins/MCPlatformCore/data.db");
        database = new Database(this, dbFile);
        database.connect();

        double startingBalance = getConfig().getDouble("economy.starting-balance", 100.0);
        economyAPI = new EconomyAPI(database, getLogger(), startingBalance);
        permissionManager = new PermissionManager(database, getLogger());

        registerCommands();
        getServer().getPluginManager().registerEvents(
                new PlaytimeTracker(this, economyAPI, startingBalance), this);

        getLogger().info("MCPlatformCore enabled. Economy + permissions + RCON bridge ready.");
    }

    @Override
    public void onDisable() {
        if (database != null) {
            database.close();
        }
        getLogger().info("MCPlatformCore disabled.");
    }

    private void registerCommands() {
        EconomyCommands economyCommands = new EconomyCommands(economyAPI);
        getCommand("balance").setExecutor(economyCommands);
        getCommand("pay").setExecutor(economyCommands);
        getCommand("eco").setExecutor(economyCommands);

        TeleportCommands teleportCommands = new TeleportCommands(this);
        getCommand("tp").setExecutor(teleportCommands);
        getCommand("spawn").setExecutor(teleportCommands);

        getCommand("home").setExecutor(new HomeCommand(database, getLogger()));
        getCommand("warp").setExecutor(new WarpCommand(database, getLogger()));
        getCommand("setgroup").setExecutor(new PermissionCommand(permissionManager));

        DataBridgeCommand bridge = new DataBridgeCommand(economyAPI);
        getCommand("papi-balance").setExecutor(bridge);
        getCommand("papi-online").setExecutor(bridge);
        getCommand("papi-playtime").setExecutor(bridge);
    }

    public EconomyAPI getEconomyAPI() {
        return economyAPI;
    }

    public PermissionManager getPermissionManager() {
        return permissionManager;
    }

    public Database getDatabase() {
        return database;
    }
}
