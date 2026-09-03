package dev.EfraGroup.saphira.utils;

import dev.EfraGroup.saphira.Saphira;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {

    private final Saphira plugin;
    private FileConfiguration config;

    public ConfigManager(Saphira plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.saveDefaultConfig();
        config = plugin.getConfig();
    }

    public boolean isAutoGeneratePack() {
        return config.getBoolean("resource-pack.auto-generate", true);
    }

    public String getDistributionMethod() {
        return config.getString("resource-pack.distribution", "geyser");
    }

    public String getExternalUrl() {
        return config.getString("resource-pack.external-url", "");
    }

    public boolean isChatEnabled() {
        return config.getBoolean("emoji.chat-enabled", true);
    }

    public int getMaxEmojisPerMessage() {
        return config.getInt("emoji.max-per-message", 10);
    }

    public String getLanguage() {
        return config.getString("general.language", "pt_BR");
    }
}
