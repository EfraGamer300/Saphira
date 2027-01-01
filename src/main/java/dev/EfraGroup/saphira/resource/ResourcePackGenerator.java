package dev.EfraGroup.saphira.resource;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds the resource pack that makes the emoji characters renderable.
 *
 * <p>Layout produced inside {@code plugins/Saphira/resource-pack}:</p>
 * <pre>
 * pack.mcmeta                                        fonte certa para a versao do servidor
 * assets/minecraft/font/default.json                 fontes do vanilla + saphira:emojis
 * assets/saphira/font/emojis.json                    um provider bitmap por emoji
 * assets/saphira/textures/emoji/&lt;id&gt;.png             copiado de plugins/Saphira/textures
 * </pre>
 *
 * <p>O passo que quase todo mundo esquece: um arquivo em {@code saphira/font} <b>nao</b>
 * e aplicado sozinho, porque o cliente usa o {@code minecraft:default}. Por isso o
 * {@code default.json} do vanilla (space + include/default + unifont) e reescrito com
 * um {@code reference} para {@code saphira:emojis} <b>antes</b> do unifont, senao o
 * unifont poderia reivindicar o caractere do Private Use Area antes do nosso bitmap.</p>
 *
 * <p>O zip final fica em {@code plugins/Saphira/Saphira-ResourcePack.zip} e o SHA-1
 * dele e o mesmo que vai para o cliente em {@code setResourcePack}.</p>
 */
public class ResourcePackGenerator {

    /** Estrutura do minecraft:default do vanilla (1.21.8); o unifont fica por ultimo. */
    private static final String VANILLA_SPACE = "{\"type\": \"reference\", \"id\": \"minecraft:include/space\"}";
    private static final String VANILLA_DEFAULT = "{\"type\": \"reference\", \"id\": \"minecraft:include/default\", \"filter\": {\"uniform\": false}}";
    private static final String VANILLA_UNIFONT = "{\"type\": \"reference\", \"id\": \"minecraft:include/unifont\"}";
    private static final String SAPHIRA_FONT = "{\"type\": \"reference\", \"id\": \"saphira:emojis\"}";

    private static final Pattern PACK_VERSION = Pattern.compile("\"pack_version\"\\s*:\\s*\\{([^}]*)\\}");
    private static final Pattern RESOURCE_VERSION = Pattern.compile("\"resource\"\\s*:\\s*(\\d+)");

    private final Saphira plugin;
    private final File packFolder;
    private final File zipFile;

    private ResourcePackResult lastResult;

    public ResourcePackGenerator(Saphira plugin) {
        this.plugin = plugin;
        this.packFolder = new File(plugin.getDataFolder(), "resource-pack");
        this.zipFile = new File(plugin.getDataFolder(), "Saphira-ResourcePack.zip");
    }

    public File getPackFolder() {
        return packFolder;
    }

    public File getZipFile() {
        return zipFile;
    }

    /** Build of the last {@link #generate()} call, or {@code null} before the first one. */
    public ResourcePackResult getLastResult() {
        return lastResult;
    }

    /** Uma build do pack: o zip, o hash e o que ficou de fora. */
    public record ResourcePackResult(
        File zipFile,
        byte[] sha1,
        String sha1Hex,
        int packFormat,
        int emojisInPack,
        List<String> missingTextures,
        List<String> animatedEmojis
    ) {
        public boolean hasMissingTextures() {
            return !missingTextures.isEmpty();
        }
    }

    /**
     * Rebuilds the pack from scratch and zips it.
     *
     * @return the build result; never {@code null}
     */
    public synchronized ResourcePackResult generate() {
        deleteRecursively(packFolder);
        packFolder.mkdirs();

        int packFormat = resolvePackFormat();
        writePackMeta(packFormat);

        List<Emoji> emojis = plugin.getEmojiRegistry().getEmojis();
        List<String> missing = new ArrayList<>();
        List<String> animated = new ArrayList<>();
        List<Emoji> withTexture = new ArrayList<>();

        File texturesFolder = new File(packFolder, "assets/saphira/textures/emoji");
        texturesFolder.mkdirs();

        for (Emoji emoji : emojis) {
            File source = plugin.getEmojiRegistry().textureFileOf(emoji);
            if (source == null || !source.isFile() || plugin.getEmojiRegistry().problemOf(source) != null) {
                missing.add(emoji.getId());
                continue;
            }
            try {
                Files.copy(
                    source.toPath(),
                    new File(texturesFolder, packName(emoji)).toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                );
                withTexture.add(emoji);
                if (emoji.isAnimated()) animated.add(emoji.getId());
            } catch (IOException e) {
                plugin.getLogger().warning("Falha ao copiar a textura de '" + emoji.getId() + "': " + e.getMessage());
                missing.add(emoji.getId());
            }
        }

        writeFontFile(withTexture);
        writeMinecraftDefaultFont();

        byte[] sha1 = zipPack();
        String sha1Hex = sha1 == null ? null : toHex(sha1);

        lastResult = new ResourcePackResult(
            zipFile,
            sha1,
            sha1Hex,
            packFormat,
            withTexture.size(),
            List.copyOf(missing),
            List.copyOf(animated)
        );

        plugin.getLogger().info(
            "Resource pack gerada: " + withTexture.size() + "/" + emojis.size() +
            " emojis com textura, pack_format " + packFormat + "."
        );
        if (!missing.isEmpty()) {
            plugin.getLogger().warning(
                "Sem textura em plugins/Saphira/textures (esses emojis nao aparecem): " +
                String.join(", ", missing)
            );
        }
        if (!animated.isEmpty()) {
            plugin.getLogger().warning(
                "Emojis marcados como animated nao animam em font bitmap do vanilla: " +
                String.join(", ", animated)
            );
        }

        return lastResult;
    }

    /* ========================================================
     *  ARQUIVOS
     * ======================================================== */

    private void writePackMeta(int packFormat) {
        String supported = plugin.getConfigManager().getSupportedFormats();
        int min = minOf(supported);
        int max = maxOf(supported);
        if (min > packFormat) min = packFormat;
        if (max < packFormat) max = packFormat;
        // Desde a 1.21.9 min_format/max_format sao obrigatorios. Os campos antigos
        // (pack_format/supported_formats) continuam obrigatorios quando a faixa
        // inclui versoes antigas (<65) e proibidos quando a faixa e so nova.
        boolean supportsOld = min < 65;
        boolean targetsNew = max >= 65;
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"pack\": {\n");
        json.append("    \"description\": \"").append(escapeJson(plugin.getConfigManager().getPackDescription())).append("\",\n");
        if (!targetsNew || supportsOld) {
            json.append("    \"pack_format\": ").append(packFormat).append(",\n");
            json.append("    \"supported_formats\": {\"min_inclusive\": ").append(min)
                .append(", \"max_inclusive\": ").append(max).append("}")
                .append(targetsNew ? ",\n" : "\n");
        }
        if (targetsNew) {
            json.append("    \"min_format\": ").append(min).append(",\n");
            json.append("    \"max_format\": ").append(max).append("\n");
        }
        json.append("  }\n");
        json.append("}\n");
        writeFile(new File(packFolder, "pack.mcmeta"), json.toString());
    }

    /**
     * One bitmap provider per emoji, only for the ones that really have a PNG: um
     * provider apontando para textura inexistente deixa o glifo com erro no cliente.
     */
    private void writeFontFile(List<Emoji> emojis) {
        int defaultHeight = plugin.getConfigManager().getFontHeight();
        int defaultAscent = plugin.getConfigManager().getFontAscent();

        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"providers\": [\n");

        for (int i = 0; i < emojis.size(); i++) {
            Emoji emoji = emojis.get(i);
            int height = emoji.getHeight() != null ? emoji.getHeight() : defaultHeight;
            int ascent = emoji.getAscent() != null ? emoji.getAscent() : defaultAscent;
            if (emoji.getAscent() == null && emoji.getHeight() != null) {
                ascent = Math.max(1, height / 2);
            }

            json.append("    {\n");
            json.append("      \"type\": \"bitmap\",\n");
            json.append("      \"file\": \"saphira:emoji/").append(packName(emoji)).append("\",\n");
            json.append("      \"ascent\": ").append(ascent).append(",\n");
            json.append("      \"height\": ").append(height).append(",\n");
            json.append("      \"chars\": [\"").append(jsonCharacter(emoji.getCodepoint())).append("\"]\n");
            json.append("    }");
            if (i < emojis.size() - 1) json.append(",");
            json.append("\n");
        }

        json.append("  ]\n");
        json.append("}\n");
        writeFile(new File(packFolder, "assets/saphira/font/emojis.json"), json.toString());
    }

    /** O cliente so aceita [a-z0-9_.-] em caminhos do pack. */
    private static String packName(Emoji emoji) {
        return emoji.getId().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_") + ".png";
    }

    private void writeMinecraftDefaultFont() {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"providers\": [\n");
        json.append("    ").append(VANILLA_SPACE).append(",\n");
        json.append("    ").append(VANILLA_DEFAULT).append(",\n");
        json.append("    ").append(SAPHIRA_FONT).append(",\n");
        json.append("    ").append(VANILLA_UNIFONT).append("\n");
        json.append("  ]\n");
        json.append("}\n");
        writeFile(new File(packFolder, "assets/minecraft/font/default.json"), json.toString());
    }

    /** Zips the pack contents (not the folder) and returns the SHA-1 of the zip. */
    private byte[] zipPack() {
        List<File> files = new ArrayList<>();
        collectFiles(packFolder, files);
        files.sort(Comparator.comparing(File::getAbsolutePath));

        File tmp = new File(zipFile.getParentFile(), zipFile.getName() + ".tmp");
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(tmp))) {
            byte[] buffer = new byte[8192];
            for (File file : files) {
                String name = packFolder.toPath().relativize(file.toPath()).toString().replace('\\', '/');
                ZipEntry entry = new ZipEntry(name);
                entry.setTime(0L);
                zip.putNextEntry(entry);
                try (InputStream in = new FileInputStream(file)) {
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        zip.write(buffer, 0, read);
                    }
                }
                zip.closeEntry();
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao gerar o zip do resource pack: " + e.getMessage());
            tmp.delete();
            return null;
        }

        try {
            java.nio.file.Files.move(tmp.toPath(), zipFile.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            try {
                java.nio.file.Files.move(tmp.toPath(), zipFile.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                plugin.getLogger().severe("Erro ao finalizar o zip do resource pack: " + ex.getMessage());
                return null;
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao finalizar o zip do resource pack: " + e.getMessage());
            return null;
        }

        return sha1Of(zipFile);
    }

    public static byte[] sha1Of(File file) {
        try (InputStream in = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
            return digest.digest();
        } catch (IOException | NoSuchAlgorithmException e) {
            return null;
        }
    }

    public static String toHex(byte[] bytes) {
        if (bytes == null) return "";
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            hex.append(Character.forDigit((b >> 4) & 0xF, 16));
            hex.append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString();
    }

    /* ========================================================
     *  VERSAO DO PACK
     * ======================================================== */

    /**
     * pack_format da versao do servidor. Tenta o {@code version.json} do jar do
     * servidor (funciona em qualquer versao futura) e cai numa tabela conhecida.
     * Configuravel em {@code resource-pack.pack-format}.
     */
    public int resolvePackFormat() {
        String configured = plugin.getConfigManager().getPackFormat();
        if (configured != null && !configured.isBlank() && !configured.equalsIgnoreCase("auto")) {
            try {
                return Integer.parseInt(configured.trim());
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("resource-pack.pack-format invalido ('" + configured + "'), usando auto.");
            }
        }

        Integer fromServer = readServerPackVersion();
        if (fromServer != null) return fromServer;

        return packFormatOf(plugin.getServer().getMinecraftVersion());
    }

    private Integer readServerPackVersion() {
        for (ClassLoader loader : new ClassLoader[] { plugin.getServer().getClass().getClassLoader(), getClass().getClassLoader() }) {
            if (loader == null) continue;
            try (InputStream in = loader.getResourceAsStream("version.json")) {
                if (in == null) continue;
                String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                Matcher block = PACK_VERSION.matcher(json);
                if (!block.find()) continue;
                Matcher resource = RESOURCE_VERSION.matcher(block.group(1));
                if (resource.find()) return Integer.parseInt(resource.group(1));
            } catch (Exception ignored) {
                // segue para a tabela
            }
        }
        return null;
    }

    /** Tabela oficial de pack_format x versao (fonte: wiki do pack format). */
    private int packFormatOf(String version) {
        if (version == null) return 64;
        Matcher matcher = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?").matcher(version.trim());
        if (!matcher.find()) return 64;
        int major = Integer.parseInt(matcher.group(1));
        int minor = Integer.parseInt(matcher.group(2));
        int patch = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));

        if (major >= 100 || (major >= 26)) return 84; // versoes por ano (26.x)
        if (major != 1) return 64;

        return switch (minor) {
            case 20 -> patch <= 1 ? 15 : patch <= 4 ? 22 : 32;
            case 21 -> patch == 0 || patch == 1 ? 34
                     : patch <= 3 ? 42
                     : patch == 4 ? 46
                     : patch == 5 ? 55
                     : patch == 6 ? 63
                     : patch <= 8 ? 64
                     : patch <= 10 ? 69
                     : 75;
            default -> 64;
        };
    }

    private String formatRange(String value) {
        return "{\"min_inclusive\": " + minOf(value) + ", \"max_inclusive\": " + maxOf(value) + "}";
    }

    /** {@code "15-999"} -> 15; valor invalido cai em 15. */
    private int minOf(String value) {
        try {
            String[] parts = split(value);
            return parts == null ? 15 : Integer.parseInt(parts[0].trim());
        } catch (NumberFormatException e) {
            return 15;
        }
    }

    private int maxOf(String value) {
        try {
            String[] parts = split(value);
            return parts == null ? 999 : Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return 999;
        }
    }

    private String[] split(String value) {
        if (value == null || value.isBlank()) return null;
        String[] parts = value.split("-", 2);
        return parts.length == 2 ? parts : null;
    }

    /** A PUA char is written as a unicode escape, so the json stays ASCII only. */
    private String jsonCharacter(int codepoint) {
        return "\\u" + String.format("%04X", codepoint);
    }

    /* ========================================================
     *  UTILIDADES
     * ======================================================== */

    private void writeFile(File file, String content) {
        File parent = file.getParentFile();
        if (parent != null) parent.mkdirs();
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write(content);
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao escrever " + file.getName() + ": " + e.getMessage());
        }
    }

    private void collectFiles(File folder, List<File> result) {
        File[] children = folder.listFiles();
        if (children == null) return;
        for (File child : children) {
            if (child.isDirectory()) {
                collectFiles(child, result);
            } else {
                result.add(child);
            }
        }
    }

    private void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        Path path = file.toPath();
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            plugin.getLogger().warning("Nao foi possivel apagar " + path + ": " + e.getMessage());
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n");
    }
}
