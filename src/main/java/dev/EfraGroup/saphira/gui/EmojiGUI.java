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

/**
 * GUI de emojis em duas telas: categorias e os emojis de uma categoria, com
 * paginacao.
 *
 * <p>Os itens usam {@link Component} de verdade: o codigo antigo escrevia
 * {@code Component.text("§e§lNome")}, e o Adventure nao interpreta {@code §} -
 * o jogador via um "§e§l" literal antes do nome.</p>
 */
public class EmojiGUI {

    private static final int ROWS = 6;
    private static final int CONTENT_START = 9;
    private static final int CONTENT_END = 45; // exclusivo
    private static final int PAGE_SIZE = CONTENT_END - CONTENT_START;

    private final Saphira plugin;
    private final EmojiManager emojiManager;

    public EmojiGUI(Saphira plugin, EmojiManager emojiManager) {
        this.plugin = plugin;
        this.emojiManager = emojiManager;
    }

    /* ========================================================
     *  TELAS
     * ======================================================== */

    public void openCategories(Player player, int page) {
        List<String> categories = new ArrayList<>(emojiManager.getCategories());
        int maxPage = maxPage(categories.size());
        int current = clamp(page, maxPage);

        EmojiMenuHolder holder = new EmojiMenuHolder(EmojiMenuHolder.Type.CATEGORIES, null, current);
        Inventory gui = create(holder, Component.text("Emojis").color(NamedTextColor.DARK_GRAY).decorate(TextDecoration.BOLD));

        decorateHeader(gui, player);

        int slot = CONTENT_START;
        for (String category : slice(categories, current)) {
            List<Emoji> emojis = emojiManager.getEmojisByCategory(category);
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(emojis.size() + " emoji(s)").color(NamedTextColor.GRAY));
            lore.add(Component.text("Clique para abrir").color(NamedTextColor.YELLOW));

            ItemStack item = item(
                materialForCategory(category),
                Component.text(capitalize(category)).color(NamedTextColor.WHITE).decorate(TextDecoration.BOLD),
                lore,
                false
            );
            holder.setAction(slot, EmojiMenuHolder.categoryAction(category));
            gui.setItem(slot, item);
            slot++;
        }

        decorateFooter(holder, gui, current, maxPage, false);
        player.openInventory(gui);
    }

    public void openCategory(Player player, String category, int page) {
        List<Emoji> emojis = emojiManager.getEmojisByCategory(category);
        int maxPage = maxPage(emojis.size());
        int current = clamp(page, maxPage);

        EmojiMenuHolder holder = new EmojiMenuHolder(EmojiMenuHolder.Type.EMOJIS, category, current);
        Inventory gui = create(
            holder,
            Component.text("Emojis - " + capitalize(category)).color(NamedTextColor.DARK_GRAY).decorate(TextDecoration.BOLD)
        );

        decorateHeader(gui, player);

        int slot = CONTENT_START;
        for (Emoji emoji : slice(emojis, current)) {
            boolean usable = emojiManager.canUseEmoji(player, emoji);
            boolean hasTexture = plugin.getEmojiRegistry().hasTexture(emoji);

            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Codigo: ").color(NamedTextColor.GRAY)
                .append(Component.text(emoji.getCode()).color(NamedTextColor.WHITE)));
            if (emoji.hasCustomName()) {
                lore.add(Component.text("ID: ").color(NamedTextColor.GRAY)
                    .append(Component.text(emoji.getId()).color(NamedTextColor.WHITE)));
            }
            lore.add(Component.text("Categoria: ").color(NamedTextColor.GRAY)
                .append(Component.text(capitalize(emoji.getCategory())).color(NamedTextColor.WHITE)));
            lore.add(Component.empty());

            if (!usable) {
                lore.add(Component.text("Sem permissao").color(NamedTextColor.RED));
                if (emoji.hasPermission()) {
                    lore.add(Component.text("Precisa: " + emoji.getPermission()).color(NamedTextColor.GRAY));
                }
            } else {
                lore.add(Component.text("Clique para inserir no chat").color(NamedTextColor.YELLOW));
            }
            if (!hasTexture) {
                lore.add(Component.text("Sem textura no pack (avise um admin)").color(NamedTextColor.RED));
            }

            Component name = Component.empty()
                .append(Component.text(emoji.getCharacter() + " "))
                .append(Component.text(emoji.getDisplayName()).color(usable ? NamedTextColor.WHITE : NamedTextColor.DARK_GRAY));

            ItemStack item = item(materialForEmoji(emoji), name, lore, usable && emoji.isGlow());
            holder.setAction(slot, EmojiMenuHolder.emojiAction(emoji.getId()));
            gui.setItem(slot, item);
            slot++;
        }

        decorateFooter(holder, gui, current, maxPage, true);
        player.openInventory(gui);
    }

    /* ========================================================
     *  PARTES FIXAS
     * ======================================================== */

    private void decorateHeader(Inventory gui, Player player) {
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, Component.text(" "), List.of(), false);
        for (int slot = 0; slot < CONTENT_START; slot++) {
            gui.setItem(slot, filler);
        }

        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Disponiveis para voce: ").color(NamedTextColor.GRAY)
            .append(Component.text(String.valueOf(emojiManager.countUsableEmojis(player))).color(NamedTextColor.GREEN)));
        lore.add(Component.text("Escreva ").color(NamedTextColor.GRAY)
            .append(Component.text(":codigo:").color(NamedTextColor.YELLOW))
            .append(Component.text(" no chat, placa, livro ou TAB.").color(NamedTextColor.GRAY)));

        gui.setItem(4, item(
            Material.PLAYER_HEAD,
            Component.text("Seus emojis").color(NamedTextColor.AQUA).decorate(TextDecoration.BOLD),
            lore,
            false
        ));
    }

    private void decorateFooter(EmojiMenuHolder holder, Inventory gui, int page, int maxPage, boolean hasBack) {
        ItemStack filler = item(Material.BLACK_STAINED_GLASS_PANE, Component.text(" "), List.of(), false);
        for (int slot = CONTENT_END; slot < ROWS * 9; slot++) {
            gui.setItem(slot, filler);
        }

        if (page > 0) {
            holder.setAction(45, EmojiMenuHolder.pageAction(page - 1));
            gui.setItem(45, item(
                Material.ARROW,
                Component.text("<- Anterior").color(NamedTextColor.YELLOW),
                List.of(Component.text("Pagina " + page).color(NamedTextColor.GRAY)),
                false
            ));
        }

        holder.setAction(46, EmojiMenuHolder.ACTION_CLOSE);
        gui.setItem(46, item(
            Material.BARRIER,
            Component.text("Fechar").color(NamedTextColor.RED),
            List.of(Component.text("Fecha o menu").color(NamedTextColor.GRAY)),
            false
        ));

        if (hasBack) {
            holder.setAction(48, EmojiMenuHolder.ACTION_BACK);
            gui.setItem(48, item(
                Material.HOPPER,
                Component.text("Voltar").color(NamedTextColor.YELLOW),
                List.of(Component.text("Volta para as categorias").color(NamedTextColor.GRAY)),
                false
            ));
        }

        gui.setItem(49, item(
            Material.PAPER,
            Component.text("Pagina " + (page + 1) + "/" + (maxPage + 1)).color(NamedTextColor.WHITE),
            List.of(Component.text("Use as setas para navegar").color(NamedTextColor.GRAY)),
            false
        ));

        if (page < maxPage) {
            holder.setAction(52, EmojiMenuHolder.pageAction(page + 1));
            gui.setItem(52, item(
                Material.ARROW,
                Component.text("Proxima ->").color(NamedTextColor.YELLOW),
                List.of(Component.text("Pagina " + (page + 2)).color(NamedTextColor.GRAY)),
                false
            ));
        }
    }

    private Inventory create(EmojiMenuHolder holder, Component title) {
        Inventory gui = Bukkit.createInventory(holder, ROWS * 9, title);
        holder.setInventory(gui);
        return gui;
    }

    /* ========================================================
     *  UTILIDADES
     * ======================================================== */

    private int maxPage(int total) {
        return Math.max(0, (total - 1) / PAGE_SIZE);
    }

    private int clamp(int page, int maxPage) {
        return Math.max(0, Math.min(page, maxPage));
    }

    private <T> List<T> slice(List<T> list, int page) {
        int from = Math.min(page * PAGE_SIZE, list.size());
        int to = Math.min(from + PAGE_SIZE, list.size());
        return list.subList(from, to);
    }

    private ItemStack item(Material material, Component name, List<Component> lore, boolean glint) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(name.decoration(TextDecoration.ITALIC, false));
            if (lore != null && !lore.isEmpty()) {
                List<Component> lines = new ArrayList<>();
                for (Component line : lore) {
                    lines.add(line.decoration(TextDecoration.ITALIC, false));
                }
                meta.lore(lines);
            }
            if (glint) {
                meta.setEnchantmentGlintOverride(true);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private Material materialForCategory(String category) {
        return switch (category.toLowerCase(java.util.Locale.ROOT)) {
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

    private Material materialForEmoji(Emoji emoji) {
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

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + text.substring(1);
    }
}
