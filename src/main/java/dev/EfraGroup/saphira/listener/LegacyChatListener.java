package dev.EfraGroup.saphira.listener;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.EmojiManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

/**
 * Compatibilidade com plugins de chat que consomem o evento legado (nChat).
 *
 * <p>O nChat le a mensagem do {@code AsyncPlayerChatEvent} e cancela/reenvia pelo
 * pipeline proprio dele, entao a troca feita no {@code AsyncChatEvent} (moderno)
 * nunca chega na mensagem final. Por isso, com o nChat instalado, a troca
 * acontece aqui, em {@code LOWEST} (antes do nChat ler), e o listener moderno
 * nem e registrado. Sem o nChat, so o moderno roda.</p>
 *
 * <p>A troca e em texto puro porque o evento legado so conhece String: o nChat
 * aplica cores/formato depois, e o caractere PUA passa intacto por ele.</p>
 */
@SuppressWarnings("deprecation")
public class LegacyChatListener implements Listener {

    private final Saphira plugin;

    public LegacyChatListener(Saphira plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!plugin.getConfigManager().isChatEnabled()) return;

        Player player = event.getPlayer();
        int limit = plugin.getConfigManager().getMaxEmojisPerMessage();

        Component input = Component.text(event.getMessage());
        EmojiManager.ProcessResult result = plugin.getEmojiManager().process(player, input, limit);
        if (result.changed()) {
            event.setMessage(PlainTextComponentSerializer.plainText().serialize(result.component()));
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
