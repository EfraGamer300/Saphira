package dev.EfraGroup.saphira.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

/**
 * Dono do inventario da GUI de emojis.
 *
 * <p>O estado do menu (pagina, categoria) e a acao de cada slot moram aqui dentro,
 * junto com o inventario, em vez de um {@code Map<UUID, String>} paralelo. Isso
 * resolve tres problemas da versao anterior: o estado sumia quando o
 * {@code InventoryCloseEvent} disparava ao trocar de pagina, o slot era descoberto
 * pelo nome do item (podia errar) e o clique so era cancelado se o titulo do
 * inventario contivesse "Emojis" - fora disso dava para pegar o item do menu.</p>
 */
public class EmojiMenuHolder implements InventoryHolder {

    public enum Type {
        CATEGORIES,
        EMOJIS
    }

    public static final String ACTION_CLOSE = "close";
    public static final String ACTION_BACK = "back";

    private final Type type;
    private final String category;
    private final int page;
    private final Map<Integer, String> actions = new HashMap<>();
    private Inventory inventory;

    public EmojiMenuHolder(Type type, String category, int page) {
        this.type = type;
        this.category = category;
        this.page = page;
    }

    public Type getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public int getPage() {
        return page;
    }

    /** Acao do slot: {@code category:<nome>}, {@code emoji:<id>}, {@code page:<n>}, back, close. */
    public void setAction(int slot, String action) {
        actions.put(slot, action);
    }

    public String getAction(int slot) {
        return actions.get(slot);
    }

    public static String categoryAction(String category) {
        return "category:" + category;
    }

    public static String emojiAction(String emojiId) {
        return "emoji:" + emojiId;
    }

    public static String pageAction(int page) {
        return "page:" + page;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }
}
