package com.orbitiz.cobraCurrency.data;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;

import java.text.DecimalFormat;
import java.util.*;
import java.util.stream.Collectors;

public class LeaderboardCache {

    public record Entry(UUID uuid, long amount, String name, String formatted) {}

    private final Plugin plugin;
    private final CurrencyManager currencyManager;
    private final List<Entry> top = new ArrayList<>();
    private int taskId = -1;

    public LeaderboardCache(Plugin plugin, CurrencyManager currencyManager) {
        this.plugin = plugin;
        this.currencyManager = currencyManager;
    }

    public void start() {
        long interval = Math.max(5, plugin.getConfig().getLong("leaderboard-rebuild-seconds", 60));
        taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::rebuild, 1L, interval * 20L);
    }

    public void stop() {
        if (taskId != -1) {
            Bukkit.getScheduler().cancelTask(taskId);
            taskId = -1;
        }
    }

    private void rebuild() {
        String pattern = plugin.getConfig().getString("format-pattern", "#,###");
        DecimalFormat df = new DecimalFormat(pattern);
        int size = Math.max(1, plugin.getConfig().getInt("leaderboard-size", 100));

        List<Entry> rebuilt;

        List<CurrencyStorage.LeaderboardEntry> fromDb = currencyManager.topVotingFromStorage(size);
        if (!fromDb.isEmpty()) {
            rebuilt = fromDb.stream().map(e -> {
                OfflinePlayer op = Bukkit.getOfflinePlayer(e.uuid());
                String name = op.getName() != null ? op.getName() : e.uuid().toString();
                return new Entry(e.uuid(), e.amount(), name, df.format(e.amount()));
            }).collect(Collectors.toList());
        } else {
            rebuilt = currencyManager.snapshotVoting().entrySet().stream()
                    .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                    .limit(size)
                    .map(e -> {
                        OfflinePlayer op = Bukkit.getOfflinePlayer(e.getKey());
                        String name = op.getName() != null ? op.getName() : e.getKey().toString();
                        return new Entry(e.getKey(), e.getValue(), name, df.format(e.getValue()));
                    })
                    .collect(Collectors.toList());
        }

        synchronized (top) {
            top.clear();
            top.addAll(rebuilt);
        }
    }

    public Optional<Entry> getPosition(int position1Based) {
        synchronized (top) {
            if (position1Based <= 0 || position1Based > top.size()) return Optional.empty();
            return Optional.of(top.get(position1Based - 1));
        }
    }
}
