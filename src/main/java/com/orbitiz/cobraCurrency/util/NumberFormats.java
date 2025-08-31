package com.orbitiz.cobraCurrency.util;

import org.bukkit.plugin.Plugin;

import java.text.DecimalFormat;

public final class NumberFormats {
    private NumberFormats() {}

    public static String format(Plugin plugin, long value) {
        String pattern = plugin.getConfig().getString("format-pattern", "#,###");
        DecimalFormat df = new DecimalFormat(pattern);
        return df.format(value);
    }
}
