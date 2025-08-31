package com.orbitiz.cobraCurrency.placeholders;

import com.orbitiz.cobraCurrency.cobraCurrency;
import com.orbitiz.cobraCurrency.data.LeaderboardCache;
import com.orbitiz.cobraCurrency.util.NumberFormats;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CurrencyPlaceholderExpansion extends PlaceholderExpansion {

    private static final Pattern LB_PATTERN =
            Pattern.compile("votingcoinsleaderboard(\\d+)(?:_(amount|amount_formatted))?");

    private final cobraCurrency plugin;

    public CurrencyPlaceholderExpansion(cobraCurrency plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "cobracurrency";
    }

    @Override
    public String getAuthor() {
        return "Palioxis Studios";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) return "";

        if ("votingcoins".equalsIgnoreCase(params)) {
            long v = plugin.currencies().getVoting(player.getUniqueId());
            return String.valueOf(v);
        }
        if ("votingcoinsformatted".equalsIgnoreCase(params)) {
            long v = plugin.currencies().getVoting(player.getUniqueId());
            return NumberFormats.format(plugin, v);
        }

        Matcher m = LB_PATTERN.matcher(params.toLowerCase());
        if (m.matches()) {
            int pos = Integer.parseInt(m.group(1));
            String suffix = m.group(2);

            Optional<LeaderboardCache.Entry> entryOpt = plugin.leaderboard().getPosition(pos);
            if (entryOpt.isEmpty()) return "";

            LeaderboardCache.Entry e = entryOpt.get();
            if (suffix == null) return e.name();
            if ("amount".equals(suffix)) return String.valueOf(e.amount());
            if ("amount_formatted".equals(suffix)) return e.formatted();
        }
        return null;
    }
}
