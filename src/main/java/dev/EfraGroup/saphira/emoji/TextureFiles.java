package dev.EfraGroup.saphira.emoji;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.util.Locale;

/** Regras de nome e de imagem das texturas (sem dependencia do Bukkit). */
public final class TextureFiles {

    public static final int MAX_BYTES = 1024 * 1024;
    public static final int MAX_SIDE = 256;

    private TextureFiles() {
    }

    /** "Foguete Azul.png" vira "foguete_azul"; devolve "" se nao sobrar nada. */
    public static String toId(String name) {
        if (name == null) return "";
        String id = name.trim().replaceFirst("(?i)\\.png$", "");
        id = Normalizer.normalize(id, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        id = id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "_").replaceAll("^_+|_+$", "");
        return id.length() > 32 ? id.substring(0, 32) : id;
    }

    /**
     * Dimensoes (largura, altura) lidas do cabecalho IHDR de um PNG, ou
     * {@code null} quando os bytes nao sao um PNG valido.
     */
    public static int[] pngSize(byte[] data) {
        if (data == null || data.length < 24
                || data[0] != (byte) 0x89 || data[1] != 'P' || data[2] != 'N' || data[3] != 'G') {
            return null;
        }
        java.nio.ByteBuffer header = java.nio.ByteBuffer.wrap(data, 16, 8);
        return new int[] { header.getInt(), header.getInt() };
    }

    /** {@code null} se a imagem serve para o pack, senao o motivo da recusa. */
    public static String problem(byte[] data) {
        if (data == null) return "arquivo vazio";
        if (data.length > MAX_BYTES) return "arquivo maior que 1 MB";
        if (data.length < 24 || data[0] != (byte) 0x89 || data[1] != 'P' || data[2] != 'N' || data[3] != 'G') {
            return "nao e um PNG";
        }
        // Le o tamanho no cabecalho antes de decodificar, para nao estourar a memoria
        java.nio.ByteBuffer header = java.nio.ByteBuffer.wrap(data, 16, 8);
        int width = header.getInt();
        int height = header.getInt();
        if (width < 1 || height < 1 || width > MAX_SIDE || height > MAX_SIDE) {
            return "tamanho " + width + "x" + height + " (maximo 256x256)";
        }
        try {
            return ImageIO.read(new ByteArrayInputStream(data)) == null ? "PNG corrompido" : null;
        } catch (IOException | RuntimeException e) {
            return "PNG corrompido";
        }
    }
}
