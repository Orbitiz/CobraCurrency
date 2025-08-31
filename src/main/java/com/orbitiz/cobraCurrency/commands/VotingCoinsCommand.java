package com.orbitiz.cobraCurrency.commands;

import com.orbitiz.cobraCurrency.cobraCurrency;
import com.orbitiz.cobraCurrency.util.NumberFormats;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VotingCoinsCommand implements TabExecutor {

    private final cobraCurrency plugin;

    // Unified prefix
    private static final String PREFIX_RAW = "&7[&6VotingCoins&7] ";
    private static final String PREFIX = ChatColor.translateAlternateColorCodes('&', PREFIX_RAW);

    public VotingCoinsCommand(cobraCurrency plugin) {
        this.plugin = plugin;
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    private OfflinePlayer findOfflineByName(String name) {
        // 1) Exact online match
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;

        // 2) Known offline players (case-insensitive)
        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            if (op.getName() != null && op.getName().equalsIgnoreCase(name)) {
                return op;
            }
        }
        // 3) Fallback (may be unknown if never joined)
        return Bukkit.getOfflinePlayer(name);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (args.length == 0) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage(PREFIX + ChatColor.RED + "This command is only for players.");
                return true;
            }
            long amount = plugin.currencies().getVoting(p.getUniqueId());
            String line = "&fYou have &6" + amount + " &fvoting coins.";
            sender.sendMessage(PREFIX + color(line));
            return true;
        }

        if (args.length == 3) {
            String sub = args[0].toLowerCase();
            String targetName = args[1];
            String rawAmount = args[2];

            OfflinePlayer target = findOfflineByName(targetName);
            if (target == null || (target.getName() == null && !target.hasPlayedBefore())) {
                sender.sendMessage(PREFIX + color("&cPlayer &f" + targetName + " &cnot found."));
                return true;
            }

            long amount;
            try {
                amount = Long.parseLong(rawAmount);
                if (amount <= 0) throw new NumberFormatException("non-positive");
            } catch (NumberFormatException ex) {
                sender.sendMessage(PREFIX + color("&cAmount must be a positive integer."));
                return true;
            }

            switch (sub) {
                case "give" -> {
                    if (!sender.hasPermission("cobracurrency.votingcoins.give")) {
                        sender.sendMessage(PREFIX + color("&cYou don't have permission to do that."));
                        return true;
                    }
                    plugin.currencies().addVoting(target.getUniqueId(), amount);
                    sender.sendMessage(PREFIX + color("&fGave &6" + amount + " &fvoting coins to &6" +
                            Optional.ofNullable(target.getName()).orElse(target.getUniqueId().toString()) + "&f."));
                    return true;
                }
                case "take" -> {
                    if (!sender.hasPermission("cobracurrency.votingcoins.take")) {
                        sender.sendMessage(PREFIX + color("&cYou don't have permission to do that."));
                        return true;
                    }
                    plugin.currencies().takeVoting(target.getUniqueId(), amount);
                    sender.sendMessage(PREFIX + color("&fTook &6" + amount + " &fvoting coins from &6" +
                            Optional.ofNullable(target.getName()).orElse(target.getUniqueId().toString()) + "&f."));
                    return true;
                }
                default -> {
                    sender.sendMessage(PREFIX + color("&cUsage: /" + label + " [give|take] <player> <amount>"));
                    return true;
                }
            }
        }

        sender.sendMessage(PREFIX + color("&cUsage: /" + label + " [give|take] <player> <amount>"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.add("give");
            out.add("take");
        } else if (args.length == 2) {
            Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
        } else if (args.length == 3) {
            out.add("1"); out.add("10"); out.add("100"); out.add("1000");
        }
        return out;
    }
}
