package dev.EfraGroup.saphira.utils;

import dev.EfraGroup.saphira.Saphira;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {

    private final Saphira plugin;
    private FileConfiguration config;
    private volatile boolean chatEnabled = true;
    private volatile int maxEmojisPerMessage = 10;

    public ConfigManager(Saphira plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        config = plugin.getConfig();
        chatEnabled = config.getBoolean("emoji.chat-enabled", true);
        maxEmojisPerMessage = config.getInt("emoji.max-per-message", 10);
    }

    private FileConfiguration config() {
        if (config == null) {
            config = plugin.getConfig();
        }
        return config;
    }

    /* ========================================================
     *  GERAL
     * ======================================================== */

    public String getLanguage() {
        return config().getString("general.language", "pt_BR");
    }

    /* ========================================================
     *  RESOURCE PACK
     * ======================================================== */

    public boolean isAutoGeneratePack() {
        return config().getBoolean("resource-pack.auto-generate", true);
    }

    /** internal, external, geyser ou none. */
    public String getDistributionMode() {
        String mode = config().getString("resource-pack.distribution", "internal");
        return mode == null ? "internal" : mode.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public String getExternalUrl() {
        return config().getString("resource-pack.external-url", "");
    }

    public boolean isPackRequired() {
        return config().getBoolean("resource-pack.required", false);
    }

    public String getPackPrompt() {
        return config().getString("resource-pack.prompt", "Baixe o pack do servidor para ver os emojis!");
    }

    public boolean isSendPackOnJoin() {
        return config().getBoolean("resource-pack.send-on-join", true);
    }

    /** Ticks de espera do handshake do WolfMOD antes de enviar no join. */
    public int getModHandshakeGraceTicks() {
        return config().getInt("resource-pack.mod-handshake-grace-ticks", 60);
    }

    public String getPackDescription() {
        return config().getString("resource-pack.description", "§b§lSaphira §7- Emojis");
    }

    /** Numero do pack_format, ou {@code auto} para descobrir pela versao do servidor. */
    public String getPackFormat() {
        return config().getString("resource-pack.pack-format", "auto");
    }

    /** Faixa aceita pelo cliente, no formato {@code "15-999"}. */
    public String getSupportedFormats() {
        return config().getString("resource-pack.supported-formats", "15-999");
    }

    public boolean isHostEnabled() {
        return config().getBoolean("resource-pack.host.enabled", true);
    }

    public String getHostBind() {
        return config().getString("resource-pack.host.bind", "0.0.0.0");
    }

    public int getHostPort() {
        return config().getInt("resource-pack.host.port", 8080);
    }

    public String getPublicUrl() {
        return config().getString("resource-pack.host.public-url", "");
    }

    /** Vazio = detecta {@code plugins/Geyser-*}/packs. */
    public String getGeyserPackFolder() {
        return config().getString("resource-pack.geyser-pack-folder", "");
    }

    /** Altura (em pixels de fonte) que o glifo do emoji ocupa na linha. */
    public int getFontHeight() {
        return config().getInt("emoji.font-height", 9);
    }

    /** Quantos pixels do glifo ficam acima da linha de base. */
    public int getFontAscent() {
        return config().getInt("emoji.font-ascent", 7);
    }

    /* ========================================================
     *  EMOJIS
     * ======================================================== */

    public boolean isChatEnabled() {
        return chatEnabled;
    }

    public boolean isSignsEnabled() {
        return config().getBoolean("emoji.signs-enabled", true);
    }

    public boolean isBooksEnabled() {
        return config().getBoolean("emoji.books-enabled", true);
    }

    /** Maximo de emojis por mensagem (anti-spam); 0 ou menos desliga o limite. */
    public int getMaxEmojisPerMessage() {
        return maxEmojisPerMessage;
    }

    /* ========================================================
     *  TAB (lista de jogadores)
     * ======================================================== */

    /** Liga/desliga o cabecalho e rodape do TAB com emojis (independente do chat). */
    public boolean isTabEnabled() {
        return config().getBoolean("tab.enabled", false);
    }

    /** Intervalo de atualizacao do TAB em ticks (minimo 1). */
    public int getTabUpdateIntervalTicks() {
        return Math.max(1, config().getInt("tab.update-interval-ticks", 20));
    }

    public java.util.List<String> getTabHeaderLines() {
        return config().getStringList("tab.header");
    }

    public java.util.List<String> getTabFooterLines() {
        return config().getStringList("tab.footer");
    }
}
