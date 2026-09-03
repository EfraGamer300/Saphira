package dev.EfraGroup.saphira.gui;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class EmojiGUIListener implements Listener {

    private final Saphira plugin;
    private final EmojiGUI gui;
    private final Map<UUID, String> playerStates = new HashMap<>(); // player -> "main" ou "category:name"

    public EmojiGUIListener(Saphira plugin, EmojiGUI gui) {
        this.plugin = plugin;
        this.gui = gui;
    }

    /**
     * Abre o menu principal
     */
    public void openMain(Player player) {
        playerStates.put(player.getUniqueId(), "main");
        gui.openMainMenu(player);
    }

    /**
     * Abre uma categoria
     */
    public void openCategory(Player player, String category) {
        playerStates.put(player.getUniqueId(), "category:" + category);
        gui.openCategory(player, category);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String state = playerStates.get(player.getUniqueId());
        if (state == null) return;

        String title = event.getView().getTitle();

        // Verifica se é nossa GUI
        if (!title.contains("Emojis") && !title.contains("Categorias")) return;

        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        String itemName = clicked.getItemMeta().displayName().toString();

        if (state.equals("main")) {
            // Menu principal - clique em categoria
            handleMainMenuClick(player, event.getRawSlot(), itemName);
        } else if (state.startsWith("category:")) {
            // Menu de categoria - clique em emoji ou voltar
            String category = state.substring(9);
            handleCategoryClick(player, event.getRawSlot(), itemName, category);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        playerStates.remove(player.getUniqueId());
    }

    private void handleMainMenuClick(Player player, int slot, String itemName) {
        // Slot 4 é o info
        if (slot == 4) return;

        // Slots 9+ são categorias
        if (slot >= 9) {
            // Extrai nome da categoria do item
            String category = stripColor(itemName).toLowerCase().replace(" ", "_");
            openCategory(player, category);
        }
    }

    private void handleCategoryClick(Player player, int slot, String itemName, String category) {
        // Slot 4 é voltar
        if (slot == 4) {
            openMain(player);
            return;
        }

        // Slots 9+ são emojis
        if (slot >= 9) {
            String emojiId = stripColor(itemName).toLowerCase().replace(" ", "_");

            // Busca o emoji
            Emoji emoji = plugin.getEmojiRegistry().getEmoji(emojiId);
            if (emoji == null) return;

            // Verifica permissão
            if (!plugin.getEmojiManager().canUseEmoji(player, emoji)) {
                player.sendMessage("§cVocê não tem permissão para usar este emoji!");
                return;
            }

            // Copia o código do emoji pro chat
            player.closeInventory();
            player.sendMessage("§aEmoji copiado! Cole no chat: §f" + emoji.getCode());

            // Cola na mensagem atual (se possível)
            player.sendMessage("§7Dica: Use §f" + emoji.getCode() + " §7no chat!");
        }
    }

    /**
     * Remove cores do texto
     */
    private String stripColor(String text) {
        return text.replaceAll("[§&][0-9a-fk-orA-FK-OR]", "");
    }
}
