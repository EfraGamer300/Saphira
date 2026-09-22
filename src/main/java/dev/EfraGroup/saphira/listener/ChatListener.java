package dev.EfraGroup.saphira.listener;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.EmojiManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Troca {@code :code:} pelos caracteres de emoji na mensagem do chat.
 *
 * <p>Usa o {@link AsyncChatEvent} do Paper (o {@code AsyncPlayerChatEvent} esta
 * obsoleto) e mexe apenas no {@code message()}, entao o formato do chat continua
 * sendo o do servidor: nome, cores e prefixos de outros plugins ficam intactos.</p>
 */
public class ChatListener implements Listener {

    private final Saphira plugin;

    public ChatListener(Saphira plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!plugin.getConfigManager().isChatEnabled()) return;

        Player player = event.getPlayer();
        int limit = plugin.getConfigManager().getMaxEmojisPerMessage();

        EmojiManager.ProcessResult result = plugin.getEmojiManager().process(player, event.message(), limit);
        if (result.changed()) {
            event.message(result.component());
        }

        if (result.overLimit() > 0 || result.denied() > 0) {
            int over = result.overLimit();
            int denied = result.denied();
            player.getScheduler().run(plugin, task -> {
                if (over > 0) {
                    player.sendMessage(
                        Component.text("Voce nao pode usar mais de " + limit + " emojis por mensagem.")
                            .color(NamedTextColor.RED)
                    );
                }
                if (denied > 0) {
                    player.sendMessage(
                        Component.text("Voce nao tem permissao para usar " + denied + " emoji(s) dessa mensagem.")
                            .color(NamedTextColor.RED)
                    );
                }
            }, null);
        }
    }
}
