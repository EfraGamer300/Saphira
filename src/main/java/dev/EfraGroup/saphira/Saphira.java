package dev.EfraGroup.saphira;

import dev.EfraGroup.saphira.api.SaphiraApi;
import dev.EfraGroup.saphira.emoji.EmojiRegistry;
import dev.EfraGroup.saphira.emoji.EmojiManager;
import dev.EfraGroup.saphira.commands.SaphiraCommand;
import dev.EfraGroup.saphira.gui.EmojiGUI;
import dev.EfraGroup.saphira.gui.EmojiGUIListener;
import dev.EfraGroup.saphira.listener.ChatListener;
import dev.EfraGroup.saphira.resource.ResourcePackGenerator;
import dev.EfraGroup.saphira.utils.ConfigManager;
import org.bukkit.plugin.java.JavaPlugin;

public class Saphira extends JavaPlugin {

    private static Saphira instance;
    private ConfigManager configManager;
    private EmojiRegistry emojiRegistry;
    private EmojiManager emojiManager;
    private EmojiGUI emojiGUI;
    private EmojiGUIListener guiListener;
    private ResourcePackGenerator resourcePackGenerator;
    private SaphiraApi api;

    @Override
    public void onEnable() {
        instance = this;

        // Config
        saveDefaultConfig();
        configManager = new ConfigManager(this);

        // Emoji system
        emojiRegistry = new EmojiRegistry(this);
        emojiManager = new EmojiManager(this);
        resourcePackGenerator = new ResourcePackGenerator(this);

        // API
        api = new SaphiraApi(this);

        // Load emojis
        emojiRegistry.loadEmojis();

        // Initialize GUI
        this.emojiGUI = new EmojiGUI(this, emojiManager);
        this.guiListener = new EmojiGUIListener(this, emojiGUI);

        // Generate resource pack
        if (configManager.isAutoGeneratePack()) {
            resourcePackGenerator.generate();
        }

        // Commands
        getCommand("saphira").setExecutor(new SaphiraCommand(this));

        // Listeners
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(guiListener, this);

        getLogger().info("Saphira habilitado! " + emojiRegistry.getEmojiCount() + " emojis carregados.");
    }

    @Override
    public void onDisable() {
        if (emojiRegistry != null) {
            emojiRegistry.saveEmojis();
        }
        getLogger().info("Saphira desabilitado.");
    }

    public static Saphira getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public EmojiRegistry getEmojiRegistry() {
        return emojiRegistry;
    }

    public EmojiManager getEmojiManager() {
        return emojiManager;
    }

    public ResourcePackGenerator getResourcePackGenerator() {
        return resourcePackGenerator;
    }

    public SaphiraApi getApi() {
        return api;
    }

    public EmojiGUI getEmojiGUI() {
        return emojiGUI;
    }

    public EmojiGUIListener getGuiListener() {
        return guiListener;
    }

    public void reload() {
        reloadConfig();
        configManager.load();
        emojiRegistry.loadEmojis();
        if (configManager.isAutoGeneratePack()) {
            resourcePackGenerator.generate();
        }
    }
}
