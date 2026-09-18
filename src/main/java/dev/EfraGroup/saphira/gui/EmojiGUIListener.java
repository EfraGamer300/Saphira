package dev.EfraGroup.saphira.gui;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * Cliques da GUI de emojis.
 *
 * <p>Toda acao vem do {@link EmojiMenuHolder} (dono do inventario), entao o
 * listener nunca depende do titulo do menu nem do nome do item. O clique e sempre
 * cancelado enquanto o menu esta aberto, senao dava para arrastar os itens do menu
 * para o inventario.</p>
 */
public class EmojiGUIListener implements Listener {

    private final Saphira plugin;
    private final EmojiGUI gui;

    public EmojiGUIListener(Saphira plugin, EmojiGUI gui) {
        this.plugin = plugin;
        this.gui = gui;
    }

    public void openMain(Player player) {
        gui.openCategories(player, 0);
    }

    public void openCategory(Player player, String category) {
        gui.openCategory(player, category, 0);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof EmojiMenuHolder holder)) return;

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null) return;
        if (!event.getClickedInventory().equals(event.getView().getTopInventory())) return;

        handle(player, holder, event.getRawSlot());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof EmojiMenuHolder)) return;

        int topSize = event.getView().getTopInventory().getSize();
        boolean touchesMenu = event.getRawSlots().stream().anyMatch(slot -> slot < topSize);
        if (touchesMenu) {
            event.setCancelled(true);
        }
    }

    private void handle(Player player, EmojiMenuHolder holder, int slot) {
        String action = holder.getAction(slot);
        if (action == null) return;

        if (action.equals(EmojiMenuHolder.ACTION_CLOSE)) {
            player.closeInventory();
            return;
        }

        if (action.equals(EmojiMenuHolder.ACTION_BACK)) {
            gui.openCategories(player, holder.getPage());
            return;
        }

        if (action.startsWith("page:")) {
            int page = parseInt(action.substring("page:".length()), holder.getPage());
            if (holder.getType() == EmojiMenuHolder.Type.CATEGORIES) {
                gui.openCategories(player, page);
            } else {
                gui.openCategory(player, holder.getCategory(), page);
            }
            return;
        }

        if (action.startsWith("category:")) {
            gui.openCategory(player, action.substring("category:".length()), 0);
            return;
        }

        if (action.startsWith("emoji:")) {
            insertIntoChat(player, plugin.getEmojiRegistry().getEmoji(action.substring("emoji:".length())));
        }
    }

    /**
     * Coloca o emoji no chat: o componente enviado e clicavel e o cliente insere o
     * caractere na caixa de mensagem ({@code suggest_command}), que e o mais perto
     * que da para chegar de "copiar" sem API de clipboard no servidor.
     */
    private void insertIntoChat(Player player, Emoji emoji) {
        if (emoji == null) return;

        if (!plugin.getEmojiManager().canUseEmoji(player, emoji)) {
            player.sendMessage(Component.text("Voce nao tem permissao para usar este emoji.").color(NamedTextColor.RED));
            return;
        }

        player.closeInventory();

        Component clickable = Component.text(emoji.getCharacter())
            .clickEvent(ClickEvent.suggestCommand(emoji.getCharacter()))
            .hoverEvent(HoverEvent.showText(Component.text("Clique para inserir no chat")));

        player.sendMessage(
            Component.empty()
                .append(Component.text("Emoji: ").color(NamedTextColor.GRAY))
                .append(clickable)
                .append(Component.text("  <- clique para inserir no chat").color(NamedTextColor.DARK_GRAY))
        );
        player.sendMessage(
            Component.empty()
                .append(Component.text("Ou digite ").color(NamedTextColor.GRAY))
                .append(Component.text(emoji.getCode()).color(NamedTextColor.YELLOW))
                .append(Component.text(" na sua mensagem.").color(NamedTextColor.GRAY))
        );
    }

    private int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
