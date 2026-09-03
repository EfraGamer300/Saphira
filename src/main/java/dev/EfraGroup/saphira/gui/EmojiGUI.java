package dev.EfraGroup.saphira.gui;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import dev.EfraGroup.saphira.emoji.EmojiManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * GUI de seleção de emojis
 */
public class EmojiGUI {

    private final Saphira plugin;
    private final EmojiManager emojiManager;
    private static final String GUI_TITLE = "§8§lEmojis - Categoria: ";
    private static final int GUI_SIZE = 54;

    public EmojiGUI(Saphira plugin, EmojiManager emojiManager) {
        this.plugin = plugin;
        this.emojiManager = emojiManager;
    }

    /**
     * Abre a GUI principal de categorias
     */
    public void openMainMenu(Player player) {
        Set<String> categories = emojiManager.getCategories();
        int size = Math.min(54, ((categories.size() + 8) / 9) * 9 + 18);
        if (size < 27) size = 27;

        Inventory gui = Bukkit.createInventory(null, size, Component.text("§8§lCategorias de Emojis"));

        // Decoração
        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 9; i++) {
            gui.setItem(i, filler);
        }

        // Info
        ItemStack info = createItem(Material.PLAYER_HEAD,
                "§e§lSeus Emojis",
                "§7Você tem §a" + emojiManager.getUsableEmojis(player).size() + " §7emojis",
                "",
                "§7Clique em uma categoria abaixo!"
        );
        gui.setItem(4, info);

        // Categorias
        int slot = 9;
        for (String category : categories) {
            Material mat = getMaterialForCategory(category);
            List<Emoji> emojis = emojiManager.getEmojisByCategory(category);

            ItemStack categoryItem = createItem(mat,
                    "§f§l" + capitalize(category),
                    "§7" + emojis.size() + " emojis",
                    "",
                    "§eClique para ver!"
            );
            gui.setItem(slot++, categoryItem);
        }

        player.openInventory(gui);
    }

    /**
     * Abre a GUI de uma categoria específica
     */
    public void openCategory(Player player, String category) {
        List<Emoji> emojis = emojiManager.getEmojisByCategory(category);

        int rows = ((emojis.size() + 6) / 7) + 2;
        if (rows < 3) rows = 3;
        if (rows > 6) rows = 6;
        int size = rows * 9;

        Inventory gui = Bukkit.createInventory(null, size, Component.text(GUI_TITLE + capitalize(category)));

        // Decoração topo
        ItemStack filler = createItem(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 9; i++) {
            gui.setItem(i, filler);
        }

        // Botão voltar
        ItemStack back = createItem(Material.ARROW,
                "§c§l← Voltar",
                "§7Voltar para categorias"
        );
        gui.setItem(4, back);

        // Emojis
        int slot = 9;
        for (Emoji emoji : emojis) {
            boolean hasPermission = emojiManager.canUseEmoji(player, emoji);
            String prefix = hasPermission ? "§f" : "§c✘ ";

            List<String> lore = new ArrayList<>();
            lore.add("§7Código: §f" + emoji.getCode());
            lore.add("§7Categoria: §f" + capitalize(emoji.getCategory()));
            lore.add("");

            if (hasPermission) {
                lore.add("§eClique para copiar!");
            } else {
                lore.add("§cSem permissão!");
                if (emoji.hasPermission()) {
                    lore.add("§7Precisa: §f" + emoji.getPermission());
                }
            }

            ItemStack emojiItem = createItem(getMaterialForEmoji(emoji),
                    prefix + emoji.getId(),
                    lore.toArray(new String[0])
            );

            if (hasPermission && emoji.isGlow()) {
                emojiItem.addEnchantment(org.bukkit.enchantments.Enchantment.UNBREAKING, 1);
            }

            gui.setItem(slot++, emojiItem);

            if (slot >= size - 9) break;
        }

        // Decoração baixo
        for (int i = size - 9; i < size; i++) {
            if (gui.getItem(i) == null) {
                gui.setItem(i, filler);
            }
        }

        player.openInventory(gui);
    }

    /**
     * Cria um item com nome e lore
     */
    private ItemStack createItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text(name).decoration(TextDecoration.ITALIC, false));

        List<Component> loreComponents = new ArrayList<>();
        for (String line : lore) {
            loreComponents.add(Component.text(line).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(loreComponents);

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Retorna o material baseado na categoria
     */
    private Material getMaterialForCategory(String category) {
        return switch (category.toLowerCase()) {
            case "racing" -> Material.GOLDEN_HORSE_ARMOR;
            case "competition" -> Material.DIAMOND;
            case "actions" -> Material.IRON_SWORD;
            case "general" -> Material.PAPER;
            case "flags" -> Material.OAK_SIGN;
            case "vehicles" -> Material.MINECART;
            case "weather" -> Material.SUNFLOWER;
            case "faces" -> Material.PLAYER_HEAD;
            default -> Material.BOOK;
        };
    }

    /**
     * Retorna o material baseado no emoji
     */
    private Material getMaterialForEmoji(Emoji emoji) {
        return switch (emoji.getId()) {
            case "checkered_flag" -> Material.BLACK_WOOL;
            case "yellow_flag" -> Material.YELLOW_WOOL;
            case "red_flag" -> Material.RED_WOOL;
            case "green_flag" -> Material.GREEN_WOOL;
            case "trophy" -> Material.GOLD_INGOT;
            case "medal_gold" -> Material.GOLD_BLOCK;
            case "medal_silver" -> Material.IRON_BLOCK;
            case "medal_bronze" -> Material.COPPER_BLOCK;
            case "drift" -> Material.SADDLE;
            case "boost" -> Material.FIREWORK_ROCKET;
            case "heart" -> Material.RED_DYE;
            case "fire" -> Material.BLAZE_POWDER;
            case "star" -> Material.NETHER_STAR;
            case "check" -> Material.LIME_DYE;
            case "cross" -> Material.RED_DYE;
            default -> Material.PAPER;
        };
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}
