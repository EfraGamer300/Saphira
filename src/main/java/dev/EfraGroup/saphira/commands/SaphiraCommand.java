package dev.EfraGroup.saphira.commands;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class SaphiraCommand implements CommandExecutor {

    private final Saphira plugin;

    public SaphiraCommand(Saphira plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                if (!sender.hasPermission("saphira.admin")) {
                    sender.sendMessage(ChatColor.RED + "Sem permissao!");
                    return true;
                }
                plugin.reload();
                sender.sendMessage(ChatColor.GREEN + "Saphira recarregado!");
                return true;

            case "list":
                return listEmojis(sender, args);

            case "info":
                return emojiInfo(sender, args);

            case "give":
                return giveEmoji(sender, args);

            case "categories":
                return listCategories(sender);

            case "search":
                return searchEmojis(sender, args);

            case "pack":
                if (!sender.hasPermission("saphira.admin")) {
                    sender.sendMessage(ChatColor.RED + "Sem permissao!");
                    return true;
                }
                plugin.getResourcePackGenerator().generate();
                sender.sendMessage(ChatColor.GREEN + "Resource pack gerada!");
                return true;

            case "gui":
            case "menu":
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Apenas jogadores!");
                    return true;
                }
                plugin.getGuiListener().openMain(player);
                return true;

            default:
                sendHelp(sender);
                return true;
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Saphira ===");
        sender.sendMessage(ChatColor.YELLOW + "/saphira gui" + ChatColor.WHITE + " - Abrir menu de emojis");
        sender.sendMessage(ChatColor.YELLOW + "/saphira list [categoria]" + ChatColor.WHITE + " - Listar emojis");
        sender.sendMessage(ChatColor.YELLOW + "/saphira info <emoji>" + ChatColor.WHITE + " - Info do emoji");
        sender.sendMessage(ChatColor.YELLOW + "/saphira categories" + ChatColor.WHITE + " - Listar categorias");
        sender.sendMessage(ChatColor.YELLOW + "/saphira search <query>" + ChatColor.WHITE + " - Buscar emoji");
        if (sender.hasPermission("saphira.admin")) {
            sender.sendMessage(ChatColor.YELLOW + "/saphira reload" + ChatColor.WHITE + " - Recarregar");
            sender.sendMessage(ChatColor.YELLOW + "/saphira pack" + ChatColor.WHITE + " - Gerar resource pack");
        }
    }

    private boolean listEmojis(CommandSender sender, String[] args) {
        List<Emoji> emojis;
        if (args.length > 1) {
            emojis = plugin.getEmojiRegistry().getEmojisByCategory(args[1]);
            sender.sendMessage(ChatColor.GOLD + "=== Emojis: " + args[1] + " ===");
        } else {
            emojis = plugin.getEmojiRegistry().getEmojis();
            sender.sendMessage(ChatColor.GOLD + "=== Todos os Emojis ===");
        }

        for (Emoji emoji : emojis) {
            sender.sendMessage(ChatColor.WHITE + emoji.getCode() + " " + ChatColor.GRAY + emoji.getId());
        }
        sender.sendMessage(ChatColor.GRAY + "Total: " + emojis.size());
        return true;
    }

    private boolean listCategories(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Categorias ===");
        for (String category : plugin.getEmojiRegistry().getCategories()) {
            int count = plugin.getEmojiRegistry().getEmojisByCategory(category).size();
            sender.sendMessage(ChatColor.YELLOW + category + ChatColor.GRAY + " (" + count + ")");
        }
        return true;
    }

    private boolean searchEmojis(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Use: /saphira search <termo>");
            return true;
        }
        String query = args[1];
        List<Emoji> results = plugin.getEmojiRegistry().searchEmojis(query);
        sender.sendMessage(ChatColor.GOLD + "=== Busca: " + query + " ===");
        for (Emoji emoji : results) {
            sender.sendMessage(ChatColor.WHITE + emoji.getCode() + " " + ChatColor.GRAY + emoji.getId());
        }
        sender.sendMessage(ChatColor.GRAY + "Encontrados: " + results.size());
        return true;
    }

    private boolean emojiInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Use: /saphira info <emoji>");
            return true;
        }
        String emojiId = args[1];
        // Remove : if present
        if (emojiId.startsWith(":") && emojiId.endsWith(":")) {
            emojiId = emojiId.substring(1, emojiId.length() - 1);
        }
        Emoji emoji = plugin.getEmojiRegistry().getEmoji(emojiId);
        if (emoji == null) {
            emoji = plugin.getEmojiRegistry().getEmojiByCode(":" + emojiId + ":");
        }
        if (emoji == null) {
            sender.sendMessage(ChatColor.RED + "Emoji nao encontrado: " + args[1]);
            return true;
        }
        sender.sendMessage(ChatColor.GOLD + "=== " + emoji.getId() + " ===");
        sender.sendMessage(ChatColor.YELLOW + "Codigo: " + ChatColor.WHITE + emoji.getCode());
        sender.sendMessage(ChatColor.YELLOW + "Categoria: " + ChatColor.WHITE + emoji.getCategory());
        sender.sendMessage(ChatColor.YELLOW + "Tamanho: " + ChatColor.WHITE + emoji.getSize() + "x" + emoji.getSize());
        sender.sendMessage(ChatColor.YELLOW + "Animado: " + ChatColor.WHITE + (emoji.isAnimated() ? "Sim" : "Nao"));
        sender.sendMessage(ChatColor.YELLOW + "Brilho: " + ChatColor.WHITE + (emoji.isGlow() ? "Sim" : "Nao"));
        return true;
    }

    private boolean giveEmoji(CommandSender sender, String[] args) {
        sender.sendMessage(ChatColor.YELLOW + "Sistema de give em desenvolvimento...");
        return true;
    }
}
