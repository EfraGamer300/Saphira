package dev.EfraGroup.saphira.commands;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import dev.EfraGroup.saphira.emoji.EmojiRegistry;
import dev.EfraGroup.saphira.emoji.TextureDownloader;
import dev.EfraGroup.saphira.emoji.TextureFiles;
import dev.EfraGroup.saphira.resource.ResourcePackDelivery;
import dev.EfraGroup.saphira.resource.ResourcePackGenerator;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Comandos do Saphira.
 *
 * <p>Comandos de gerenciamento (exigem {@code saphira.admin}):</p>
 * <pre>
 * /saphira emoji add &lt;id&gt; &lt;url&gt; [categoria] [nome...]
 * /saphira emoji remove &lt;id|:codigo:|nome&gt;
 * /saphira emoji name &lt;emoji&gt; &lt;nome|-&gt;
 * /saphira emoji category &lt;emoji&gt; &lt;categoria&gt;
 * /saphira emoji uncategory &lt;emoji&gt; [categoria]
 * /saphira category create &lt;nome&gt;
 * /saphira category delete &lt;nome&gt;
 * /saphira pack
 * /saphira reload
 * </pre>
 *
 * <p>Os nomes antigos {@code /saphira add} e {@code /saphira remove} continuam
 * funcionando como atalhos, mas nao aparecem mais na ajuda nem no tab complete.</p>
 */
public class SaphiraCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
        "gui", "list", "info", "search", "categories", "category", "emoji", "pack", "reload", "give"
    );
    private static final List<String> EMOJI_ACTIONS = List.of(
        "add", "remove", "name", "category", "uncategory"
    );
    private static final List<String> CATEGORY_ACTIONS = List.of("list", "create", "delete");

    private static final String ADD_USAGE =
        "Use: /saphira emoji add <nome> <url> [categoria] [nome personalizado]";
    private static final String REMOVE_USAGE = "Use: /saphira emoji remove <emoji>";
    private static final String NAME_USAGE = "Use: /saphira emoji name <emoji> <nome|->";
    private static final String CATEGORY_USAGE = "Use: /saphira emoji category <emoji> <categoria>";
    private static final String UNCATEGORY_USAGE = "Use: /saphira emoji uncategory <emoji> [categoria]";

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
                    " | categorias: " + plugin.getEmojiRegistry().getCategories().size() +
                    " | TAB: " + (plugin.getTabEmojiManager() != null && plugin.getTabEmojiManager().isRunning() ? "ativo" : "desligado") +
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

            case "category":
                return handleCategory(sender, args);

            case "search":
                return searchEmojis(sender, args);

            case "pack":
                if (!hasAdmin(sender)) return true;
                generatePackAsync(sender, true, List.of());
                return true;

            case "emoji":
                if (!hasAdmin(sender)) return true;
                return handleEmoji(sender, args);

            // Nomes antigos: continuam funcionando como atalhos, sem aparecer na ajuda.
            case "add":
                if (!hasAdmin(sender)) return true;
                if (args.length < 3) return usage(sender, ADD_USAGE);
                return addEmojiFlow(
                    sender, args[1], args[2],
                    categoryArg(args, 3),
                    nameArg(args, 4)
                );

            case "remove":
            case "delete":
            case "del":
                if (!hasAdmin(sender)) return true;
                if (args.length < 2) return usage(sender, REMOVE_USAGE);
                return removeEmojiFlow(sender, args[1]);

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

    private boolean usage(CommandSender sender, String message) {
        sender.sendMessage(ChatColor.RED + message);
        return true;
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
        sender.sendMessage(ChatColor.YELLOW + "/saphira search <termos>" + ChatColor.WHITE +
            " - Buscar emoji (nome, id, :codigo:, cat:categoria, nome:..., id:..., code:...)");
        if (sender.hasPermission("saphira.admin")) {
            sender.sendMessage(ChatColor.GOLD + "--- Admin ---");
            sender.sendMessage(ChatColor.YELLOW + "/saphira emoji add <nome> <url> [categoria] [nome]" +
                ChatColor.WHITE + " - Adicionar emoji por URL");
            sender.sendMessage(ChatColor.YELLOW + "/saphira emoji remove <emoji>" +
                ChatColor.WHITE + " - Excluir emoji (id, :codigo: ou nome)");
            sender.sendMessage(ChatColor.YELLOW + "/saphira emoji name <emoji> <nome|->" +
                ChatColor.WHITE + " - Definir/limpar nome personalizado");
            sender.sendMessage(ChatColor.YELLOW + "/saphira emoji category <emoji> <categoria>" +
                ChatColor.WHITE + " - Colocar emoji numa categoria");
            sender.sendMessage(ChatColor.YELLOW + "/saphira emoji uncategory <emoji> [categoria]" +
                ChatColor.WHITE + " - Voltar o emoji para 'general'");
            sender.sendMessage(ChatColor.YELLOW + "/saphira category create <nome>" +
                ChatColor.WHITE + " - Criar categoria personalizada");
            sender.sendMessage(ChatColor.YELLOW + "/saphira category delete <nome>" +
                ChatColor.WHITE + " - Excluir categoria (emojis vao para 'general')");
            sender.sendMessage(ChatColor.YELLOW + "/saphira reload" + ChatColor.WHITE + " - Recarregar config e emojis");
            sender.sendMessage(ChatColor.YELLOW + "/saphira pack" + ChatColor.WHITE +
                " - Cadastrar PNGs, gerar e enviar o pack");
        }
    }

    /* ========================================================
     *  EMOJI (add / remove / name / category / uncategory)
     * ======================================================== */

    private boolean handleEmoji(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sendEmojiUsage(sender);
            return true;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "add":
            case "adicionar":
                if (args.length < 4) return usage(sender, ADD_USAGE);
                return addEmojiFlow(sender, args[2], args[3], categoryArg(args, 4), nameArg(args, 5));

            case "remove":
            case "delete":
            case "del":
            case "remover":
            case "excluir":
                if (args.length < 3) return usage(sender, REMOVE_USAGE);
                return removeEmojiFlow(sender, args[2]);

            case "name":
            case "nome":
            case "rename":
                if (args.length < 4) return usage(sender, NAME_USAGE);
                return setNameFlow(sender, args[2], joinArgs(args, 3));

            case "category":
            case "categoria":
                if (args.length < 4) return usage(sender, CATEGORY_USAGE);
                return addToCategoryFlow(sender, args[2], joinArgs(args, 3));

            case "uncategory":
            case "uncategoria":
                if (args.length < 3) return usage(sender, UNCATEGORY_USAGE);
                return removeFromCategoryFlow(sender, args[2], args.length > 3 ? joinArgs(args, 3) : null);

            default:
                sendEmojiUsage(sender);
                return true;
        }
    }

    private void sendEmojiUsage(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Saphira - emojis ===");
        sender.sendMessage(ChatColor.YELLOW + "/saphira emoji add <nome> <url> [categoria] [nome]" +
            ChatColor.GRAY + " - use '-' para pular a categoria");
        sender.sendMessage(ChatColor.YELLOW + "/saphira emoji remove <emoji>" +
            ChatColor.GRAY + " - aceita id, :codigo: ou nome personalizado");
        sender.sendMessage(ChatColor.YELLOW + "/saphira emoji name <emoji> <nome|->");
        sender.sendMessage(ChatColor.YELLOW + "/saphira emoji category <emoji> <categoria>");
        sender.sendMessage(ChatColor.YELLOW + "/saphira emoji uncategory <emoji> [categoria]");
    }

    /**
     * Fluxo do antigo /saphira add: valida nome/categoria/conflitos, baixa a
     * PNG em thread assincrona, grava em textures/, registra no emojis.yml,
     * regenera o pack e atualiza TAB/placeholders.
     */
    private boolean addEmojiFlow(CommandSender sender, String rawId, String url, String rawCategory, String customName) {
        EmojiRegistry registry = plugin.getEmojiRegistry();
        String id = TextureFiles.toId(rawId);
        if (id.isEmpty()) {
            return usage(sender, "Nome invalido: use letras ou numeros.");
        }
        if (url == null || url.isBlank()) {
            return usage(sender, "Informe a URL da imagem (http ou https).");
        }
        String category = rawCategory == null || rawCategory.isBlank() ? null : rawCategory;
        String name = customName == null || customName.isBlank() ? null : customName;

        // Valida antes de baixar: nao gasta download com nome repetido/invalido.
        String problem = registry.describeAddProblem(id, category, name);
        if (problem != null) {
            return usage(sender, "Nao foi possivel adicionar: " + problem);
        }

        String trimmedUrl = url.trim();
        sender.sendMessage(ChatColor.YELLOW + "Baixando textura de " + trimmedUrl + "...");
        plugin.getServer().getAsyncScheduler().runNow(plugin, task -> {
            Emoji emoji;
            try {
                byte[] data = TextureDownloader.download(trimmedUrl);
                emoji = registry.addEmoji(id, category, name, data);
            } catch (IOException | IllegalArgumentException e) {
                reply(sender, ChatColor.RED + "Nao foi possivel adicionar: " + e.getMessage());
                return;
            } catch (RuntimeException e) {
                reply(sender, ChatColor.RED + "Nao foi possivel adicionar: " + e.getMessage());
                return;
            }

            String success = ChatColor.GREEN + "Emoji " + emoji.getCode() + " (" + emoji.getId() + ") adicionado." +
                ChatColor.GRAY + " Categoria: " + emoji.getCategory() +
                (emoji.hasCustomName() ? " | Nome: " + emoji.getCustomName() : "");
            plugin.getServer().getGlobalRegionScheduler().execute(plugin, () ->
                generatePackAsync(sender, false, List.of(success)));
        });
        return true;
    }

    private boolean removeEmojiFlow(CommandSender sender, String query) {
        EmojiRegistry registry = plugin.getEmojiRegistry();
        Emoji emoji = registry.resolveEmoji(query);
        if (emoji == null) {
            sender.sendMessage(ChatColor.RED + "Emoji nao encontrado: " + query +
                ChatColor.GRAY + " (use o id, :codigo: ou o nome personalizado)");
            return true;
        }

        EmojiRegistry.RemoveResult result;
        try {
            result = registry.removeEmoji(emoji.getId());
        } catch (RuntimeException e) {
            sender.sendMessage(ChatColor.RED + "Nao foi possivel remover: " + e.getMessage());
            return true;
        }
        if (result == null) {
            sender.sendMessage(ChatColor.RED + "Emoji nao encontrado: " + query);
            return true;
        }

        String success = ChatColor.GREEN + "Emoji " + result.emoji().getCode() + " (" + result.emoji().getId() +
            ") removido." + ChatColor.GRAY + " " + result.textureNote() + ".";
        generatePackAsync(sender, false, List.of(success));
        return true;
    }

    private boolean setNameFlow(CommandSender sender, String query, String rawName) {
        String name = rawName == null || "-".equals(rawName.trim()) ? null : rawName;
        try {
            Emoji emoji = plugin.getEmojiRegistry().setCustomName(query, name);
            sender.sendMessage(ChatColor.GREEN + "Emoji " + emoji.getId() + ": nome personalizado " +
                (emoji.hasCustomName()
                    ? "definido como '" + emoji.getCustomName() + "'."
                    : "removido (volta a usar o id)."));
        } catch (IllegalArgumentException | IllegalStateException e) {
            sender.sendMessage(ChatColor.RED + e.getMessage());
            return true;
        }
        plugin.refreshEmojiConsumers();
        return true;
    }

    private boolean addToCategoryFlow(CommandSender sender, String query, String rawCategory) {
        try {
            EmojiRegistry.CategoryAssignResult result =
                plugin.getEmojiRegistry().addEmojiToCategory(query, rawCategory);
            if (!result.changed()) {
                sender.sendMessage(ChatColor.YELLOW + "O emoji " + result.emoji().getId() +
                    " ja esta na categoria '" + result.category() + "'.");
            } else {
                sender.sendMessage(ChatColor.GREEN + "Emoji " + result.emoji().getId() +
                    " agora esta na categoria '" + result.category() + "'." +
                    (result.createdCategory() ? ChatColor.GRAY + " (categoria criada)" : ""));
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            sender.sendMessage(ChatColor.RED + e.getMessage());
        }
        return true;
    }

    private boolean removeFromCategoryFlow(CommandSender sender, String query, String rawCategory) {
        try {
            EmojiRegistry.CategoryAssignResult result =
                plugin.getEmojiRegistry().removeEmojiFromCategory(query, rawCategory);
            sender.sendMessage(ChatColor.GREEN + "Emoji " + result.emoji().getId() +
                " voltou para a categoria 'general'.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            sender.sendMessage(ChatColor.RED + e.getMessage());
        }
        return true;
    }

    /* ========================================================
     *  CATEGORIAS
     * ======================================================== */

    private boolean handleCategory(CommandSender sender, String[] args) {
        if (args.length < 2) {
            return listCategories(sender);
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            case "list":
            case "listar":
                return listCategories(sender);

            case "create":
            case "add":
            case "criar":
                if (!hasAdmin(sender)) return true;
                if (args.length < 3) return usage(sender, "Use: /saphira category create <nome>");
                try {
                    String created = plugin.getEmojiRegistry().createCategory(joinArgs(args, 2));
                    sender.sendMessage(ChatColor.GREEN + "Categoria '" + created + "' criada.");
                } catch (IllegalArgumentException | IllegalStateException e) {
                    sender.sendMessage(ChatColor.RED + e.getMessage());
                }
                return true;

            case "delete":
            case "del":
            case "remove":
            case "excluir":
                if (!hasAdmin(sender)) return true;
                if (args.length < 3) return usage(sender, "Use: /saphira category delete <nome>");
                try {
                    EmojiRegistry.CategoryDeleteResult result =
                        plugin.getEmojiRegistry().deleteCategory(joinArgs(args, 2));
                    sender.sendMessage(ChatColor.GREEN + "Categoria '" + result.category() + "' excluida." +
                        (result.movedEmojis() > 0
                            ? ChatColor.GRAY + " " + result.movedEmojis() + " emoji(s) movido(s) para 'general'."
                            : ""));
                } catch (IllegalArgumentException | IllegalStateException e) {
                    sender.sendMessage(ChatColor.RED + e.getMessage());
                }
                return true;

            default:
                return usage(sender, "Use: /saphira category <list|create|delete> [nome]");
        }
    }

    private boolean listCategories(CommandSender sender) {
        EmojiRegistry registry = plugin.getEmojiRegistry();
        sender.sendMessage(ChatColor.GOLD + "=== Categorias ===");
        for (String category : registry.getCategories()) {
            int count = registry.getEmojisByCategory(category).size();
            sender.sendMessage(ChatColor.YELLOW + category + ChatColor.GRAY + " (" + count +
                (count == 0 ? ", vazia" : "") + ")");
        }
        return true;
    }

    /* ========================================================
     *  PACK
     * ======================================================== */

    /**
     * Gera o pack em thread assincrona e, de volta na thread global, atualiza
     * a entrega/URL, os placeholders %img_%, o TAB e responde ao remetente.
     *
     * @param reloadRegistry true para reescanear o emojis.yml/textures antes (comando /saphira pack)
     * @param preLines       mensagens de sucesso para enviar antes de comecar
     */
    private void generatePackAsync(CommandSender sender, boolean reloadRegistry, List<String> preLines) {
        for (String line : preLines) {
            sender.sendMessage(line);
        }
        sender.sendMessage(ChatColor.YELLOW + "Gerando resource pack...");
        plugin.getServer().getAsyncScheduler().runNow(plugin, task -> {
            if (reloadRegistry) {
                plugin.getEmojiRegistry().loadEmojis();
            }
            ResourcePackGenerator generator = plugin.getResourcePackGenerator();
            ResourcePackGenerator.ResourcePackResult result;
            try {
                result = generator.generate();
            } catch (Throwable throwable) {
                reply(sender, ChatColor.RED + "Falha ao gerar resource pack: " + throwable.getMessage());
                return;
            }

            // refresh() faz IO (zip/Geyser) e agenda o reenvio no scheduler global;
            // fica aqui na thread async para nao segurar a thread global.
            boolean distributed = true;
            String refreshError = null;
            try {
                plugin.getResourcePackDelivery().refresh();
            } catch (Throwable throwable) {
                distributed = false;
                refreshError = throwable.getMessage();
            }
            final boolean ok = distributed;
            final String failure = refreshError;

            plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> {
                plugin.refreshEmojiConsumers();

                if (ok) {
                    sender.sendMessage(ChatColor.GREEN + "Resource pack gerado e distribuido.");
                } else {
                    sender.sendMessage(ChatColor.YELLOW + "Resource pack gerado, mas falhou ao distribuir: " +
                        ChatColor.WHITE + failure);
                }
                for (String line : plugin.getResourcePackDelivery().describe()) {
                    sender.sendMessage(ChatColor.GRAY + "  " + line);
                }
                if (result != null) {
                    if (result.hasMissingTextures()) {
                        sender.sendMessage(ChatColor.YELLOW + "Sem textura em plugins/Saphira/textures: " +
                            ChatColor.WHITE + String.join(", ", result.missingTextures()));
                        sender.sendMessage(ChatColor.GRAY + "  Esses emojis nao aparecem ate a PNG existir.");
                    }
                    if (!result.animatedEmojis().isEmpty()) {
                        sender.sendMessage(ChatColor.YELLOW + "Emojis animated nao animam em font bitmap do vanilla: " +
                            ChatColor.WHITE + String.join(", ", result.animatedEmojis()));
                    }
                }
            });
        });
    }

    private void reply(CommandSender sender, String message) {
        plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> sender.sendMessage(message));
    }

    private String describePackState() {
        ResourcePackDelivery delivery = plugin.getResourcePackDelivery();
        String url = delivery.getUrl();
        return url == null ? "nenhuma URL configurada" : url;
    }

    /* ========================================================
     *  LISTAGENS / BUSCA / INFO
     * ======================================================== */

    private boolean listEmojis(CommandSender sender, String[] args) {
        EmojiRegistry registry = plugin.getEmojiRegistry();
        List<Emoji> emojis;
        if (args.length > 1) {
            String category = joinArgs(args, 1);
            emojis = registry.getEmojisByCategory(category);
            sender.sendMessage(ChatColor.GOLD + "=== Emojis: " + category + " ===");
        } else {
            emojis = registry.getEmojis();
            sender.sendMessage(ChatColor.GOLD + "=== Todos os Emojis ===");
        }

        for (Emoji emoji : emojis) {
            String texture = registry.hasTexture(emoji) ? "" : ChatColor.RED + " [sem textura]";
            String name = emoji.hasCustomName() ? ChatColor.GRAY + " \"" + emoji.getCustomName() + "\"" : "";
            sender.sendMessage(
                ChatColor.WHITE + emoji.getCharacter() + " " + emoji.getCode() +
                ChatColor.GRAY + " " + emoji.getId() + name +
                ChatColor.DARK_GRAY + " [" + emoji.getCategory() + "]" + texture
            );
        }
        sender.sendMessage(ChatColor.GRAY + "Total: " + emojis.size());
        return true;
    }

    private boolean searchEmojis(CommandSender sender, String[] args) {
        if (args.length < 2) {
            return usage(sender,
                "Use: /saphira search <termos>  (ex: coracao, cat:racing, id:flag, code:heart, nome:coracao)");
        }
        String query = joinArgs(args, 1);
        List<Emoji> results = plugin.getEmojiRegistry().searchEmojis(query);
        sender.sendMessage(ChatColor.GOLD + "=== Busca: " + query + " ===");
        if (results.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "Nenhum emoji encontrado.");
            return true;
        }
        for (Emoji emoji : results) {
            String name = emoji.hasCustomName() ? " \"" + emoji.getCustomName() + "\"" : "";
            sender.sendMessage(
                ChatColor.WHITE + emoji.getCharacter() + " " + emoji.getCode() +
                ChatColor.GRAY + " " + emoji.getId() + name +
                ChatColor.DARK_GRAY + " [" + emoji.getCategory() + "]"
            );
        }
        sender.sendMessage(ChatColor.GRAY + "Encontrados: " + results.size());
        return true;
    }

    private boolean emojiInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            return usage(sender, "Use: /saphira info <emoji>");
        }

        String query = joinArgs(args, 1);
        EmojiRegistry registry = plugin.getEmojiRegistry();
        Emoji emoji = registry.resolveEmoji(query);
        if (emoji == null) {
            sender.sendMessage(ChatColor.RED + "Emoji nao encontrado: " + query +
                ChatColor.GRAY + " (use o id, :codigo: ou o nome personalizado)");
            return true;
        }

        boolean hasTexture = registry.hasTexture(emoji);
        java.io.File textureFile = registry.textureFileOf(emoji);
        String textureName = textureFile == null ? "-" : textureFile.getName();
        String relative = textureFile == null ? "-" : relativeTexturePath(registry, textureFile);

        sender.sendMessage(ChatColor.GOLD + "=== " + emoji.getId() + " " + emoji.getCharacter() + " ===");
        sender.sendMessage(ChatColor.YELLOW + "Codigo: " + ChatColor.WHITE + emoji.getCode());
        if (emoji.hasCustomName()) {
            sender.sendMessage(ChatColor.YELLOW + "Nome personalizado: " + ChatColor.WHITE + emoji.getCustomName());
        }
        sender.sendMessage(ChatColor.YELLOW + "Caractere: " + ChatColor.WHITE + "U+" +
            String.format("%04X", emoji.getCodepoint()) + ChatColor.GRAY + " (char no emojis.yml)");
        sender.sendMessage(ChatColor.YELLOW + "Categoria: " + ChatColor.WHITE + emoji.getCategory());
        sender.sendMessage(ChatColor.YELLOW + "Textura: " + ChatColor.WHITE + relative +
            (hasTexture ? ChatColor.GREEN + " ok" : ChatColor.RED + " ausente (" + textureName + ")"));
        sender.sendMessage(ChatColor.YELLOW + "Tamanho: " + ChatColor.WHITE + emoji.getSize() + "x" + emoji.getSize());
        sender.sendMessage(ChatColor.YELLOW + "Animado: " + ChatColor.WHITE + (emoji.isAnimated() ? "Sim" : "Nao"));
        sender.sendMessage(ChatColor.YELLOW + "Brilho: " + ChatColor.WHITE + (emoji.isGlow() ? "Sim" : "Nao"));
        if (emoji.hasPermission()) {
            sender.sendMessage(ChatColor.YELLOW + "Permissao: " + ChatColor.WHITE + emoji.getPermission());
        }
        return true;
    }

    private String relativeTexturePath(EmojiRegistry registry, java.io.File file) {
        try {
            return registry.getTextureFolder().toPath().toAbsolutePath()
                .relativize(file.toPath().toAbsolutePath()).toString().replace('\\', '/');
        } catch (RuntimeException e) {
            return file.getName();
        }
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

        String root = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            switch (root) {
                case "emoji":
                    return filter(EMOJI_ACTIONS, args[1]);
                case "category":
                    return filter(CATEGORY_ACTIONS, args[1]);
                case "list":
                    return filter(plugin.getEmojiRegistry().getCategories(), args[1]);
                case "info":
                case "give":
                case "remove":
                case "delete":
                case "del":
                    return filter(emojiIdentifiers(), args[1]);
                default:
                    return List.of();
            }
        }

        if (root.equals("emoji")) {
            String action = args[1].toLowerCase(Locale.ROOT);
            if (args.length == 3) {
                switch (action) {
                    case "remove", "delete", "del", "remover", "excluir":
                    case "name", "nome", "rename":
                    case "category", "categoria":
                    case "uncategory", "uncategoria":
                        return filter(emojiIdentifiers(), args[2]);
                    default:
                        return List.of();
                }
            }
            if (args.length == 4) {
                switch (action) {
                    case "category", "categoria":
                    case "uncategory", "uncategoria":
                        return filter(plugin.getEmojiRegistry().getCategories(), args[3]);
                    default:
                        return List.of();
                }
            }
            if (args.length == 5 && (action.equals("add") || action.equals("adicionar"))) {
                // /saphira emoji add <id> <url> <categoria> [nome]
                return filter(plugin.getEmojiRegistry().getCategories(), args[4]);
            }
            return List.of();
        }

        if ((root.equals("add")) && args.length == 4) {
            return filter(plugin.getEmojiRegistry().getCategories(), args[3]);
        }

        if (args.length == 3 && root.equals("give")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[2]);
        }
        return List.of();
    }

    /** Ids, codigos e nomes personalizados (sem espacos) para o tab complete. */
    private List<String> emojiIdentifiers() {
        List<String> options = new ArrayList<>();
        for (Emoji emoji : plugin.getEmojiRegistry().getEmojis()) {
            options.add(emoji.getId());
            if (emoji.hasCustomName() && !emoji.getCustomName().contains(" ")) {
                options.add(emoji.getCustomName());
            }
        }
        return options;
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

    /* ========================================================
     *  ARGS
     * ======================================================== */

    /** args[index], ou {@code null} quando ausente ou "-" (pular). */
    private String categoryArg(String[] args, int index) {
        if (args.length <= index) return null;
        String value = args[index];
        return value == null || value.isBlank() || value.equals("-") ? null : value;
    }

    /** Junta os args a partir de {@code from} num nome personalizado (pode ter espacos). */
    private String nameArg(String[] args, int from) {
        if (args.length <= from) return null;
        String name = joinArgs(args, from).trim();
        return name.isEmpty() || name.equals("-") ? null : name;
    }

    private String joinArgs(String[] args, int from) {
        StringBuilder builder = new StringBuilder();
        for (int i = from; i < args.length; i++) {
            if (builder.length() > 0) builder.append(' ');
            builder.append(args[i]);
        }
        return builder.toString().trim();
    }
}
