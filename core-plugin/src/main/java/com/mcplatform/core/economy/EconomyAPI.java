package com.mcplatform.core.economy;

import com.mcplatform.core.db.Database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Internal "Vault-like" economy API.
 *
 * Other plugins/modules inside this codebase (or future external plugins)
 * can depend on this class the same way they would depend on Vault's
 * net.milkbone.vault.economy.Economy interface: getBalance, deposit,
 * withdraw, setBalance. It is intentionally framework-free so it has no
 * external dependency beyond the Database wrapper.
 */
public class EconomyAPI {

    private final Database database;
    private final Logger logger;
    private final double startingBalance;

    public EconomyAPI(Database database, Logger logger, double startingBalance) {
        this.database = database;
        this.logger = logger;
        this.startingBalance = startingBalance;
    }

    /** Ensures a player row exists, creating one with the starting balance if not. */
    public void ensurePlayer(UUID uuid, String username) {
        String sql = """
            INSERT INTO players (uuid, username, balance, playtime_minutes, last_seen, first_join)
            VALUES (?, ?, ?, 0, ?, ?)
            ON CONFLICT(uuid) DO UPDATE SET username = excluded.username, last_seen = excluded.last_seen;
        """;
        long now = System.currentTimeMillis() / 1000L;
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, username);
            ps.setDouble(3, startingBalance);
            ps.setLong(4, now);
            ps.setLong(5, now);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "ensurePlayer failed", e);
        }
    }

    public double getBalance(UUID uuid) {
        String sql = "SELECT balance FROM players WHERE uuid = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("balance");
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "getBalance failed", e);
        }
        return 0.0;
    }

    public boolean has(UUID uuid, double amount) {
        return getBalance(uuid) >= amount;
    }

    public boolean withdraw(UUID uuid, double amount) {
        if (amount < 0 || !has(uuid, amount)) {
            return false;
        }
        return addDelta(uuid, -amount, "withdraw");
    }

    public boolean deposit(UUID uuid, double amount) {
        if (amount < 0) {
            return false;
        }
        return addDelta(uuid, amount, "deposit");
    }

    public boolean setBalance(UUID uuid, double amount) {
        String sql = "UPDATE players SET balance = ? WHERE uuid = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setDouble(1, amount);
            ps.setString(2, uuid.toString());
            int rows = ps.executeUpdate();
            logDelta(uuid, amount, "set");
            return rows > 0;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "setBalance failed", e);
            return false;
        }
    }

    private boolean addDelta(UUID uuid, double delta, String reason) {
        String sql = "UPDATE players SET balance = balance + ? WHERE uuid = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setDouble(1, delta);
            ps.setString(2, uuid.toString());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                logDelta(uuid, delta, reason);
                return true;
            }
            return false;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "addDelta failed", e);
            return false;
        }
    }

    private void logDelta(UUID uuid, double delta, String reason) {
        String sql = "INSERT INTO eco_log (uuid, delta, reason, created_at) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setDouble(2, delta);
            ps.setString(3, reason);
            ps.setLong(4, System.currentTimeMillis() / 1000L);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "logDelta failed", e);
        }
    }

    /** Looks up a UUID by username (case-insensitive) from the players table. */
    public UUID findUuidByUsername(String username) {
        String sql = "SELECT uuid FROM players WHERE LOWER(username) = LOWER(?)";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return UUID.fromString(rs.getString("uuid"));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "findUuidByUsername failed", e);
        }
        return null;
    }

    public long getPlaytimeMinutes(UUID uuid) {
        String sql = "SELECT playtime_minutes FROM players WHERE uuid = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("playtime_minutes");
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "getPlaytimeMinutes failed", e);
        }
        return 0;
    }

    public void addPlaytimeMinutes(UUID uuid, long minutes) {
        String sql = "UPDATE players SET playtime_minutes = playtime_minutes + ?, last_seen = ? WHERE uuid = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setLong(1, minutes);
            ps.setLong(2, System.currentTimeMillis() / 1000L);
            ps.setString(3, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "addPlaytimeMinutes failed", e);
        }
    }
}
