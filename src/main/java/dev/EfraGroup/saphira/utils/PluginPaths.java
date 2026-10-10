package dev.EfraGroup.saphira.utils;

import org.bukkit.plugin.Plugin;

import java.io.File;

/**
 * Caminhos dos arquivos dentro da data folder do plugin.
 *
 * <p>Todo conteudo configuravel vive sob {@code content/}, em um diretorio por
 * tipo de conteudo. Cada tipo tem o seu YAML de configuracao e a sua pasta de
 * texturas:
 *
 * <pre>
 * plugins/Saphira/content/emojis/emojis.yml      (configuracao)
 * plugins/Saphira/content/emojis/textures/       (PNGs dos emojis)
 * plugins/Saphira/generated/                     (saida do plugin)
 * </pre>
 */
public final class PluginPaths {

    /** Pasta que agrupa todo o conteudo configuravel. */
    public static final String CONTENT_FOLDER = "content";

    /** Nome do diretorio de conteudo dos emojis. */
    public static final String EMOJI_FOLDER = "emojis";

    /** Pasta onde o plugin escreve o que ele mesmo gera (placeholders, etc.). */
    public static final String GENERATED_FOLDER = "generated";

    private static final String EMOJI_CONFIG_FILE = "emojis.yml";
    private static final String TEXTURES_FOLDER = "textures";

    private PluginPaths() {
    }

    /** {@code plugins/Saphira/content/} */
    public static File content(Plugin plugin) {
        return new File(plugin.getDataFolder(), CONTENT_FOLDER);
    }

    /** {@code plugins/Saphira/content/emojis/} */
    public static File emojiFolder(Plugin plugin) {
        return new File(content(plugin), EMOJI_FOLDER);
    }

    /** {@code plugins/Saphira/content/emojis/emojis.yml} — onde os emojis sao configurados. */
    public static File emojiConfig(Plugin plugin) {
        return new File(emojiFolder(plugin), EMOJI_CONFIG_FILE);
    }

    /** {@code plugins/Saphira/content/emojis/textures/} — onde ficam os PNGs dos emojis. */
    public static File emojiTextures(Plugin plugin) {
        return new File(emojiFolder(plugin), TEXTURES_FOLDER);
    }

    /** {@code plugins/Saphira/generated/} — saida do plugin (placeholders, etc.). */
    public static File generated(Plugin plugin) {
        return new File(plugin.getDataFolder(), GENERATED_FOLDER);
    }

    /**
     * Caminho antigo do YAML de emojis ({@code plugins/Saphira/emojis.yml}),
     * usado antes da pasta {@code content/}. Serve apenas para a migracao.
     */
    public static File legacyEmojiConfig(Plugin plugin) {
        return new File(plugin.getDataFolder(), EMOJI_CONFIG_FILE);
    }

    /**
     * Cria o diretorio (e os pais) se ainda nao existir.
     *
     * @return o mesmo diretorio, para encadear chamadas
     */
    public static File ensure(File directory) {
        if (!directory.exists()) {
            directory.mkdirs();
        }
        return directory;
    }
}
