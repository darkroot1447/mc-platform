package com.mcplatform.core.permissions;

import com.mcplatform.core.db.Database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Simple group-based permission system.
 *
 * Groups are fixed: admin, mod, vip, player (default). Group membership is
 * stored in SQLite (player_groups table) and mirrored into an in-memory
 * cache for fast lookups. This is intentionally simpler than a full
 * node-based permission system (like LuckPerms) — good enough for a
 * small/medium community server and easy to reason about.
 */
public class PermissionManager {

    public static final String GROUP_ADMIN = "admin";
    public static final String GROUP_MOD = "mod";
    public static final String GROUP_VIP = "vip";
    public static final String GROUP_PLAYER = "player";

    private static final String[] VALID_GROUPS = {GROUP_ADMIN, GROUP_MOD, GROUP_VIP, GROUP_PLAYER};

    /** Group -> ordered list of permission nodes granted to that group. */
    private static final Map<String, String[]> GROUP_PERMISSIONS = new HashMap<>();
    static {
        GROUP_PERMISSIONS.put(GROUP_ADMIN, new String[]{
                "mcplatform.admin.eco", "mcplatform.admin.permissions", "mcplatform.warp",
                "mcplatform.group.admin", "mcplatform.group.mod", "mcplatform.group.vip"
        });
        GROUP_PERMISSIONS.put(GROUP_MOD, new String[]{
                "mcplatform.warp", "mcplatform.group.mod"
        });
        GROUP_PERMISSIONS.put(GROUP_VIP, new String[]{
                "mcplatform.group.vip"
        });
        GROUP_PERMISSIONS.put(GROUP_PLAYER, new String[]{});
    }

    private final Database database;
    private final Logger logger;
    private final Map<UUID, String> cache = new HashMap<>();

    public PermissionManager(Database database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    public static boolean isValidGroup(String group) {
        for (String g : VALID_GROUPS) {
            if (g.equalsIgnoreCase(group)) return true;
        }
        return false;
    }

    public String getGroup(UUID uuid) {
        if (cache.containsKey(uuid)) {
            return cache.get(uuid);
        }
        String sql = "SELECT group_name FROM player_groups WHERE uuid = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String group = rs.getString("group_name");
                    cache.put(uuid, group);
                    return group;
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "getGroup failed", e);
        }
        cache.put(uuid, GROUP_PLAYER);
        return GROUP_PLAYER;
    }

    public boolean setGroup(UUID uuid, String group) {
        if (!isValidGroup(group)) {
            return false;
        }
        String sql = """
            INSERT INTO player_groups (uuid, group_name) VALUES (?, ?)
            ON CONFLICT(uuid) DO UPDATE SET group_name = excluded.group_name;
        """;
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, group.toLowerCase());
            ps.executeUpdate();
            cache.put(uuid, group.toLowerCase());
            return true;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "setGroup failed", e);
            return false;
        }
    }

    public boolean groupHasPermission(String group, String node) {
        String[] nodes = GROUP_PERMISSIONS.getOrDefault(group.toLowerCase(), new String[]{});
        for (String n : nodes) {
            if (n.equalsIgnoreCase(node)) return true;
        }
        return false;
    }

    public boolean hasPermission(UUID uuid, String node) {
        return groupHasPermission(getGroup(uuid), node);
    }

    public void invalidate(UUID uuid) {
        cache.remove(uuid);
    }
}
