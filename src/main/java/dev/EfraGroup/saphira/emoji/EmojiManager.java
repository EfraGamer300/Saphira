package dev.EfraGroup.saphira.emoji;

import dev.EfraGroup.saphira.Saphira;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class EmojiManager {

    private final Saphira plugin;
    private final Map<UUID, String> playerFavorites = new HashMap<>();

    public EmojiManager(Saphira plugin) {
        this.plugin = plugin;
    }

    /**
     * Check if player can use an emoji
     */
    public boolean canUseEmoji(Player player, Emoji emoji) {
        if (!emoji.hasPermission()) return true;
        return player.hasPermission(emoji.getPermission());
    }

    /**
     * Process chat message and replace emoji codes with characters
     */
    public String processChatMessage(Player player, String message) {
        String processed = message;

        // Find all :code: patterns and replace
        int i = 0;
        while (i < processed.length()) {
            if (processed.charAt(i) == ':') {
                int end = processed.indexOf(':', i + 1);
                if (end != -1) {
                    String code = processed.substring(i + 1, end);
                    Emoji emoji = plugin.getEmojiRegistry().getEmojiByCode(":" + code + ":");
                    if (emoji != null && canUseEmoji(player, emoji)) {
                        processed = processed.substring(0, i) + emoji.getCharacter() + processed.substring(end + 1);
                        i += emoji.getCharacter().length();
                        continue;
                    }
                }
            }
            i++;
        }

        return processed;
    }

    /**
     * Add emoji to player favorites
     */
    public void addFavorite(Player player, String emojiId) {
        playerFavorites.put(player.getUniqueId(), emojiId);
    }

    /**
     * Get player's favorite emoji
     */
    public String getFavorite(Player player) {
        return playerFavorites.get(player.getUniqueId());
    }

    /**
     * Get all emojis usable by player
     */
    public List<Emoji> getUsableEmojis(Player player) {
        List<Emoji> usable = new java.util.ArrayList<>();
        for (Emoji emoji : plugin.getEmojiRegistry().getEmojis()) {
            if (canUseEmoji(player, emoji)) {
                usable.add(emoji);
            }
        }
        return usable;
    }

    /**
     * Get all available categories (delegates to EmojiRegistry)
     */
    public Set<String> getCategories() {
        return plugin.getEmojiRegistry().getCategories();
    }

    /**
     * Get all emojis in a category (delegates to EmojiRegistry)
     */
    public List<Emoji> getEmojisByCategory(String category) {
        return plugin.getEmojiRegistry().getEmojisByCategory(category);
    }
}
