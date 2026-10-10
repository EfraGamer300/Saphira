package dev.EfraGroup.saphira.listener;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.integration.WolfBridge;
import dev.EfraGroup.saphira.resource.ResourcePackDelivery;
import dev.EfraGroup.saphira.resource.ResourcePackGenerator;
import org.bukkit.entity.Player;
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

        Player player = event.getPlayer();
        if (!WolfBridge.isAvailable()) {
            delivery.send(player);
            return;
        }

        // Com o WolfPlugin instalado, espera o handshake do WolfMOD: quem ja
        // tem o pack atual em cache nao recebe o push (sem prompt, sem reload).
        int grace = plugin.getConfigManager().getModHandshakeGraceTicks();
        if (grace <= 0) {
            delivery.send(player);
            return;
        }
        plugin.getServer().getGlobalRegionScheduler().runDelayed(plugin, task -> {
            if (!player.isOnline()) return;
            byte[] sha1 = delivery.getSha1();
            String hex = sha1 == null ? null : ResourcePackGenerator.toHex(sha1);
            if (hex != null && WolfBridge.isModPackCurrent(player, hex)) {
                plugin.getLogger().info(
                    player.getName() + " ja tem o pack atual via WolfMOD; envio pulado.");
                return;
            }
            delivery.send(player);
        }, grace);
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
