package dev.EfraGroup.saphira.integration;

import dev.EfraGroup.saphira.Saphira;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * Ponte opcional com o PlaceholderAPI.
 *
 * <p>Toda a integracao fica atras desta classe: se o PlaceholderAPI nao estiver
 * instalado, nada aqui e usado e o Saphira funciona normalmente (soft-depend).
 * O {@link EmojiPlaceholderExpansion} so e tocado depois da checagem, para o
 * plugin nao quebrar com {@code NoClassDefFoundError} quando a dependencia
 * esta ausente.
 */
public class PlaceholderHook {

    private static final String PLUGIN_NAME = "PlaceholderAPI";

    private final Saphira plugin;
    private EmojiPlaceholderExpansion expansion;
    private boolean absentLogged;

    public PlaceholderHook(Saphira plugin) {
        this.plugin = plugin;
    }

    /** {@code true} se o PlaceholderAPI esta instalado e habilitado. */
    public boolean isAvailable() {
        Plugin placeholderApi = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        return placeholderApi != null && placeholderApi.isEnabled();
    }

    /**
     * Registra (ou re-registra) a expansao dos emojis.
     *
     * <p>A chamada e idempotente: a expansao anterior e removida antes, para
     * nao sobrar registro antigo nem dar conflito de identificador. Re-registrar
     * a cada reload mantem a lista de placeholders em sincronia com o
     * {@code emojis.yml} — emoji removido deixa de responder na hora.
     *
     * @return {@code true} se a expansao ficou registrada
     */
    public boolean register() {
        if (!isAvailable()) {
            if (!absentLogged) {
                plugin.getLogger().info("PlaceholderAPI nao encontrado; os placeholders %"
                        + EmojiPlaceholderExpansion.IDENTIFIER + "_<emoji>% ficam desativados.");
                absentLogged = true;
            }
            return false;
        }

        absentLogged = false;
        unregister();

        EmojiPlaceholderExpansion candidate = new EmojiPlaceholderExpansion(plugin);
        if (!candidate.register()) {
            plugin.getLogger().warning("PlaceholderAPI: nao foi possivel registrar a expansao '"
                    + EmojiPlaceholderExpansion.IDENTIFIER + "' (outra expansao ja usa esse identificador?).");
            return false;
        }

        expansion = candidate;
        plugin.getLogger().info("PlaceholderAPI: placeholders %" + EmojiPlaceholderExpansion.IDENTIFIER
                + "_<emoji>% registrados para " + plugin.getEmojiRegistry().getEmojiCount() + " emoji(s).");
        return true;
    }

    /** Remove a expansao, se houver. Seguro de chamar mais de uma vez. */
    public void unregister() {
        if (expansion == null) {
            return;
        }

        try {
            expansion.unregister();
        } catch (Exception e) {
            // O PlaceholderAPI pode ja estar desligado quando o servidor para.
            plugin.getLogger().warning("PlaceholderAPI: falha ao remover a expansao: " + e.getMessage());
        }

        expansion = null;
    }

    /** {@code true} se a expansao esta registrada neste momento. */
    public boolean isRegistered() {
        return isAvailable() && PlaceholderAPI.isRegistered(EmojiPlaceholderExpansion.IDENTIFIER);
    }
}
