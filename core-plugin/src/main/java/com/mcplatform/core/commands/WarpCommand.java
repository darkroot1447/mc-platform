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

/** Implements /warp set|list|delete|tp. Warps are server-wide (no owner). */
public class WarpCommand implements CommandExecutor {

    private final Database database;
    private final Logger logger;

    public WarpCommand(Database database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use /warp.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /warp <set|list|delete|tp> [name]");
            return true;
        }
        String sub = args[0].toLowerCase();
        String name = args.length > 1 ? args[1] : null;

        switch (sub) {
            case "set" -> {
                if (!player.hasPermission("mcplatform.warp")) {
                    player.sendMessage(ChatColor.RED + "You do not have permission to set warps.");
                    return true;
                }
                setWarp(player, name != null ? name : "warp");
            }
            case "list" -> listWarps(player);
            case "delete" -> {
                if (!player.hasPermission("mcplatform.warp")) {
                    player.sendMessage(ChatColor.RED + "You do not have permission to delete warps.");
                    return true;
                }
                deleteWarp(player, name);
            }
            case "tp" -> tpWarp(player, name);
            default -> tpWarp(player, sub); // "/warp <name>" shortcut
        }
        return true;
    }

    private void setWarp(Player player, String name) {
        String sql = """
            INSERT INTO warps (name, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(name) DO UPDATE SET world=excluded.world, x=excluded.x, y=excluded.y,
                z=excluded.z, yaw=excluded.yaw, pitch=excluded.pitch;
        """;
        Location loc = player.getLocation();
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, loc.getWorld().getName());
            ps.setDouble(3, loc.getX());
            ps.setDouble(4, loc.getY());
            ps.setDouble(5, loc.getZ());
            ps.setFloat(6, loc.getYaw());
            ps.setFloat(7, loc.getPitch());
            ps.executeUpdate();
            player.sendMessage(ChatColor.GREEN + "Warp '" + name + "' set.");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "setWarp failed", e);
        }
    }

    private void listWarps(Player player) {
        List<String> names = new ArrayList<>();
        try (PreparedStatement ps = database.getConnection().prepareStatement("SELECT name FROM warps ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "listWarps failed", e);
        }
        player.sendMessage(ChatColor.GOLD + "Warps: " + ChatColor.WHITE
                + (names.isEmpty() ? "(none)" : String.join(", ", names)));
    }

    private void deleteWarp(Player player, String name) {
        if (name == null) {
            player.sendMessage(ChatColor.RED + "Usage: /warp delete <name>");
            return;
        }
        try (PreparedStatement ps = database.getConnection().prepareStatement("DELETE FROM warps WHERE name = ?")) {
            ps.setString(1, name);
            int rows = ps.executeUpdate();
            player.sendMessage(rows > 0
                    ? ChatColor.GREEN + "Warp '" + name + "' deleted."
                    : ChatColor.RED + "No such warp: " + name);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "deleteWarp failed", e);
        }
    }

    private void tpWarp(Player player, String name) {
        if (name == null) {
            player.sendMessage(ChatColor.RED + "Usage: /warp tp <name>");
            return;
        }
        String sql = "SELECT world, x, y, z, yaw, pitch FROM warps WHERE name = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    player.sendMessage(ChatColor.RED + "No such warp: " + name);
                    return;
                }
                World world = player.getServer().getWorld(rs.getString("world"));
                if (world == null) {
                    player.sendMessage(ChatColor.RED + "Warp world is not loaded.");
                    return;
                }
                Location loc = new Location(world, rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"),
                        rs.getFloat("yaw"), rs.getFloat("pitch"));
                player.teleport(loc);
                player.sendMessage(ChatColor.GREEN + "Teleported to warp '" + name + "'.");
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "tpWarp failed", e);
        }
    }
}
