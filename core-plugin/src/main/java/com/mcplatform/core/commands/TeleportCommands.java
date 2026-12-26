package com.mcplatform.core.commands;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Implements /tp and /spawn. */
public class TeleportCommands implements CommandExecutor {

    private final JavaPlugin plugin;

    public TeleportCommands(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("spawn")) {
            return handleSpawn(player);
        }
        if (command.getName().equalsIgnoreCase("tp")) {
            return handleTp(player, args);
        }
        return false;
    }

    private boolean handleSpawn(Player player) {
        var cfg = plugin.getConfig();
        String worldName = cfg.getString("spawn.world", "world");
        var world = Bukkit.getWorld(worldName);
        if (world == null) {
            player.sendMessage(ChatColor.RED + "Spawn world not found: " + worldName);
            return true;
        }
        Location loc = new Location(world,
                cfg.getDouble("spawn.x", 0.5),
                cfg.getDouble("spawn.y", 65.0),
                cfg.getDouble("spawn.z", 0.5),
                (float) cfg.getDouble("spawn.yaw", 0.0),
                (float) cfg.getDouble("spawn.pitch", 0.0));
        player.teleport(loc);
        player.sendMessage(ChatColor.GREEN + "Teleported to spawn.");
        return true;
    }

    private boolean handleTp(Player player, String[] args) {
        if (args.length < 1) {
            player.sendMessage(ChatColor.RED + "Usage: /tp <player>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Player not found or offline: " + args[0]);
            return true;
        }
        player.teleport(target.getLocation());
        player.sendMessage(ChatColor.GREEN + "Teleported to " + target.getName());
        return true;
    }
}
