package dev.EfraGroup.saphira.listener;

import dev.EfraGroup.saphira.Saphira;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatListener implements Listener {

    private final Saphira plugin;

    public ChatListener(Saphira plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!plugin.getConfigManager().isChatEnabled()) return;

        String message = event.getMessage();
        String processed = plugin.getEmojiManager().processChatMessage(event.getPlayer(), message);

        if (!message.equals(processed)) {
            event.setMessage(processed);
        }
    }
}
