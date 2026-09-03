package dev.EfraGroup.saphira.emoji;

import dev.EfraGroup.saphira.Saphira;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;

public class EmojiRegistry {

    private final Saphira plugin;
    private final Map<String, Emoji> emojis = new LinkedHashMap<>();
    private final Map<String, List<Emoji>> categories = new HashMap<>();
    private File emojiFile;
    private YamlConfiguration emojiConfig;

    public EmojiRegistry(Saphira plugin) {
        this.plugin = plugin;
        this.emojiFile = new File(plugin.getDataFolder(), "emojis.yml");
    }

    public void loadEmojis() {
        emojis.clear();
        categories.clear();
        EmojiUtils.reset();

        if (!emojiFile.exists()) {
            createDefaultEmojis();
        }

        emojiConfig = YamlConfiguration.loadConfiguration(emojiFile);
        ConfigurationSection section = emojiConfig.getConfigurationSection("emojis");

        if (section == null) {
            plugin.getLogger().warning("Nenhuma secao 'emojis' encontrada!");
            return;
        }

        for (String id : section.getKeys(false)) {
            ConfigurationSection emojiSection = section.getConfigurationSection(id);
            if (emojiSection == null) continue;

            String code = emojiSection.getString("code", id);
            Emoji emoji = new Emoji(id, code);
            emoji.setTexture(emojiSection.getString("texture", ""));
            emoji.setSize(emojiSection.getInt("size", 16));
            emoji.setCategory(emojiSection.getString("category", "general"));
            emoji.setAnimated(emojiSection.getBoolean("animated", false));
            emoji.setGlow(emojiSection.getBoolean("glow", false));
            emoji.setPermission(emojiSection.getString("permission", ""));

            register(emoji);
        }

        plugin.getLogger().info(emojis.size() + " emojis carregados de " + emojiFile.getName());
    }

    public void register(Emoji emoji) {
        emojis.put(emoji.getId(), emoji);
        categories.computeIfAbsent(emoji.getCategory(), k -> new ArrayList<>()).add(emoji);
        // Register character mapping
        EmojiUtils.idToCharacter(emoji.getId());
    }

    public void saveEmojis() {
        if (emojiConfig == null) {
            emojiConfig = new YamlConfiguration();
        }

        emojiConfig.set("emojis", null);
        ConfigurationSection section = emojiConfig.createSection("emojis");

        for (Emoji emoji : emojis.values()) {
            ConfigurationSection emojiSection = section.createSection(emoji.getId());
            emojiSection.set("code", emoji.getCode());
            emojiSection.set("texture", emoji.getTexture());
            emojiSection.set("size", emoji.getSize());
            emojiSection.set("category", emoji.getCategory());
            emojiSection.set("animated", emoji.isAnimated());
            emojiSection.set("glow", emoji.isGlow());
            if (emoji.hasPermission()) {
                emojiSection.set("permission", emoji.getPermission());
            }
        }

        try {
            emojiConfig.save(emojiFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Erro ao salvar emojis!", e);
        }
    }

    private void createDefaultEmojis() {
        emojiConfig = new YamlConfiguration();
        ConfigurationSection section = emojiConfig.createSection("emojis");

        // Racing emojis
        addDefaultEmoji(section, "checkered_flag", ":checkered:", "textures/emojis/checkered.png", "racing", 16);
        addDefaultEmoji(section, "yellow_flag", ":yellow_flag:", "textures/emojis/yellow_flag.png", "racing", 16);
        addDefaultEmoji(section, "red_flag", ":red_flag:", "textures/emojis/red_flag.png", "racing", 16);
        addDefaultEmoji(section, "green_flag", ":green_flag:", "textures/emojis/green_flag.png", "racing", 16);
        addDefaultEmoji(section, "trophy", ":trophy:", "textures/emojis/trophy.png", "competition", 16);
        addDefaultEmoji(section, "medal_gold", ":medal_gold:", "textures/emojis/medal_gold.png", "competition", 16);
        addDefaultEmoji(section, "medal_silver", ":medal_silver:", "textures/emojis/medal_silver.png", "competition", 16);
        addDefaultEmoji(section, "medal_bronze", ":medal_bronze:", "textures/emojis/medal_bronze.png", "competition", 16);
        addDefaultEmoji(section, "drift", ":drift:", "textures/emojis/drift.png", "actions", 16);
        addDefaultEmoji(section, "boost", ":boost:", "textures/emojis/boost.png", "actions", 16);

        // General emojis
        addDefaultEmoji(section, "heart", ":heart:", "textures/emojis/heart.png", "general", 16);
        addDefaultEmoji(section, "fire", ":fire:", "textures/emojis/fire.png", "general", 16);
        addDefaultEmoji(section, "star", ":star:", "textures/emojis/star.png", "general", 16);
        addDefaultEmoji(section, "check", ":check:", "textures/emojis/check.png", "general", 16);
        addDefaultEmoji(section, "cross", ":cross:", "textures/emojis/cross.png", "general", 16);

        try {
            emojiConfig.save(emojiFile);
            plugin.getLogger().info("Arquivo de emojis padrao criado!");
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Erro criar emojis padrao!", e);
        }
    }

    private void addDefaultEmoji(ConfigurationSection section, String id, String code, String texture, String category, int size) {
        ConfigurationSection emojiSection = section.createSection(id);
        emojiSection.set("code", code);
        emojiSection.set("texture", texture);
        emojiSection.set("category", category);
        emojiSection.set("size", size);
    }

    public Emoji getEmoji(String id) {
        return emojis.get(id);
    }

    public Emoji getEmojiByCode(String code) {
        for (Emoji emoji : emojis.values()) {
            if (emoji.getCode().equalsIgnoreCase(code)) {
                return emoji;
            }
        }
        return null;
    }

    public List<Emoji> getEmojis() {
        return new ArrayList<>(emojis.values());
    }

    public List<Emoji> getEmojisByCategory(String category) {
        return categories.getOrDefault(category, Collections.emptyList());
    }

    public Set<String> getCategories() {
        return categories.keySet();
    }

    public int getEmojiCount() {
        return emojis.size();
    }

    public List<Emoji> searchEmojis(String query) {
        List<Emoji> results = new ArrayList<>();
        String lowerQuery = query.toLowerCase();
        for (Emoji emoji : emojis.values()) {
            if (emoji.getId().toLowerCase().contains(lowerQuery) ||
                emoji.getCode().toLowerCase().contains(lowerQuery) ||
                emoji.getCategory().toLowerCase().contains(lowerQuery)) {
                results.add(emoji);
            }
        }
        return results;
    }
}
