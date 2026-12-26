package com.mcplatform.core.commands;

import com.mcplatform.core.permissions.PermissionManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

/** Implements /setgroup <player> <group>. */
public class PermissionCommand implements CommandExecutor {

    private final PermissionManager permissionManager;

    public PermissionCommand(PermissionManager permissionManager) {
        this.permissionManager = permissionManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("mcplatform.admin.permissions")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to do this.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /setgroup <player> <admin|mod|vip|player>");
            return true;
        }
        if (!PermissionManager.isValidGroup(args[1])) {
            sender.sendMessage(ChatColor.RED + "Invalid group. Valid groups: admin, mod, vip, player");
            return true;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (permissionManager.setGroup(target.getUniqueId(), args[1].toLowerCase())) {
            sender.sendMessage(ChatColor.GREEN + args[0] + " is now in group '" + args[1].toLowerCase() + "'.");
        } else {
            sender.sendMessage(ChatColor.RED + "Failed to update group.");
        }
        return true;
    }
}
