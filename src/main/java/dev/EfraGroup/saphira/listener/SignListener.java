package dev.EfraGroup.saphira.listener;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.EmojiManager;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;

/**
 * Emojis em placas: escrever {@code :heart:} numa placa (ou editar) grava o
 * caractere do emoji na linha.
 *
 * <p>Sem limite por linha: o anti-spam do chat nao faz sentido aqui e a placa ja
 * tem limite de 15 caracteres por linha, que o emoji so ajuda a cumprir (o codigo
 * {@code :heart:} vira 1 caractere).</p>
 */
public class SignListener implements Listener {

    private final Saphira plugin;

    public SignListener(Saphira plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSignChange(SignChangeEvent event) {
        if (!plugin.getConfigManager().isSignsEnabled()) return;

        Player player = event.getPlayer();
        if (!player.hasPermission("saphira.use")) return;

        int lines = event.lines().size();
        for (int index = 0; index < lines; index++) {
            Component line = event.line(index);
            if (line == null) continue;

            EmojiManager.ProcessResult result = plugin.getEmojiManager().processForSign(player, line, 0);
            if (result.changed()) {
                event.line(index, result.component());
            }
        }
    }
}
