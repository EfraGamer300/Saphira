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

/**
 * Servidor HTTP embutido (do proprio JDK, sem dependencia) que entrega o zip do
 * resource pack para os clientes Java.
 *
 * <p>Assim o pack nao precisa de hospedagem externa: o servidor aponta para
 * {@code http://<ip>:<porta>/saphira.zip}. Só o zip e servido, em
 * {@code GET/HEAD}; qualquer outro caminho responde 404. Se a porta estiver em uso
 * o servidor nao sobe e o aviso vai para o console (dá para usar o modo external).</p>
 */
public class ResourcePackServer {

    private final Saphira plugin;
    private HttpServer server;
    private ExecutorService executor;
    private int port = -1;
    private String filePath = "/saphira.zip";
    private final AtomicLong served = new AtomicLong();
    private final AtomicLong bytes = new AtomicLong();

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

        try {
            server = HttpServer.create(
                new InetSocketAddress(bind == null || bind.isBlank() ? "0.0.0.0" : bind, configuredPort),
                0
            );
        } catch (IOException e) {
            plugin.getLogger().warning(
                "Nao foi possivel abrir a porta " + configuredPort + " para o resource pack (" +
                e.getMessage() + "). Use resource-pack.distribution: external com uma URL propria."
            );
            server = null;
            return false;
        }

        executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "Saphira-ResourcePack");
            thread.setDaemon(true);
            return thread;
        });
        server.setExecutor(executor);
        server.createContext(filePath, exchange -> handlePack(exchange, packFile));
        server.createContext("/", this::handleInfo);
        server.start();

        this.port = server.getAddress().getPort();
        plugin.getLogger().info("Resource pack servido em http://0.0.0.0:" + port + filePath);
        return true;
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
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
            exchange.getResponseHeaders().set("Content-Length", String.valueOf(length));
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");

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
            sendText(exchange, 200, "Saphira resource pack\narquivo: " + filePath + "\n");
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
