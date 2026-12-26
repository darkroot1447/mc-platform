package com.mcplatform.core.listeners;

import com.mcplatform.core.economy.EconomyAPI;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks session playtime in-memory and flushes accumulated minutes to the
 * database every minute (scheduled task) and on quit, rather than writing
 * to SQLite every tick.
 */
public class PlaytimeTracker implements Listener {

    private final EconomyAPI economy;
    private final double startingBalance;
    private final Map<UUID, Long> sessionStart = new HashMap<>();

    public PlaytimeTracker(JavaPlugin plugin, EconomyAPI economy, double startingBalance) {
        this.economy = economy;
        this.startingBalance = startingBalance;
        // Flush playtime for all online players once a minute (1200 ticks).
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::flushAll, 1200L, 1200L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        economy.ensurePlayer(uuid, event.getPlayer().getName());
        sessionStart.put(uuid, System.currentTimeMillis());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        flush(event.getPlayer().getUniqueId());
    }

    private void flushAll() {
        for (UUID uuid : sessionStart.keySet().toArray(new UUID[0])) {
            flush(uuid);
        }
    }

    private void flush(UUID uuid) {
        Long start = sessionStart.get(uuid);
        if (start == null) return;
        long minutes = (System.currentTimeMillis() - start) / 60000L;
        if (minutes > 0) {
            economy.addPlaytimeMinutes(uuid, minutes);
            sessionStart.put(uuid, System.currentTimeMillis());
        }
    }
}
