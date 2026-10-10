package dev.EfraGroup.saphira.api;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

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
     * Process a plain text message and replace emoji codes.
     *
     * @deprecated prefira {@link #processMessage(Player, Component)}, que
     *             preserva hover, click e formatacao da mensagem
     */
    @Deprecated(since = "0.2")
    public String processMessage(Player player, String message) {
        return plugin.getEmojiManager().processChatMessage(player, message);
    }

    /**
     * Process a component, replacing emoji codes while preserving the
     * component tree (hover, click, formatting).
     */
    public Component processMessage(Player player, Component message) {
        return plugin.getEmojiManager().process(player, message,
                plugin.getConfigManager().getMaxEmojisPerMessage()).component();
    }

    /**
     * Whether the player is allowed to use emojis at all.
     */
    public boolean canUseEmojis(Player player) {
        return plugin.getEmojiManager().canUseEmoji(player, null);
    }

    /**
     * URL atualmente anunciada para o resource pack (a mesma enviada no
     * prompt vanilla), ou {@code null} quando nao ha pack para oferecer.
     * Usado pelo WolfPlugin para informar ao WolfMOD onde buscar o
     * manifest ({@code /manifest.json}) e o zip.
     */
    public String getPackUrl() {
        return plugin.getResourcePackDelivery().getUrl();
    }

    /**
     * SHA-1 hexadecimal do zip atual do pack, ou {@code null} quando
     * desconhecido. Funciona como numero de versao: mudou o zip, muda o hash.
     */
    public String getPackSha1Hex() {
        byte[] sha1 = plugin.getResourcePackDelivery().getSha1();
        if (sha1 == null) {
            return null;
        }
        return dev.EfraGroup.saphira.resource.ResourcePackGenerator.toHex(sha1);
    }

    /**
     * JSON servido em {@code /manifest.json} (versao, URL e tamanho),
     * ou {@code null} quando indisponivel.
     */
    public String getPackManifestJson() {
        return plugin.getResourcePackDelivery().manifestJson();
    }
}
