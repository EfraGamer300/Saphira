package dev.EfraGroup.saphira.placeholder;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import dev.EfraGroup.saphira.emoji.EmojiUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Placeholders do Saphira no PlaceholderAPI (expansao interna {@code %img_%}).
 *
 * <p>Cada emoji vira um placeholder pelo id: {@code %img_heart%} devolve o mesmo
 * caractere que {@code :heart:} colocaria no chat. Vale para qualquer emoji
 * (ex.: {@code %img_banana%} quando existir um emoji de id {@code banana}).</p>
 *
 * <p>Permissao e respeitada como no chat: sem {@code saphira.use} (ou sem a
 * permissao extra do emoji) o placeholder devolve vazio. Placeholder
 * desconhecido devolve {@code null} para o PlaceholderAPI manter o texto.</p>
 */
public class SaphiraExpansion extends PlaceholderExpansion {

    private final Saphira plugin;

    public SaphiraExpansion(Saphira plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public @NotNull String getIdentifier() {
        return "img";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (params == null || params.isBlank()) return null;
        String key = EmojiUtils.normalizeCode(params);
        if (key == null || key.isEmpty()) return null;
        Emoji emoji = plugin.getEmojiRegistry().getEmojiByCode(key);
        if (emoji == null) {
            emoji = plugin.getEmojiRegistry().getEmoji(key);
        }
        if (emoji == null) return null;
        if (player != null && player.isOnline()) {
            if (!plugin.getEmojiManager().canUseEmoji(player.getPlayer(), emoji)) return "";
        } else if (emoji.hasPermission()) {
            return "";
        }
        return emoji.getCharacter();
    }
}
