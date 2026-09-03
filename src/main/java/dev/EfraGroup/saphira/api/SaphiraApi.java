package dev.EfraGroup.saphira.api;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;

import java.util.List;

public class SaphiraApi {

    private final Saphira plugin;

    public SaphiraApi(Saphira plugin) {
        this.plugin = plugin;
    }

    /**
     * Register a custom emoji
     */
    public void registerEmoji(Emoji emoji) {
        plugin.getEmojiRegistry().register(emoji);
    }

    /**
     * Get emoji by ID
     */
    public Emoji getEmoji(String id) {
        return plugin.getEmojiRegistry().getEmoji(id);
    }

    /**
     * Get all emojis
     */
    public List<Emoji> getEmojis() {
        return plugin.getEmojiRegistry().getEmojis();
    }

    /**
     * Get emojis by category
     */
    public List<Emoji> getEmojisByCategory(String category) {
        return plugin.getEmojiRegistry().getEmojisByCategory(category);
    }

    /**
     * Process message and replace emoji codes
     */
    public String processMessage(org.bukkit.entity.Player player, String message) {
        return plugin.getEmojiManager().processChatMessage(player, message);
    }
}
