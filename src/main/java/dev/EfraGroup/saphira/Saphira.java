package dev.EfraGroup.saphira;

import dev.EfraGroup.saphira.api.SaphiraApi;
import dev.EfraGroup.saphira.commands.SaphiraCommand;
import dev.EfraGroup.saphira.emoji.EmojiManager;
import dev.EfraGroup.saphira.emoji.EmojiRegistry;
import dev.EfraGroup.saphira.gui.EmojiGUI;
import dev.EfraGroup.saphira.gui.EmojiGUIListener;
import dev.EfraGroup.saphira.listener.BookListener;
import dev.EfraGroup.saphira.listener.ChatListener;
import dev.EfraGroup.saphira.listener.LegacyChatListener;
import dev.EfraGroup.saphira.listener.ResourcePackListener;
import dev.EfraGroup.saphira.listener.SignListener;
import dev.EfraGroup.saphira.resource.ResourcePackDelivery;
import dev.EfraGroup.saphira.resource.ResourcePackGenerator;
import dev.EfraGroup.saphira.utils.ConfigManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public class Saphira extends JavaPlugin {

    private static Saphira instance;

    private ConfigManager configManager;
    private EmojiRegistry emojiRegistry;
    private EmojiManager emojiManager;
    private EmojiGUI emojiGUI;
    private EmojiGUIListener guiListener;
    private ResourcePackGenerator resourcePackGenerator;
    private ResourcePackDelivery resourcePackDelivery;
    private SaphiraApi api;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        configManager = new ConfigManager(this);

        emojiRegistry = new EmojiRegistry(this);
        emojiManager = new EmojiManager(this);
        resourcePackGenerator = new ResourcePackGenerator(this);

        // Le (ou cria) o emojis.yml. Os caracteres PUA de cada emoji ficam salvos
        // aqui, porque sao eles que aparecem no chat/placas/livros.
        emojiRegistry.loadEmojis();

        emojiGUI = new EmojiGUI(this, emojiManager);
        guiListener = new EmojiGUIListener(this, emojiGUI);

        // Resource pack: gera o zip e o distribui (servidor embutido, URL externa
        // e/ou copia para a pasta de packs do Geyser).
        resourcePackDelivery = new ResourcePackDelivery(this, resourcePackGenerator);
        if (configManager.isAutoGeneratePack()) {
            resourcePackGenerator.generate();
        }
        resourcePackDelivery.start();

        api = new SaphiraApi(this);
        registerPlaceholders();

        registerCommand();
        registerListeners();

        getLogger().info(
            "Saphira habilitado! " + emojiRegistry.getEmojiCount() + " emojis | pack: " +
            (resourcePackDelivery.getUrl() == null ? "sem URL configurada" : resourcePackDelivery.getUrl())
        );
    }

    @Override
    public void onDisable() {
        if (emojiRegistry != null && emojiRegistry.isDirty()) {
            emojiRegistry.saveEmojis();
        }
        if (resourcePackDelivery != null) {
            resourcePackDelivery.stop();
        }
        getLogger().info("Saphira desabilitado.");
    }

    private void registerCommand() {
        PluginCommand command = getCommand("saphira");
        if (command == null) {
            getLogger().severe("O comando /saphira nao esta declarado no plugin.yml!");
            return;
        }
        SaphiraCommand executor = new SaphiraCommand(this);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    private void registerListeners() {
        PluginManager manager = getServer().getPluginManager();
        if (manager.getPlugin("nChat") != null) {
            manager.registerEvents(new LegacyChatListener(this), this);
            getLogger().info("nChat detectado: usando compatibilidade de chat legada.");
        } else {
            manager.registerEvents(new ChatListener(this), this);
        }
        manager.registerEvents(new SignListener(this), this);
        manager.registerEvents(new BookListener(this), this);
        manager.registerEvents(new ResourcePackListener(this), this);
        manager.registerEvents(guiListener, this);
    }

    /** Expansao interna %img_<id>%: registrada no enable e no reload. */
    public void registerPlaceholders() {
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") == null) return;
        try {
            new dev.EfraGroup.saphira.placeholder.SaphiraExpansion(this).register();
            getLogger().info("Placeholders %img_<emoji>% registrados no PlaceholderAPI.");
        } catch (Throwable throwable) {
            getLogger().warning("PlaceholderAPI presente, mas nao deu para registrar %img_%: " + throwable.getMessage());
        }
    }

    /** Recarrega config e emojis e regenera/reescaneia o resource pack. */
    public void reload() {
        configManager.load();
        emojiRegistry.loadEmojis();
        registerPlaceholders();
        if (configManager.isAutoGeneratePack()) {
            resourcePackGenerator.generate();
        }
        resourcePackDelivery.refresh();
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

    public ResourcePackDelivery getResourcePackDelivery() {
        return resourcePackDelivery;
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
}
