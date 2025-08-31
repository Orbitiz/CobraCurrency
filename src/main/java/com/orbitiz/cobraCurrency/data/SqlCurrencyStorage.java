package com.orbitiz.cobraCurrency.data;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.plugin.Plugin;

import java.sql.*;
import java.util.*;

public class SqlCurrencyStorage implements CurrencyStorage {

    private final Plugin plugin;
    private final String table;
    private HikariDataSource ds;

    public SqlCurrencyStorage(Plugin plugin) {
        this.plugin = plugin;
        String prefix = plugin.getConfig().getString("database.table-prefix", "cobra_");
        this.table = prefix + "voting_coins";
        setup();
    }

    private void setup() {
        var cfg = plugin.getConfig();
        String host = cfg.getString("database.host");
        int port = cfg.getInt("database.port");
        String db = cfg.getString("database.database");
        String user = cfg.getString("database.username");
        String pass = cfg.getString("database.password");
        boolean useSSL = cfg.getBoolean("database.useSSL", false);

        String jdbcUrl = "jdbc:mysql://" + host + ":" + port + "/" + db +
                "?useUnicode=true&characterEncoding=utf8&useSSL=" + useSSL +
                "&serverTimezone=UTC&allowPublicKeyRetrieval=true";

        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(jdbcUrl);
        hc.setUsername(user);
        hc.setPassword(pass);
        hc.setMaximumPoolSize(cfg.getInt("database.pool.maximumPoolSize", 10));
        hc.setMinimumIdle(cfg.getInt("database.pool.minimumIdle", 2));
        hc.setMaxLifetime(cfg.getLong("database.pool.maxLifetimeMs", 1800000L));
        hc.setKeepaliveTime(cfg.getLong("database.pool.keepaliveTimeMs", 300000L));
        hc.setConnectionTimeout(cfg.getLong("database.pool.connectionTimeoutMs", 15000L));
        hc.setPoolName("CobraCurrency-Hikari");
        ds = new HikariDataSource(hc);

        createTableIfNeeded();
    }

    private void createTableIfNeeded() {
        String sql = "CREATE TABLE IF NOT EXISTS " + table + " (" +
                "uuid CHAR(36) NOT NULL PRIMARY KEY," +
                "amount BIGINT UNSIGNED NOT NULL" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            plugin.getLogger().severe("[SQL] Failed to create table: " + e.getMessage());
        }
    }

    @Override
    public Map<UUID, Long> loadAllVotingCoins() throws Exception {
        Map<UUID, Long> map = new HashMap<>();
        String sql = "SELECT uuid, amount FROM " + table;
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    UUID u = UUID.fromString(rs.getString(1));
                    long amt = rs.getLong(2);
                    map.put(u, Math.max(0L, amt));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return map;
    }

    @Override
    public void setVoting(UUID uuid, long value) throws Exception {
        String sql = "INSERT INTO " + table + " (uuid, amount) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE amount=VALUES(amount)";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setLong(2, Math.max(0L, value));
            ps.executeUpdate();
        }
    }

    @Override
    public void setVotingBatch(Map<UUID, Long> values) throws Exception {
        String sql = "INSERT INTO " + table + " (uuid, amount) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE amount=VALUES(amount)";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (var e : values.entrySet()) {
                ps.setString(1, e.getKey().toString());
                ps.setLong(2, Math.max(0L, e.getValue()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    @Override
    public List<LeaderboardEntry> getTopVotingCoins(int limit) throws Exception {
        String sql = "SELECT uuid, amount FROM " + table + " ORDER BY amount DESC LIMIT ?";
        List<LeaderboardEntry> list = new ArrayList<>();
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        UUID u = UUID.fromString(rs.getString(1));
                        long amt = rs.getLong(2);
                        list.add(new LeaderboardEntry(u, amt));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
        }
        return list;
    }

    @Override
    public void close() {
        if (ds != null && !ds.isClosed()) ds.close();
    }
}
