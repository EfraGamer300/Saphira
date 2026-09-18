package dev.EfraGroup.saphira.listener;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.EmojiManager;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerEditBookEvent;
import org.bukkit.inventory.meta.BookMeta;

/**
 * Emojis em livros: quando o jogador fecha/assina o livro, o {@code :code:} das
 * paginas vira o caractere do emoji.
 */
public class BookListener implements Listener {

    private final Saphira plugin;

    public BookListener(Saphira plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBookEdit(PlayerEditBookEvent event) {
        if (!plugin.getConfigManager().isBooksEnabled()) return;

        Player player = event.getPlayer();
        if (!player.hasPermission("saphira.use")) return;

        BookMeta book = event.getNewBookMeta();
        int pages = book.getPages().size();
        if (pages == 0) return;

        boolean changed = false;
        for (int page = 1; page <= pages; page++) {
            Component component = book.page(page);
            if (component == null) continue;

            EmojiManager.ProcessResult result = plugin.getEmojiManager().process(player, component, 0);
            if (result.changed()) {
                book.page(page, result.component());
                changed = true;
            }
        }

        if (changed) {
            event.setNewBookMeta(book);
        }
    }
}
