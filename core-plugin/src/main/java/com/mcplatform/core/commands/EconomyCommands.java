package com.mcplatform.core.commands;

import com.mcplatform.core.economy.EconomyAPI;
import org.bukkit.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Implements /balance, /pay and /eco. */
public class EconomyCommands implements CommandExecutor {

    private final EconomyAPI economy;

    public EconomyCommands(EconomyAPI economy) {
        this.economy = economy;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase()) {
            case "balance" -> {
                return handleBalance(sender, args);
            }
            case "pay" -> {
                return handlePay(sender, args);
            }
            case "eco" -> {
                return handleEco(sender, args);
            }
            default -> {
                return false;
            }
        }
    }

    private boolean handleBalance(CommandSender sender, String[] args) {
        UUID target;
        String name;
        if (args.length >= 1) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(args[0]);
            target = op.getUniqueId();
            name = op.getName() != null ? op.getName() : args[0];
        } else if (sender instanceof Player p) {
            target = p.getUniqueId();
            name = p.getName();
        } else {
            sender.sendMessage(ChatColor.RED + "Console must specify a player: /balance <player>");
            return true;
        }
        double balance = economy.getBalance(target);
        sender.sendMessage(ChatColor.GOLD + name + "'s balance: " + ChatColor.GREEN + String.format("%.2f", balance));
        return true;
    }

    private boolean handlePay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use /pay.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /pay <player> <amount>");
            return true;
        }
        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Invalid amount.");
            return true;
        }
        if (amount <= 0) {
            sender.sendMessage(ChatColor.RED + "Amount must be positive.");
            return true;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getUniqueId().equals(player.getUniqueId())) {
            sender.sendMessage(ChatColor.RED + "You cannot pay yourself.");
            return true;
        }
        if (!economy.withdraw(player.getUniqueId(), amount)) {
            sender.sendMessage(ChatColor.RED + "Insufficient balance.");
            return true;
        }
        economy.ensurePlayer(target.getUniqueId(), target.getName() != null ? target.getName() : args[0]);
        economy.deposit(target.getUniqueId(), amount);
        sender.sendMessage(ChatColor.GREEN + "Paid " + String.format("%.2f", amount) + " to " + args[0]);
        if (target.isOnline() && target.getPlayer() != null) {
            target.getPlayer().sendMessage(ChatColor.GREEN + "You received " + String.format("%.2f", amount)
                    + " from " + player.getName());
        }
        return true;
    }

    private boolean handleEco(CommandSender sender, String[] args) {
        if (!sender.hasPermission("mcplatform.admin.eco")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to do this.");
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /eco <give|take|set> <player> <amount>");
            return true;
        }
        String action = args[0].toLowerCase();
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        double amount;
        try {
            amount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Invalid amount.");
            return true;
        }
        economy.ensurePlayer(target.getUniqueId(), target.getName() != null ? target.getName() : args[1]);
        boolean ok;
        ok = switch (action) {
            case "give" -> economy.deposit(target.getUniqueId(), amount);
            case "take" -> economy.withdraw(target.getUniqueId(), amount);
            case "set" -> economy.setBalance(target.getUniqueId(), amount);
            default -> false;
        };
        if (!ok) {
            sender.sendMessage(ChatColor.RED + "Operation failed (unknown action or insufficient funds).");
            return true;
        }
        sender.sendMessage(ChatColor.GREEN + "Done. New balance: "
                + String.format("%.2f", economy.getBalance(target.getUniqueId())));
        return true;
    }
}
