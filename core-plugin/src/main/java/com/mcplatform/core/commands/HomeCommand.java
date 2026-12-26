package com.mcplatform.core.commands;

import com.mcplatform.core.db.Database;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Implements /home set|list|delete|go. */
public class HomeCommand implements CommandExecutor {

    private final Database database;
    private final Logger logger;

    public HomeCommand(Database database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use /home.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /home <set|list|delete|go> [name]");
            return true;
        }
        String sub = args[0].toLowerCase();
        String name = args.length > 1 ? args[1] : "home";

        switch (sub) {
            case "set" -> setHome(player, name);
            case "list" -> listHomes(player);
            case "delete" -> deleteHome(player, name);
            case "go" -> goHome(player, name);
            default -> {
                // Treat bare "/home <name>" as "/home go <name>"
                goHome(player, sub);
            }
        }
        return true;
    }

    private void setHome(Player player, String name) {
        String sql = """
            INSERT INTO homes (uuid, name, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(uuid, name) DO UPDATE SET world=excluded.world, x=excluded.x, y=excluded.y,
                z=excluded.z, yaw=excluded.yaw, pitch=excluded.pitch;
        """;
        Location loc = player.getLocation();
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, player.getUniqueId().toString());
            ps.setString(2, name);
            ps.setString(3, loc.getWorld().getName());
            ps.setDouble(4, loc.getX());
            ps.setDouble(5, loc.getY());
            ps.setDouble(6, loc.getZ());
            ps.setFloat(7, loc.getYaw());
            ps.setFloat(8, loc.getPitch());
            ps.executeUpdate();
            player.sendMessage(ChatColor.GREEN + "Home '" + name + "' set.");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "setHome failed", e);
            player.sendMessage(ChatColor.RED + "Failed to save home.");
        }
    }

    private void listHomes(Player player) {
        String sql = "SELECT name FROM homes WHERE uuid = ? ORDER BY name";
        List<String> names = new ArrayList<>();
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, player.getUniqueId().toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    names.add(rs.getString("name"));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "listHomes failed", e);
        }
        if (names.isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "You have no homes set.");
        } else {
            player.sendMessage(ChatColor.GOLD + "Your homes: " + ChatColor.WHITE + String.join(", ", names));
        }
    }

    private void deleteHome(Player player, String name) {
        String sql = "DELETE FROM homes WHERE uuid = ? AND name = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, player.getUniqueId().toString());
            ps.setString(2, name);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                player.sendMessage(ChatColor.GREEN + "Home '" + name + "' deleted.");
            } else {
                player.sendMessage(ChatColor.RED + "No such home: " + name);
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "deleteHome failed", e);
        }
    }

    private void goHome(Player player, String name) {
        String sql = "SELECT world, x, y, z, yaw, pitch FROM homes WHERE uuid = ? AND name = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, player.getUniqueId().toString());
            ps.setString(2, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    player.sendMessage(ChatColor.RED + "No such home: " + name);
                    return;
                }
                World world = player.getServer().getWorld(rs.getString("world"));
                if (world == null) {
                    player.sendMessage(ChatColor.RED + "Home world is not loaded.");
                    return;
                }
                Location loc = new Location(world, rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"),
                        rs.getFloat("yaw"), rs.getFloat("pitch"));
                player.teleport(loc);
                player.sendMessage(ChatColor.GREEN + "Teleported to home '" + name + "'.");
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "goHome failed", e);
        }
    }
}
