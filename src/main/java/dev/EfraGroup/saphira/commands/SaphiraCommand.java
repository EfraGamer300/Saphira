package dev.EfraGroup.saphira.commands;

import dev.EfraGroup.saphira.emoji.TextureDownloader;
import dev.EfraGroup.saphira.emoji.TextureFiles;
import java.io.IOException;
import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import dev.EfraGroup.saphira.resource.ResourcePackDelivery;
import dev.EfraGroup.saphira.resource.ResourcePackGenerator;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SaphiraCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
        "gui", "list", "info", "search", "categories", "add", "pack", "reload", "give"
    );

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

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload":
                if (!hasAdmin(sender)) return true;
                plugin.reload();
                sender.sendMessage(ChatColor.GREEN + "Saphira recarregado!");
                sender.sendMessage(ChatColor.GRAY + "Emojis: " + plugin.getEmojiRegistry().getEmojiCount() +
                    " | pack: " + describePackState());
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
                if (!hasAdmin(sender)) return true;
                return generatePack(sender);

            case "add":
                if (!hasAdmin(sender)) return true;
                return addEmoji(sender, args);

            case "gui":
            case "menu":
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Apenas jogadores!");
                    return true;
                }
                player.getScheduler().run(plugin, task -> plugin.getGuiListener().openMain(player), null);
                return true;

            default:
                sendHelp(sender);
                return true;
        }
    }

    private boolean hasAdmin(CommandSender sender) {
        if (sender.hasPermission("saphira.admin")) return true;
        sender.sendMessage(ChatColor.RED + "Sem permissao!");
        return false;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Saphira ===");
        sender.sendMessage(ChatColor.YELLOW + "/saphira gui" + ChatColor.WHITE + " - Abrir menu de emojis");
        sender.sendMessage(ChatColor.YELLOW + "/saphira list [categoria]" + ChatColor.WHITE + " - Listar emojis");
        sender.sendMessage(ChatColor.YELLOW + "/saphira info <emoji>" + ChatColor.WHITE + " - Info do emoji");
        sender.sendMessage(ChatColor.YELLOW + "/saphira categories" + ChatColor.WHITE + " - Listar categorias");
        sender.sendMessage(ChatColor.YELLOW + "/saphira search <query>" + ChatColor.WHITE + " - Buscar emoji");
        if (sender.hasPermission("saphira.admin")) {
            sender.sendMessage(ChatColor.YELLOW + "/saphira reload" + ChatColor.WHITE + " - Recarregar config e emojis");
            sender.sendMessage(ChatColor.YELLOW + "/saphira pack" + ChatColor.WHITE + " - Cadastrar PNGs, gerar e enviar o pack");
            sender.sendMessage(ChatColor.YELLOW + "/saphira add <nome> <url> [categoria]" + ChatColor.WHITE + " - Adicionar por link");
        }
    }

    /* ========================================================
     *  PACK
     * ======================================================== */

    private boolean addEmoji(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Use: /saphira add <nome> <url> [categoria]");
            return true;
        }
        String id = TextureFiles.toId(args[1]);
        if (id.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Nome invalido: use letras ou numeros.");
            return true;
        }
        String category = args.length > 3 ? TextureFiles.toId(args[3]) : "";

        sender.sendMessage(ChatColor.YELLOW + "Baixando textura...");
        plugin.getServer().getAsyncScheduler().runNow(plugin, task -> {
            try {
                plugin.getEmojiRegistry().addTexture(id, category, TextureDownloader.download(args[2]));
            } catch (IOException | IllegalArgumentException e) {
                reply(sender, ChatColor.RED + "Nao foi possivel adicionar: " + e.getMessage());
                return;
            }
            reply(sender, ChatColor.GREEN + "Emoji :" + id + ": cadastrado.");
            generatePack(sender);
        });
        return true;
    }

    private void reply(CommandSender sender, String message) {
        plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> sender.sendMessage(message));
    }

    private boolean generatePack(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "Gerando resource pack...");
        plugin.getServer().getAsyncScheduler().runNow(plugin, task -> {
            plugin.getEmojiRegistry().loadEmojis();
            ResourcePackGenerator generator = plugin.getResourcePackGenerator();
            ResourcePackGenerator.ResourcePackResult result = generator.generate();
            plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> {
                plugin.getResourcePackDelivery().refresh();
                sender.sendMessage(ChatColor.GREEN + "✓ Resource pack gerado e distribuido.");
                for (String line : plugin.getResourcePackDelivery().describe()) {
                    sender.sendMessage(ChatColor.GRAY + "  " + line);
                }
                if (result.hasMissingTextures()) {
                    sender.sendMessage(ChatColor.YELLOW + "⚠ Sem textura em plugins/Saphira/textures: " +
                        ChatColor.WHITE + String.join(", ", result.missingTextures()));
                    sender.sendMessage(ChatColor.GRAY + "  Esses emojis nao aparecem ate a PNG existir.");
                }
                if (!result.animatedEmojis().isEmpty()) {
                    sender.sendMessage(ChatColor.YELLOW + "⚠ Emojis animated nao animam em font bitmap do vanilla: " +
                        ChatColor.WHITE + String.join(", ", result.animatedEmojis()));
                }
            });
        });
        return true;
    }

    private String describePackState() {
        ResourcePackDelivery delivery = plugin.getResourcePackDelivery();
        String url = delivery.getUrl();
        return url == null ? "nenhuma URL configurada" : url;
    }

    /* ========================================================
     *  LISTAGENS
     * ======================================================== */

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
            String texture = plugin.getEmojiRegistry().hasTexture(emoji) ? "" : ChatColor.RED + " [sem textura]";
            sender.sendMessage(
                ChatColor.WHITE + emoji.getCharacter() + " " + emoji.getCode() +
                ChatColor.GRAY + " " + emoji.getId() + texture
            );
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
            sender.sendMessage(
                ChatColor.WHITE + emoji.getCharacter() + " " + emoji.getCode() +
                ChatColor.GRAY + " " + emoji.getId()
            );
        }
        sender.sendMessage(ChatColor.GRAY + "Encontrados: " + results.size());
        return true;
    }

    private boolean emojiInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Use: /saphira info <emoji>");
            return true;
        }

        String query = args[1];
        Emoji emoji = plugin.getEmojiRegistry().getEmoji(query);
        if (emoji == null) {
            emoji = plugin.getEmojiRegistry().getEmojiByCode(query);
        }
        if (emoji == null) {
            sender.sendMessage(ChatColor.RED + "Emoji nao encontrado: " + query);
            return true;
        }

        boolean hasTexture = plugin.getEmojiRegistry().hasTexture(emoji);
        sender.sendMessage(ChatColor.GOLD + "=== " + emoji.getId() + " " + emoji.getCharacter() + " ===");
        sender.sendMessage(ChatColor.YELLOW + "Codigo: " + ChatColor.WHITE + emoji.getCode());
        sender.sendMessage(ChatColor.YELLOW + "Caractere: " + ChatColor.WHITE + "U+" +
            String.format("%04X", emoji.getCodepoint()) + ChatColor.GRAY + " (char no emojis.yml)");
        sender.sendMessage(ChatColor.YELLOW + "Categoria: " + ChatColor.WHITE + emoji.getCategory());
        sender.sendMessage(ChatColor.YELLOW + "Textura: " + ChatColor.WHITE +
            plugin.getEmojiRegistry().textureFileOf(emoji).getName() +
            (hasTexture ? ChatColor.GREEN + " ok" : ChatColor.RED + " ausente"));
        sender.sendMessage(ChatColor.YELLOW + "Tamanho: " + ChatColor.WHITE + emoji.getSize() + "x" + emoji.getSize());
        sender.sendMessage(ChatColor.YELLOW + "Animado: " + ChatColor.WHITE + (emoji.isAnimated() ? "Sim" : "Nao"));
        sender.sendMessage(ChatColor.YELLOW + "Brilho: " + ChatColor.WHITE + (emoji.isGlow() ? "Sim" : "Nao"));
        if (emoji.hasPermission()) {
            sender.sendMessage(ChatColor.YELLOW + "Permissao: " + ChatColor.WHITE + emoji.getPermission());
        }
        return true;
    }

    private boolean giveEmoji(CommandSender sender, String[] args) {
        sender.sendMessage(ChatColor.YELLOW + "O sistema de stickers (itens) ainda nao faz parte do plugin.");
        return true;
    }

    /* ========================================================
     *  TAB COMPLETE
     * ======================================================== */

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(SUBCOMMANDS, args[0]);
        }

        if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "list":
                    return filter(plugin.getEmojiRegistry().getCategories(), args[1]);
                case "info":
                case "give":
                    return filter(emojiIds(), args[1]);
                default:
                    return List.of();
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[2]);
        }
        return List.of();
    }

    private List<String> emojiIds() {
        List<String> ids = new ArrayList<>();
        for (Emoji emoji : plugin.getEmojiRegistry().getEmojis()) {
            ids.add(emoji.getId());
        }
        return ids;
    }

    private List<String> filter(List<String> options, String prefix) {
        String lower = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                result.add(option);
            }
        }
        return result;
    }
}
