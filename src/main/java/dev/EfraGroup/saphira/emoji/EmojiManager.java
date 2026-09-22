package dev.EfraGroup.saphira.emoji;

import dev.EfraGroup.saphira.Saphira;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Turns {@code :code:} into emoji characters, respecting permissions and the
 * anti spam limit from the config.
 */
public class EmojiManager {

    /**
     * Resultado da traducao: quantos emojis entraram e por que os outros ficaram de
     * fora. Os dois motivos sao separados porque a mensagem mostrada ao jogador e
     * diferente (permissao x anti-spam).
     *
     * @param replaced  emojis que viraram caractere
     * @param denied    codigos de emojis que o jogador nao pode usar
     * @param overLimit codigos que passaram de {@code max-per-message}
     */
    public record ProcessResult(Component component, int replaced, int denied, int overLimit) {

        /** True when the text is different from the one that came in. */
        public boolean changed() {
            return replaced > 0;
        }
    }

    private final Saphira plugin;
    private final Map<UUID, String> playerFavorites = new ConcurrentHashMap<>();

    public EmojiManager(Saphira plugin) {
        this.plugin = plugin;
    }

    /* ========================================================
     *  TRADUCAO
     * ======================================================== */

    /**
     * Replaces the emoji codes of a component (chat, sign, book) keeping the rest of
     * the text and its styles untouched.
     *
     * @param limit maximum emojis in this text, {@code <= 0} for no limit
     */
    public ProcessResult process(Player player, Component message, int limit) {
        if (message == null) return new ProcessResult(null, 0, 0, 0);

        EmojiRegistry registry = plugin.getEmojiRegistry();
        boolean baseAllowed = player == null || canUseEmoji(player, null);
        java.util.Set<String> allowedExtra = allowedExtraPermissions(player);
        AtomicInteger replaced = new AtomicInteger();
        AtomicInteger denied = new AtomicInteger();
        AtomicInteger overLimit = new AtomicInteger();

        Component processed = message.replaceText(builder -> builder
            .match(EmojiUtils.CODE_PATTERN)
            .replacement((match, original) -> {
                Emoji emoji = registry.getEmojiByCode(match.group(1));
                if (emoji == null) {
                    return original; // not an emoji: keep the text as it is
                }
                if (!canUseEmojiFast(baseAllowed, allowedExtra, emoji)) {
                    denied.incrementAndGet();
                    return original;
                }
                if (limit > 0 && replaced.get() >= limit) {
                    overLimit.incrementAndGet();
                    return original;
                }
                replaced.incrementAndGet();
                return Component.text(emoji.getCharacter()).color(NamedTextColor.WHITE);
            })
        );

        return new ProcessResult(processed, replaced.get(), denied.get(), overLimit.get());
    }

    /**
     * Troca para placas: igual ao {@link #process}, mas cor {@code NONE} em vez de
     * branco. Bitmap colorido com cor fixa vira silhueta preta na placa porque a
     * placa tinta o texto; sem cor o glifo usa as cores da propria textura.
     */
    public ProcessResult processForSign(Player player, Component message, int limit) {
        if (message == null) return new ProcessResult(null, 0, 0, 0);

        EmojiRegistry registry = plugin.getEmojiRegistry();
        boolean baseAllowed = player == null || canUseEmoji(player, null);
        java.util.Set<String> allowedExtra = allowedExtraPermissions(player);
        AtomicInteger replaced = new AtomicInteger();
        AtomicInteger denied = new AtomicInteger();
        AtomicInteger overLimit = new AtomicInteger();

        Component processed = message.replaceText(builder -> builder
            .match(EmojiUtils.CODE_PATTERN)
            .replacement((match, original) -> {
                Emoji emoji = registry.getEmojiByCode(match.group(1));
                if (emoji == null) {
                    return original;
                }
                if (!canUseEmojiFast(baseAllowed, allowedExtra, emoji)) {
                    denied.incrementAndGet();
                    return original;
                }
                if (limit > 0 && replaced.get() >= limit) {
                    overLimit.incrementAndGet();
                    return original;
                }
                replaced.incrementAndGet();
                return Component.text(emoji.getCharacter()).color(null);
            })
        );

        return new ProcessResult(processed, replaced.get(), denied.get(), overLimit.get());
    }

    /** Same as {@link #process}, for plain text (API and non component contexts). */
    public String processText(Player player, String message) {
        if (message == null) return null;

        EmojiRegistry registry = plugin.getEmojiRegistry();
        return EmojiUtils.replaceCodes(message, key -> {
            Emoji emoji = registry.getEmojiByCode(key);
            if (emoji == null || !canUseEmoji(player, emoji)) return null;
            return emoji.getCharacter();
        });
    }

    /** Kept for the public API built before the component based translation. */
    public String processChatMessage(Player player, String message) {
        return processText(player, message);
    }

    /* ========================================================
     *  PERMISSOES E LISTAGEM
     * ======================================================== */

    public boolean canUseEmoji(Player player, Emoji emoji) {
        if (emoji == null) {
            if (player == null) return true;
            return player.hasPermission("saphira.use");
        }
        if (player == null) return !emoji.hasPermission();
        if (!player.hasPermission("saphira.use")) return false;
        return !emoji.hasPermission() || player.hasPermission(emoji.getPermission());
    }

    private boolean canUseEmojiFast(boolean baseAllowed, java.util.Set<String> allowedExtra, Emoji emoji) {
        if (emoji == null) return false;
        if (!baseAllowed) return false;
        if (!emoji.hasPermission()) return true;
        return allowedExtra != null && allowedExtra.contains(emoji.getPermission());
    }

    private java.util.Set<String> allowedExtraPermissions(Player player) {
        if (player == null) return null;
        java.util.Set<String> allowed = new java.util.HashSet<>();
        for (Emoji emoji : plugin.getEmojiRegistry().getEmojis()) {
            if (emoji.hasPermission() && player.hasPermission(emoji.getPermission())) {
                allowed.add(emoji.getPermission());
            }
        }
        return allowed;
    }

    /** How many emojis of a text the player is allowed to use (used by the GUI). */
    public int countUsableEmojis(Player player) {
        int count = 0;
        for (Emoji emoji : plugin.getEmojiRegistry().getEmojis()) {
            if (canUseEmoji(player, emoji)) count++;
        }
        return count;
    }

    public List<Emoji> getUsableEmojis(Player player) {
        List<Emoji> usable = new java.util.ArrayList<>();
        for (Emoji emoji : plugin.getEmojiRegistry().getEmojis()) {
            if (canUseEmoji(player, emoji)) {
                usable.add(emoji);
            }
        }
        return usable;
    }

    public Set<String> getCategories() {
        return new java.util.LinkedHashSet<>(plugin.getEmojiRegistry().getCategories());
    }

    public List<Emoji> getEmojisByCategory(String category) {
        return plugin.getEmojiRegistry().getEmojisByCategory(category);
    }

    /* ========================================================
     *  FAVORITOS
     * ======================================================== */

    public void addFavorite(Player player, String emojiId) {
        playerFavorites.put(player.getUniqueId(), emojiId);
    }

    public String getFavorite(Player player) {
        return playerFavorites.get(player.getUniqueId());
    }

    public void clearFavorite(Player player) {
        playerFavorites.remove(player.getUniqueId());
    }
}
