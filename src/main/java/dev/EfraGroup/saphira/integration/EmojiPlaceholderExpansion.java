package dev.EfraGroup.saphira.integration;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Expansao do PlaceholderAPI que expoe os emojis como placeholders.
 *
 * <p>O identificador e {@code img} e o formato do PlaceholderAPI e
 * {@code %identificador_parametros%}, entao o emoji {@code heart} fica
 * disponivel como {@code %img_heart%}. O valor devolvido e o proprio caractere
 * do emoji — o mesmo que {@code :heart:} produz no chat.
 *
 * <p>Nao existe um registro por emoji: {@link #onRequest} consulta o registro
 * atual a cada uso. Assim, tirar um emoji do {@code emojis.yml} e dar
 * {@code /saphira reload} ja basta para o placeholder parar de responder — nao
 * sobra registro velho entre reloads nem entre reinicios do servidor.
 */
public class EmojiPlaceholderExpansion extends PlaceholderExpansion {

    /** Identificador da expansao — o {@code img} de {@code %img_heart%}. */
    public static final String IDENTIFIER = "img";

    private final Saphira plugin;

    public EmojiPlaceholderExpansion(Saphira plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return IDENTIFIER;
    }

    @Override
    public String getAuthor() {
        return "EfraGroup";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    /** Mantem a expansao viva quando o admin roda {@code /papi reload}. */
    @Override
    public boolean persist() {
        return true;
    }

    /** Lista mostrada no {@code /papi list}; recalculada a cada registro. */
    @Override
    public List<String> getPlaceholders() {
        List<String> placeholders = new ArrayList<>();

        for (Emoji emoji : plugin.getEmojiRegistry().getEmojis()) {
            placeholders.add(IDENTIFIER + "_" + emoji.getId());
        }

        return placeholders;
    }

    /**
     * Resolve {@code %img_<id>%}.
     *
     * <p>Aceita tanto o id ({@code heart}) quanto o codigo ({@code :heart:}).
     *
     * @return o caractere do emoji, ou {@code null} quando o id nao existe — o
     *         PlaceholderAPI mantem o texto original nesse caso
     */
    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params == null || params.isEmpty()) {
            return null;
        }

        Emoji emoji = plugin.getEmojiRegistry().resolveEmoji(params);
        if (emoji == null || !emoji.hasCodepoint()) return null;
        if (player != null && player.isOnline()) {
            if (!plugin.getEmojiManager().canUseEmoji(player.getPlayer(), emoji)) return "";
        } else if (emoji.hasPermission()) {
            return "";
        }
        return emoji.getCharacter();
    }
}
