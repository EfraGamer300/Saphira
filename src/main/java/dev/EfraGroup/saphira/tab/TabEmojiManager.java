package dev.EfraGroup.saphira.tab;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import dev.EfraGroup.saphira.emoji.EmojiManager;
import dev.EfraGroup.saphira.integration.PapiBridge;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Emojis personalizados na lista de jogadores (TAB): cabecalho e rodape
 * configuraveis, com suporte a {@code :codigo:}, placeholders do PlaceholderAPI
 * (inclusive {@code %img_<emoji>%}) e codigos de cor {@code &}/{@code §}.
 *
 * <p>E independente do sistema de chat: fica ligado por {@code tab.enabled} no
 * config.yml mesmo com {@code emoji.chat-enabled: false}, mas usa exatamente o
 * mesmo {@link dev.EfraGroup.saphira.emoji.EmojiRegistry} e as mesmas texturas
 * do resource pack.</p>
 *
 * <p>Os placeholders {@code %img_<emoji>%} tambem funcionam sem o PlaceholderAPI
 * (sao resolvidos aqui pelo {@link dev.EfraGroup.saphira.emoji.EmojiRegistry}).
 * Com o PlaceholderAPI instalado, os demais placeholders da linha continuam
 * sendo resolvidos por ele (ex.: {@code %player_name%}, {@code %server_online%}).</p>
 *
 * <p>A atualizacao periodica usa o scheduler do jogador (Folia-safe) e so
 * reenvia quando o texto muda, para nao gastar rede a toa. Cada jogador tem a
 * sua tarefa, cancelada ao sair e recriada no reload.</p>
 */
public class TabEmojiManager implements Listener {

    /** {@code %img_<id|codigo|nome>%} dentro das linhas do TAB. */
    private static final Pattern IMG_PLACEHOLDER =
        Pattern.compile("%img_([A-Za-z0-9_+\\-]{1,48})%", Pattern.CASE_INSENSITIVE);

    private final Saphira plugin;
    private final Map<UUID, ScheduledTask> tasks = new ConcurrentHashMap<>();
    private final Map<UUID, RenderedTab> lastSent = new ConcurrentHashMap<>();
    private volatile boolean running;

    private record RenderedTab(Component header, Component footer) {
    }

    public TabEmojiManager(Saphira plugin) {
        this.plugin = plugin;
    }

    public boolean isRunning() {
        return running;
    }

    /* ========================================================
     *  CICLO DE VIDA
     * ======================================================== */

    /** Rele a config: desliga/limpa ou (re)liga o TAB com os emojis atuais. */
    public void reload() {
        boolean wasRunning = running;
        stopTasks();
        if (plugin.getConfigManager().isTabEnabled()) {
            running = true;
            for (Player player : Bukkit.getOnlinePlayers()) {
                resetAndSchedule(player);
            }
        } else {
            running = false;
            if (wasRunning) {
                clearAll();
            }
        }
    }

    /** Reaplica o cabecalho/rodape aos jogadores online (ex.: apos add/remove emoji). */
    public void refreshAll() {
        if (!running || !plugin.getConfigManager().isTabEnabled()) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!tasks.containsKey(player.getUniqueId())) {
                resetAndSchedule(player);
                continue;
            }
            lastSent.remove(player.getUniqueId());
            try {
                player.getScheduler().run(plugin, task -> send(player), null);
            } catch (Throwable throwable) {
                plugin.getLogger().warning(
                    "Nao foi possivel atualizar o TAB de " + player.getName() + ": " + throwable.getMessage());
            }
        }
    }

    /** Encerra as tarefas (usado no onDisable). */
    public void stop() {
        stopTasks();
        running = false;
    }

    private void resetAndSchedule(Player player) {
        lastSent.remove(player.getUniqueId());
        schedule(player);
    }

    private void stopTasks() {
        for (ScheduledTask task : tasks.values()) {
            try {
                task.cancel();
            } catch (Throwable ignored) {
                // tarefa ja encerrada
            }
        }
        tasks.clear();
        lastSent.clear();
    }

    private void clearAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                player.getScheduler().run(plugin, task -> {
                    if (player.isOnline()) {
                        player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
                    }
                }, null);
            } catch (Throwable ignored) {
                // jogador saindo
            }
        }
    }

    /* ========================================================
     *  EVENTOS
     * ======================================================== */

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (!running || !plugin.getConfigManager().isTabEnabled()) return;
        resetAndSchedule(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        lastSent.remove(event.getPlayer().getUniqueId());
        ScheduledTask task = tasks.remove(event.getPlayer().getUniqueId());
        if (task != null) {
            try {
                task.cancel();
            } catch (Throwable ignored) {
                // ja cancelada pelo Folia ao remover o jogador
            }
        }
    }

    private void schedule(Player player) {
        if (player == null || !player.isOnline()) return;
        UUID uuid = player.getUniqueId();
        ScheduledTask previous = tasks.remove(uuid);
        if (previous != null) {
            try {
                previous.cancel();
            } catch (Throwable ignored) {
                // ok
            }
        }

        long period = plugin.getConfigManager().getTabUpdateIntervalTicks();
        try {
            ScheduledTask task = player.getScheduler().runAtFixedRate(
                plugin,
                scheduled -> send(player),
                () -> tasks.remove(uuid),
                1L,
                period
            );
            if (task != null) {
                tasks.put(uuid, task);
            }
        } catch (Throwable throwable) {
            plugin.getLogger().warning(
                "Nao foi possivel agendar o TAB de " + player.getName() + ": " + throwable.getMessage());
        }
    }

    /* ========================================================
     *  RENDER
     * ======================================================== */

    private void send(Player player) {
        if (!running || !player.isOnline()) return;
        if (!plugin.getConfigManager().isTabEnabled()) return;

        Component header = build(player, plugin.getConfigManager().getTabHeaderLines());
        Component footer = build(player, plugin.getConfigManager().getTabFooterLines());

        RenderedTab previous = lastSent.get(player.getUniqueId());
        if (previous != null && previous.header().equals(header) && previous.footer().equals(footer)) {
            return;
        }
        try {
            player.sendPlayerListHeaderAndFooter(header, footer);
            lastSent.put(player.getUniqueId(), new RenderedTab(header, footer));
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.FINE, "Falha ao enviar TAB para " + player.getName(), throwable);
        }
    }

    private Component build(Player player, List<String> lines) {
        return renderLines(
            lines,
            raw -> applyPlaceholders(player, raw),
            parsed -> {
                EmojiManager.ProcessResult processed = plugin.getEmojiManager().processForTab(player, parsed);
                return processed.changed() ? processed.component() : parsed;
            }
        );
    }

    /**
     * Monta as linhas do TAB (parte pura, testavel sem servidor): aplica os
     * placeholders, interpreta {@code &}/{@code §}, junta as linhas com
     * {@code \n} e troca os {@code :codigo:} pelos emojis.
     */
    public static Component renderLines(
        List<String> lines,
        Function<String, String> placeholderResolver,
        Function<Component, Component> emojiProcessor
    ) {
        if (lines == null || lines.isEmpty()) return Component.empty();

        Component result = Component.empty();
        boolean first = true;
        for (String raw : lines) {
            if (!first) {
                result = result.append(Component.newline());
            }
            first = false;

            String source = raw == null ? "" : raw;
            String resolved = placeholderResolver == null ? source : placeholderResolver.apply(source);
            if (resolved == null) resolved = source;

            Component parsed = resolved.isEmpty()
                ? Component.empty()
                : LegacyComponentSerializer.legacyAmpersand().deserialize(normalizeColorCodes(resolved));
            Component processed = emojiProcessor == null ? parsed : emojiProcessor.apply(parsed);
            result = result.append(processed == null ? parsed : processed);
        }
        return result;
    }

    /**
     * Converte {@code §} seguido de codigo de cor/formato valido em {@code &},
     * para o serializador legado aceitar as duas formas sem estragar um
     * {@code §} ou {@code &} que faca parte do texto.
     */
    public static String normalizeColorCodes(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.replaceAll("\u00A7(?=[0-9a-fA-Fk-oK-OrRxX])", "&");
    }

    /**
     * Troca {@code %img_<emoji>%} pelo caractere do emoji. A resolucao passa
     * pelo registro (id, codigo ou nome personalizado).
     *
     * @param lookup devolve o caractere ou {@code null} para manter o placeholder
     */
    public static String replaceImgPlaceholders(String text, Function<String, String> lookup) {
        if (text == null || text.isEmpty() || text.indexOf("%img_") < 0) return text;
        Matcher matcher = IMG_PLACEHOLDER.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String replacement = lookup == null ? null : lookup.apply(matcher.group(1));
            matcher.appendReplacement(result, Matcher.quoteReplacement(
                replacement == null ? matcher.group() : replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private String applyPlaceholders(Player player, String text) {
        if (text == null || text.isEmpty()) return text;

        // %img_% funciona mesmo sem o PlaceholderAPI.
        String replaced = replaceImgPlaceholders(text, key -> {
            Emoji emoji = plugin.getEmojiRegistry().resolveEmoji(key);
            if (emoji == null || !emoji.hasCodepoint()) return null;
            if (!plugin.getEmojiManager().canUseEmoji(player, emoji)) return "";
            return emoji.getCharacter();
        });

        try {
            if (PapiBridge.isAvailable()) {
                String withPlaceholders = PapiBridge.apply(player, replaced);
                return withPlaceholders == null ? replaced : withPlaceholders;
            }
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.FINE, "PlaceholderAPI falhou ao resolver o TAB de " + player.getName(), throwable);
        }
        return replaced;
    }
}
