package com.orbitiz.cobraCurrency;

import com.orbitiz.cobraCurrency.commands.VotingCoinsCommand;
import com.orbitiz.cobraCurrency.data.CurrencyManager;
import com.orbitiz.cobraCurrency.data.LeaderboardCache;
import com.orbitiz.cobraCurrency.placeholders.CurrencyPlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class cobraCurrency extends JavaPlugin {

    private CurrencyManager currencyManager;
    private LeaderboardCache leaderboardCache;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.currencyManager = new CurrencyManager(this);
        this.currencyManager.load();

        this.leaderboardCache = new LeaderboardCache(this, currencyManager);
        this.leaderboardCache.start();

        var cmd = new VotingCoinsCommand(this);
        getCommand("votingcoins").setExecutor(cmd);
        getCommand("votingcoins").setTabCompleter(cmd);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new CurrencyPlaceholderExpansion(this).register();
            getLogger().info("PlaceholderAPI detected. Placeholders registered.");
        } else {
            getLogger().warning("PlaceholderAPI not found; placeholders disabled.");
        }

        getLogger().info("CobraCurrency enabled.");
    }

    @Override
    public void onDisable() {
        if (leaderboardCache != null) {
            leaderboardCache.stop();
        }
        if (currencyManager != null) {
            try {
                currencyManager.saveSyncAll();
            } catch (Exception ex) {
                getLogger().severe("Failed to flush currency cache to DB on shutdown: " + ex.getMessage());
            } finally {
                currencyManager.close();
            }
        }
        getLogger().info("CobraCurrency disabled.");
    }

    public CurrencyManager currencies() {
        return currencyManager;
    }

    public LeaderboardCache leaderboard() {
        return leaderboardCache;
    }
}
