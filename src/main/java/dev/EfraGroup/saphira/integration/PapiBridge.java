package dev.EfraGroup.saphira.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Ponte minima com o PlaceholderAPI para o modulo do TAB.
 *
 * <p>{@link #isAvailable()} nao referencia nenhuma classe do PlaceholderAPI;
 * {@link #apply(Player, String)} so e chamado depois dessa checagem, entao o
 * plugin continua funcionando sem o PlaceholderAPI instalado.</p>
 */
public final class PapiBridge {

    private static final String PLUGIN_NAME = "PlaceholderAPI";

    private PapiBridge() {
    }

    public static boolean isAvailable() {
        Plugin placeholderApi = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        return placeholderApi != null && placeholderApi.isEnabled();
    }

    /** Resolve placeholders do PlaceholderAPI (ex.: {@code %player_name%}, {@code %img_heart%}). */
    public static String apply(Player player, String text) {
        if (player == null || text == null || text.isEmpty()) return text;
        return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
    }
}
