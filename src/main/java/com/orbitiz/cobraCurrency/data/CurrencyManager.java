package com.orbitiz.cobraCurrency.data;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CurrencyManager {

    private final Plugin plugin;
    private final CurrencyStorage storage; // always SQL

    private final Map<UUID, Long> votingCoins = new ConcurrentHashMap<>();

    public CurrencyManager(Plugin plugin) {
        this.plugin = plugin;
        // DB only
        this.storage = new SqlCurrencyStorage(plugin);
        plugin.getLogger().info("Using MySQL/MariaDB storage.");
    }

    public void load() {
        try {
            votingCoins.clear();
            votingCoins.putAll(storage.loadAllVotingCoins());
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to load currency data: " + e.getMessage());
        }
    }

    public void saveSyncAll() {
        try {
            storage.setVotingBatch(new HashMap<>(votingCoins));
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to save currency data: " + e.getMessage());
        }
    }

    public void close() {
        storage.close();
    }


    public long getVoting(UUID uuid) {
        return votingCoins.getOrDefault(uuid, 0L);
    }

    public void setVoting(UUID uuid, long value) {
        long v = Math.max(0L, value);
        votingCoins.put(uuid, v);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try { storage.setVoting(uuid, v); } catch (Exception ignored) {}
        });
    }

    public void addVoting(UUID uuid, long delta) {
        if (delta <= 0) return;
        long v = votingCoins.merge(uuid, delta, Long::sum);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try { storage.setVoting(uuid, v); } catch (Exception ignored) {}
        });
    }

    public void takeVoting(UUID uuid, long delta) {
        if (delta <= 0) return;
        votingCoins.compute(uuid, (u, cur) -> {
            long now = cur == null ? 0L : cur;
            long v = Math.max(0L, now - delta);
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                try { storage.setVoting(uuid, v); } catch (Exception ignored) {}
            });
            return v;
        });
    }

    public Map<UUID, Long> snapshotVoting() {
        return Collections.unmodifiableMap(new HashMap<>(votingCoins));
    }

    public List<CurrencyStorage.LeaderboardEntry> topVotingFromStorage(int limit) {
        try {
            return storage.getTopVotingCoins(limit);
        } catch (Exception e) {
            return List.of();
        }
    }
}
