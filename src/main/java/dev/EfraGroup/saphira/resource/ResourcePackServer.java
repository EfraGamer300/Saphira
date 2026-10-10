package dev.EfraGroup.saphira.resource;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.EfraGroup.saphira.Saphira;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Servidor HTTP embutido (do proprio JDK, sem dependencia) que entrega o zip do
 * resource pack para os clientes Java.
 *
 * <p>Assim o pack nao precisa de hospedagem externa: o servidor aponta para
 * {@code http://<ip>:<porta>/saphira.zip}. O zip e servido em
 * {@code GET/HEAD}; qualquer outro caminho responde 404. Se a porta estiver em uso
 * o servidor nao sobe e o aviso vai para o console (dá para usar o modo external).</p>
 *
 * <p>Tambem serve {@code GET /manifest.json} com versao (SHA-1), URL e tamanho
 * do pack atual, para que o mod cliente (WolfMOD) verifique updates no launch
 * e baixe o zip antes de entrar, sem passar pelo prompt do jogo. O conteudo
 * do manifest vem de um {@link Supplier} configurado via
 * {@link #setManifestSupplier(Supplier)} (normalmente
 * {@code ResourcePackDelivery::manifestJson}).</p>
 */
public class ResourcePackServer {

    private final Saphira plugin;
    private HttpServer server;
    private ExecutorService executor;
    private int port = -1;
    private String filePath = "/saphira.zip";
    private final AtomicLong served = new AtomicLong();
    private final AtomicLong bytes = new AtomicLong();
    private volatile Supplier<String> manifestSupplier;

    public ResourcePackServer(Saphira plugin) {
        this.plugin = plugin;
    }

    public boolean isRunning() {
        return server != null;
    }

    public int getPort() {
        return port;
    }

    public String getFilePath() {
        return filePath;
    }

    public long getServedRequests() {
        return served.get();
    }

    public long getServedBytes() {
        return bytes.get();
    }

    /** JSON servido em {@code /manifest.json}; {@code null} = 503. */
    public void setManifestSupplier(Supplier<String> manifestSupplier) {
        this.manifestSupplier = manifestSupplier;
    }

    /**
     * Sobe o servidor na porta configurada.
     *
     * @return true quando esta no ar
     */
    public boolean start(File packFile, String bind, int configuredPort) {
        stop();

        if (packFile == null || !packFile.isFile()) {
            plugin.getLogger().warning("Resource pack ainda nao existe; servidor HTTP nao iniciado.");
            return false;
        }

        String configured = bind == null || bind.isBlank() ? "0.0.0.0" : bind.trim();
        java.util.List<java.net.InetSocketAddress> candidates = new java.util.ArrayList<>();
        candidates.add(new java.net.InetSocketAddress(configured, configuredPort));
        candidates.add(new java.net.InetSocketAddress("0.0.0.0", configuredPort));
        candidates.add(new java.net.InetSocketAddress(configuredPort));
        candidates.add(new java.net.InetSocketAddress("127.0.0.1", configuredPort));

        IOException lastError = null;
        java.util.LinkedHashSet<String> tried = new java.util.LinkedHashSet<>();
        for (java.net.InetSocketAddress address : candidates) {
            String label = address.getAddress() == null ? "wildcard" : address.getAddress().getHostAddress();
            if (!tried.add(label + ":" + configuredPort)) continue;
            try {
                server = HttpServer.create(address, 0);
                lastError = null;
                break;
            } catch (IOException e) {
                server = null;
                lastError = e;
            }
        }

        if (server == null) {
            String reason = lastError == null ? "falha desconhecida" : lastError.getMessage();
            plugin.getLogger().warning(
                "Nao foi possivel abrir a porta " + configuredPort + " (bind '" + configured +
                "' tentado como " + String.join(", ", tried) + ": " + reason + "). " +
                "Se a hospedagem nao permite abrir portas, use resource-pack.distribution: external " +
                "com uma URL propria em vez do servidor embutido."
            );
            return false;
        }

        executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "Saphira-ResourcePack");
            thread.setDaemon(true);
            return thread;
        });
        server.setExecutor(executor);
        server.createContext(filePath, exchange -> handlePack(exchange, packFile));
        server.createContext("/manifest.json", this::handleManifest);
        server.createContext("/", this::handleInfo);
        server.start();

        this.port = server.getAddress().getPort();
        java.net.InetAddress bound = server.getAddress().getAddress();
        String host = bound == null || bound.isAnyLocalAddress() ? "0.0.0.0" : bound.getHostAddress();
        plugin.getLogger().info("Resource pack servido em http://" + host + ":" + port + filePath);
        return true;
    }

    public void stop() {
        if (server != null) {
            server.stop(1);
            server = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        port = -1;
    }

    private void handlePack(HttpExchange exchange, File packFile) throws IOException {
        try (exchange) {
            String method = exchange.getRequestMethod();
            if (!method.equalsIgnoreCase("GET") && !method.equalsIgnoreCase("HEAD")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            if (!packFile.isFile()) {
                sendText(exchange, 404, "pack nao encontrado");
                return;
            }

            long length = packFile.length();
            exchange.getResponseHeaders().set("Content-Type", "application/zip");
            exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"Saphira-ResourcePack.zip\"");
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.getResponseHeaders().set("Accept-Ranges", "none");

            if (method.equalsIgnoreCase("HEAD")) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            exchange.sendResponseHeaders(200, length);
            long written = 0;
            try (InputStream in = new FileInputStream(packFile); OutputStream out = exchange.getResponseBody()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                    written += read;
                }
            }
            served.incrementAndGet();
            bytes.addAndGet(written);
        }
    }

    private void handleInfo(HttpExchange exchange) throws IOException {
        try (exchange) {
            sendText(exchange, 200, "Saphira resource pack\narquivo: " + filePath + "\nmanifest: /manifest.json\n");
        }
    }

    private void handleManifest(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            Supplier<String> supplier = manifestSupplier;
            String json = supplier == null ? null : supplier.get();
            if (json == null || json.isBlank()) {
                sendText(exchange, 503, "manifest indisponivel");
                return;
            }
            byte[] data = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.sendResponseHeaders(200, data.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(data);
            }
        }
    }

    private void sendText(HttpExchange exchange, int status, String body) throws IOException {
        byte[] data = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, data.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }
}
