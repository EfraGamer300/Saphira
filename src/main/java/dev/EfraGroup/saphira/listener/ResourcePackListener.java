package dev.EfraGroup.saphira.listener;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.resource.ResourcePackDelivery;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

/**
 * Envia o resource pack para quem entra e registra no console o que aconteceu com
 * ele (sem isso o admin so descobre que os emojis nao aparecem pelo jogador).
 */
public class ResourcePackListener implements Listener {

    private final Saphira plugin;

    public ResourcePackListener(Saphira plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.getConfigManager().isSendPackOnJoin()) return;

        ResourcePackDelivery delivery = plugin.getResourcePackDelivery();
        if (delivery == null) return;

        // send() ja agenda na thread do jogador; um tick de folga nao e necessario
        // porque o cliente so aceita o pack depois de entrar de fato.
        delivery.send(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onStatus(PlayerResourcePackStatusEvent event) {
        String name = event.getPlayer().getName();
        switch (event.getStatus()) {
            case SUCCESSFULLY_LOADED ->
                plugin.getLogger().info(name + " carregou o resource pack.");
            case DECLINED, DISCARDED ->
                plugin.getLogger().warning(
                    name + " recusou o resource pack - os emojis nao vao aparecer para ele."
                );
            case FAILED_DOWNLOAD, FAILED_RELOAD, INVALID_URL ->
                plugin.getLogger().warning(
                    name + " nao conseguiu baixar o resource pack (" + event.getStatus() +
                    "). Confira a URL e o SHA-1 em /saphira pack."
                );
            default -> {
                // ACCEPTED / DOWNLOADED: nada a reportar
            }
        }
    }
}
