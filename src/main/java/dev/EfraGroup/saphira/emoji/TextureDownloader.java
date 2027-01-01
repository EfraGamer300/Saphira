package dev.EfraGroup.saphira.emoji;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;

/** Baixa a PNG do /saphira add. Chame fora da thread do servidor. */
public final class TextureDownloader {

    private TextureDownloader() {
    }

    public static byte[] download(String url) throws IOException {
        URI uri = URI.create(url);
        for (int redirects = 0; redirects <= 3; redirects++) {
            checkAddress(uri);
            HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("User-Agent", "Saphira");
            try {
                int status = connection.getResponseCode();
                if (status >= 300 && status < 400) {
                    String location = connection.getHeaderField("Location");
                    if (location == null) throw new IOException("redirecionamento sem destino");
                    uri = uri.resolve(location);
                    continue;
                }
                if (status != 200) throw new IOException("o site respondeu HTTP " + status);
                try (InputStream in = connection.getInputStream()) {
                    byte[] data = in.readNBytes(TextureFiles.MAX_BYTES + 1);
                    if (data.length > TextureFiles.MAX_BYTES) throw new IOException("arquivo maior que 1 MB");
                    return data;
                }
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("redirecionamentos demais");
    }

    /** So http(s) para enderecos publicos: o comando nao pode alcancar a rede interna. */
    private static void checkAddress(URI uri) throws IOException {
        String scheme = uri.getScheme();
        if (uri.getHost() == null || !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))) {
            throw new IOException("use um link http ou https");
        }
        for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
            if (address.isLoopbackAddress() || address.isSiteLocalAddress()
                    || address.isLinkLocalAddress() || address.isAnyLocalAddress()) {
                throw new IOException("endereco de rede interna nao permitido");
            }
        }
    }
}
