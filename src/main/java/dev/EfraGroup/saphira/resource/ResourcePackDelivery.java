package dev.EfraGroup.saphira.resource;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.utils.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Faz o pack chegar no cliente: sobe o servidor HTTP embutido (ou usa a URL
 * externa), copia o zip para a pasta de packs do Geyser e envia para os jogadores.
 *
 * <p>Modos ({@code resource-pack.distribution}):</p>
 * <ul>
 *   <li>{@code internal} - servidor HTTP embutido (precisa de porta liberada);</li>
 *   <li>{@code external} - usa {@code external-url} (hospedagem propria);</li>
 *   <li>{@code geyser} - copia o zip para a pasta de packs do Geyser (Bedrock) e,
 *       se o servidor embutido estiver ligado, tambem serve os clientes Java;</li>
 *   <li>{@code none} - so gera o pack.</li>
 * </ul>
 */
public class ResourcePackDelivery {

    /**
     * Id fixo do pack. O cliente usa esse id para saber que e o mesmo pack, e
     * ele permite trocar ou remover o pack depois sem duplicar.
     */
    public static final UUID PACK_ID =
            UUID.nameUUIDFromBytes("saphira:resource-pack".getBytes(StandardCharsets.UTF_8));

    private final Saphira plugin;
    private final ResourcePackGenerator generator;
    private final ResourcePackServer server;

    private volatile String advertisedUrl;
    private volatile byte[] sha1;
    private volatile File geyserTarget;
    private boolean bedrockWarningLogged;

    public ResourcePackDelivery(Saphira plugin, ResourcePackGenerator generator) {
        this.plugin = plugin;
        this.generator = generator;
        this.server = new ResourcePackServer(plugin);
    }

    public ResourcePackServer getServer() {
        return server;
    }

    /** URL que esta sendo oferecida aos clientes, ou {@code null}. */
    public String getUrl() {
        return advertisedUrl;
    }

    public byte[] getSha1() {
        return sha1;
    }

    public File getGeyserTarget() {
        return geyserTarget;
    }

    /** Sobe tudo no enable (o pack ja precisa estar gerado). */
    public void start() {
        refresh(false);
    }

    public void stop() {
        server.stop();
    }

    /** Rele a config, (re)sobe o servidor, copia pro Geyser e reenvia aos online. */
    public void refresh() {
        refresh(true);
    }

    private void refresh(boolean resend) {
        ConfigManager config = plugin.getConfigManager();
        String mode = config.getDistributionMode();

        ResourcePackGenerator.ResourcePackResult result = generator.getLastResult();
        File zip = result != null ? result.zipFile() : generator.getZipFile();
        this.sha1 = result != null ? result.sha1() : ResourcePackGenerator.sha1Of(zip);

        boolean wantServer = !mode.equals("none") && config.isHostEnabled();
        if (wantServer) {
            if (!server.isRunning() || server.getPort() != config.getHostPort()) {
                server.start(zip, config.getHostBind(), config.getHostPort());
            }
        } else {
            server.stop();
        }

        String external = config.getExternalUrl();
        if (external != null && !external.isBlank()) {
            this.advertisedUrl = external.trim();
        } else if (server.isRunning()) {
            this.advertisedUrl = resolveInternalUrl(config);
            if (this.advertisedUrl == null) {
                plugin.getLogger().warning(
                    "Nao consegui descobrir o IP publico do servidor. Defina " +
                    "resource-pack.host.public-url (ex: http://meuip:" + server.getPort() + server.getFilePath() +
                    ") para os jogadores Java receberem o pack."
                );
            }
        } else {
            this.advertisedUrl = null;
        }

        if (mode.equals("geyser")) {
            copyToGeyser(zip);
            if (!bedrockWarningLogged) {
                bedrockWarningLogged = true;
                plugin.getLogger().warning(
                    "Geyser nao renderiza fontes customizadas da Java Edition: os emojis " +
                    "NAO aparecem no chat do Bedrock, apenas para jogadores Java."
                );
            }
        }

        if (resend) {
            plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> {
                int sent = sendToAll();
                plugin.getLogger().info("Resource pack reenviado para " + sent + " jogador(es).");
            });
        }
    }

    /**
     * JSON servido em {@code /manifest.json} para o mod cliente verificar
     * updates no launch. O SHA-1 funciona como versao: mudou o zip, muda o
     * hash e o mod baixa de novo. Retorna {@code null} sem pack/URL.
     */
    public String manifestJson() {
        String url = advertisedUrl;
        byte[] hash = sha1;
        if (url == null || url.isBlank() || hash == null) {
            return null;
        }
        ResourcePackGenerator.ResourcePackResult result = generator.getLastResult();
        File zip = result != null ? result.zipFile() : generator.getZipFile();
        long size = zip != null && zip.isFile() ? zip.length() : -1;
        int format = result != null ? result.packFormat() : generator.resolvePackFormat();
        return "{\"packId\":\"" + PACK_ID + "\","
                + "\"sha1\":\"" + ResourcePackGenerator.toHex(hash) + "\","
                + "\"url\":\"" + escapeJson(url.trim()) + "\","
                + "\"size\":" + size + ","
                + "\"packFormat\":" + format + "}";
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String resolveInternalUrl(ConfigManager config) {
        int port = server.getPort();
        String path = server.getFilePath();

        String publicUrl = config.getPublicUrl();
        if (publicUrl != null && !publicUrl.isBlank()) {
            return publicUrl.trim();
        }

        // O bind configurado e o IP que o admin expos (NAT/port-forward no
        // Pterodactyl): usa ele na URL mesmo que o socket tenha caido para
        // 0.0.0.0, porque dentro de Docker o IP externo nao existe localmente
        // e o IP detectado da interface (172.18.x.x) o cliente nunca alcanca.
        String bind = config.getHostBind();
        if (bind != null && !bind.isBlank()) {
            String trimmed = bind.trim();
            if (!trimmed.equals("0.0.0.0") && !trimmed.equals("127.0.0.1")
                    && !trimmed.equalsIgnoreCase("localhost") && !trimmed.equals("*")) {
                return "http://" + trimmed + ":" + port + path;
            }
        }

        String ip = plugin.getServer().getIp();
        if (ip == null || ip.isBlank() || ip.equals("0.0.0.0") || ip.equals("127.0.0.1") || ip.equals("*")) {
            ip = firstNonLoopbackIpv4();
        }
        if (ip == null) return null;
        return "http://" + ip + ":" + port + path;
    }

    private String firstNonLoopbackIpv4() {
        try {
            java.util.Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) return null;
            while (interfaces.hasMoreElements()) {
                NetworkInterface nic = interfaces.nextElement();
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) continue;
                java.util.Enumeration<InetAddress> addresses = nic.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /* ========================================================
     *  ENVIO
     * ======================================================== */

    /** Sends the pack to one player, on the thread that owns them. */
    public boolean send(Player player) {
        String url = advertisedUrl;
        byte[] hash = sha1;
        if (player == null || url == null) return false;

        boolean required = plugin.getConfigManager().isPackRequired();
        try {
            player.getScheduler().run(
                plugin,
                task -> push(player, url, hash, required),
                null
            );
            return true;
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Nao foi possivel agendar o envio do pack para " + player.getName() + ": " + throwable.getMessage());
            return false;
        }
    }

    private void push(Player player, String url, byte[] hash, boolean required) {
        if (!player.isOnline()) return;
        try {
            java.net.URI uri = java.net.URI.create(url);
            String hashHex = hash == null ? "" : ResourcePackGenerator.toHex(hash);
            String promptText = plugin.getConfigManager().getPackPrompt();
            net.kyori.adventure.resource.ResourcePackInfo pack = net.kyori.adventure.resource.ResourcePackInfo
                .resourcePackInfo()
                .uri(uri)
                .hash(hashHex)
                .build();
            net.kyori.adventure.resource.ResourcePackRequest request = net.kyori.adventure.resource.ResourcePackRequest
                .resourcePackRequest()
                .packs(pack)
                .prompt(promptText == null || promptText.isBlank() ? null :
                    net.kyori.adventure.text.Component.text(promptText))
                .required(required)
                .build();
            player.sendResourcePacks(request);
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Falha ao enviar o resource pack para " + player.getName() + ": " + throwable.getMessage());
        }
    }

    public int sendToAll() {
        int sent = 0;
        for (Player player : new ArrayList<>(Bukkit.getOnlinePlayers())) {
            if (send(player)) sent++;
        }
        return sent;
    }

    /* ========================================================
     *  GEYSER
     * ======================================================== */

    private void copyToGeyser(File zip) {
        if (zip == null || !zip.isFile()) return;

        File folder = resolveGeyserPackFolder();
        if (folder == null) {
            plugin.getLogger().warning("Geyser nao encontrado em plugins/; nada foi copiado.");
            geyserTarget = null;
            return;
        }

        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Nao foi possivel criar " + folder.getPath());
            geyserTarget = null;
            return;
        }

        File target = new File(folder, "Saphira.zip");
        try {
            Files.copy(zip.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            geyserTarget = target;
            plugin.getLogger().info("Pack copiado para o Geyser: " + target.getPath());
        } catch (IOException e) {
            plugin.getLogger().warning("Falha ao copiar o pack para o Geyser: " + e.getMessage());
            geyserTarget = null;
        }
    }

    private File resolveGeyserPackFolder() {
        String configured = plugin.getConfigManager().getGeyserPackFolder();
        if (configured != null && !configured.isBlank()) {
            File folder = new File(configured);
            if (!folder.isAbsolute()) {
                folder = new File(plugin.getDataFolder().getParentFile(), configured);
            }
            return folder;
        }

        File plugins = plugin.getDataFolder().getParentFile();
        File[] children = plugins == null ? null : plugins.listFiles();
        if (children != null) {
            for (File child : children) {
                if (child.isDirectory() && child.getName().toLowerCase(java.util.Locale.ROOT).startsWith("geyser")) {
                    File packs = new File(child, "packs");
                    if (packs.isDirectory()) return packs;
                }
            }
            for (File child : children) {
                if (child.isDirectory() && child.getName().toLowerCase(java.util.Locale.ROOT).startsWith("geyser")) {
                    return new File(child, "packs");
                }
            }
        }
        return null;
    }

    /* ========================================================
     *  RELATORIO (usado pelo /saphira pack)
     * ======================================================== */

    public List<String> describe() {
        ConfigManager config = plugin.getConfigManager();
        ResourcePackGenerator.ResourcePackResult result = generator.getLastResult();
        List<String> lines = new ArrayList<>();

        File zip = result != null ? result.zipFile() : generator.getZipFile();
        long size = zip != null && zip.isFile() ? zip.length() : -1;
        lines.add("Modo: " + config.getDistributionMode() + " | zip: " + (size < 0 ? "ausente" : (size / 1024) + " KB"));
        lines.add("SHA-1: " + (result != null && result.sha1Hex() != null ? result.sha1Hex() : "-"));
        lines.add("pack_format: " + (result != null ? result.packFormat() : generator.resolvePackFormat()));

        if (server.isRunning()) {
            lines.add("Servidor interno: porta " + server.getPort() + server.getFilePath() +
                " (" + server.getServedRequests() + " download(s))");
        } else {
            lines.add("Servidor interno: desligado");
        }

        lines.add("URL enviada aos jogadores: " + (advertisedUrl == null ? "nenhuma" : advertisedUrl));
        lines.add("Geyser: " + (geyserTarget == null ? "nao usado" : geyserTarget.getPath()));

        if (result != null) {
            lines.add("Emojis com textura: " + result.emojisInPack());
            if (result.hasMissingTextures()) {
                lines.add("Sem textura (nao aparecem): " + String.join(", ", result.missingTextures()));
            }
        }
        return lines;
    }
}
