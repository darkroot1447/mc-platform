package com.mcplatform.core.bridge;

import com.mcplatform.core.economy.EconomyAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.StringJoiner;
import java.util.UUID;

/**
 * RCON data bridge.
 *
 * These commands are meant to be invoked over RCON by the panel backend
 * (see core-plugin/README.md for the exact protocol). They always print a
 * single machine-parseable line starting with a well-known prefix so the
 * backend can grep/split the RCON response reliably, instead of parsing
 * normal chat-formatted output.
 *
 * Output formats:
 *   /papi-balance <player>   -> "PLAYER_DATA|<uuid>|<username>|<balance>|<playtime_minutes>"
 *   /papi-online              -> "ONLINE_LIST|<count>|<name1,name2,...>"
 *   /papi-playtime <player>  -> "PLAYTIME|<uuid>|<username>|<playtime_minutes>"
 *
 * On error, a single line "ERROR|<reason>" is printed instead.
 */
public class DataBridgeCommand implements CommandExecutor {

    private final EconomyAPI economy;

    public DataBridgeCommand(EconomyAPI economy) {
        this.economy = economy;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase()) {
            case "papi-balance" -> handleBalance(sender, args);
            case "papi-online" -> handleOnline(sender);
            case "papi-playtime" -> handlePlaytime(sender, args);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void handleBalance(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("ERROR|usage: papi-balance <player>");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        UUID uuid = target.getUniqueId();
        economy.ensurePlayer(uuid, target.getName() != null ? target.getName() : args[0]);
        double balance = economy.getBalance(uuid);
        long playtime = economy.getPlaytimeMinutes(uuid);
        sender.sendMessage("PLAYER_DATA|" + uuid + "|" + args[0] + "|" + balance + "|" + playtime);
    }

    private void handleOnline(CommandSender sender) {
        StringJoiner joiner = new StringJoiner(",");
        for (Player p : Bukkit.getOnlinePlayers()) {
            joiner.add(p.getName());
        }
        sender.sendMessage("ONLINE_LIST|" + Bukkit.getOnlinePlayers().size() + "|" + joiner);
    }

    private void handlePlaytime(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("ERROR|usage: papi-playtime <player>");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        UUID uuid = target.getUniqueId();
        long playtime = economy.getPlaytimeMinutes(uuid);
        sender.sendMessage("PLAYTIME|" + uuid + "|" + args[0] + "|" + playtime);
    }
}
