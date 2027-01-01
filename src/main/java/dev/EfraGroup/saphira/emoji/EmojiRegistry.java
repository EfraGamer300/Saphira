package dev.EfraGroup.saphira.emoji;

import dev.EfraGroup.saphira.Saphira;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class EmojiRegistry {

    /** Cabecalho do emojis.yml, escrito tanto na criacao quanto no save normal. */
    private static final List<String> HEADER = List.of(
        "Saphira - emojis",
        "",
        "code:       :codigo: escrito no chat, placas e livros",
        "char:       codepoint na Private Use Area; NAO mude, e o caractere que ja esta gravado no mundo",
        "texture:    arquivo dentro de plugins/Saphira/textures (.png)",
        "size:       resolucao recomendada da PNG (informativo)",
        "height:     opcional, altura do glifo em pixels (default: emoji.font-height)",
        "ascent:     opcional, pixels acima da linha de base (default: emoji.font-ascent)",
        "glow:       brilho no menu",
        "animated:   marcado como animado (font bitmap do vanilla nao anima)",
        "permission: permissao extra para usar este emoji"
    );

    private final Saphira plugin;
    /** id -> emoji, in file order. */
    private final Map<String, Emoji> emojis = new LinkedHashMap<>();
    /** normalized code -> emoji, so a chat message never scans the whole list. */
    private final Map<String, Emoji> byCode = new java.util.concurrent.ConcurrentHashMap<>();
    /** category -> emojis. */
    private final Map<String, List<Emoji>> categories = new LinkedHashMap<>();
    /** codepoint -> id, used to turn text back into codes. */
    private final Map<Integer, String> byCodepoint = new java.util.concurrent.ConcurrentHashMap<>();

    private final File emojiFile;
    private final File textureFolder;
    private YamlConfiguration emojiConfig;
    private boolean dirty;
    /** emojis.yml com erro: nada e gravado ate o admin corrigir. */
    private boolean broken;

    public EmojiRegistry(Saphira plugin) {
        this.plugin = plugin;
        this.emojiFile = new File(plugin.getDataFolder(), "emojis.yml");
        this.textureFolder = new File(plugin.getDataFolder(), "textures");
    }

    public File getEmojiFile() {
        return emojiFile;
    }

    /** Where the PNGs live: {@code plugins/Saphira/textures/<arquivo>.png}. */
    public File getTextureFolder() {
        return textureFolder;
    }

    /* ========================================================
     *  LOAD / SAVE
     * ======================================================== */

    public synchronized void loadEmojis() {
        emojis.clear();
        byCode.clear();
        categories.clear();
        byCodepoint.clear();
        dirty = false;
        broken = false;

        if (!textureFolder.exists()) {
            textureFolder.mkdirs();
            writeTextureReadme();
        }

        if (!emojiFile.exists()) {
            createDefaultEmojis();
        }

        emojiConfig = new YamlConfiguration();
        try {
            emojiConfig.load(emojiFile);
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            broken = true;
            plugin.getLogger().severe("emojis.yml invalido, nada foi alterado: " + e.getMessage());
            return;
        }
        ConfigurationSection section = emojiConfig.getConfigurationSection("emojis");

        if (section == null) {
            plugin.getLogger().warning("Nenhuma secao 'emojis' encontrada em " + emojiFile.getName() + "!");
            section = emojiConfig.createSection("emojis");
        }

        // Two passes: read everything first, then hand out the codepoints in file
        // order, so an emoji that already has a 'char' always keeps it.
        List<Emoji> loaded = new ArrayList<>();
        for (String id : section.getKeys(false)) {
            ConfigurationSection emojiSection = section.getConfigurationSection(id);
            if (emojiSection == null) continue;

            Emoji emoji = new Emoji(id, emojiSection.getString("code", id));
            emoji.setTexture(emojiSection.getString("texture", ""));
            emoji.setSize(emojiSection.getInt("size", 16));
            emoji.setCategory(emojiSection.getString("category", "general"));
            emoji.setAnimated(emojiSection.getBoolean("animated", false));
            emoji.setGlow(emojiSection.getBoolean("glow", false));
            emoji.setPermission(emojiSection.getString("permission", ""));
            if (emojiSection.isInt("height")) emoji.setHeight(emojiSection.getInt("height"));
            if (emojiSection.isInt("ascent")) emoji.setAscent(emojiSection.getInt("ascent"));

            int stored = emojiSection.getInt("char", -1);
            if (EmojiUtils.isValidCodepoint(stored) && !byCodepoint.containsKey(stored)) {
                emoji.setCodepoint(stored);
                byCodepoint.put(stored, id);
            }
            loaded.add(emoji);
        }

        for (Emoji emoji : loaded) {
            if (!emoji.hasCodepoint()) {
                emoji.setCodepoint(nextFreeCodepoint());
                byCodepoint.put(emoji.getCodepoint(), emoji.getId());
                dirty = true; // novo caractere: precisa ir para o arquivo
            }
            index(emoji);
        }

        // The codepoint must survive a restart: it is the character printed in every
        // message, sign and book already written in the world.
        if (dirty) {
            saveEmojis();
        }

        scanTextures();

        plugin.getLogger().info(emojis.size() + " emojis carregados de " + emojiFile.getName() + ".");
    }

    public synchronized void saveEmojis() {
        if (broken) return;
        if (emojiConfig == null) {
            emojiConfig = new YamlConfiguration();
        }

        emojiConfig.options().setHeader(HEADER);

        emojiConfig.set("emojis", null);
        ConfigurationSection section = emojiConfig.createSection("emojis");

        for (Emoji emoji : emojis.values()) {
            ConfigurationSection emojiSection = section.createSection(emoji.getId());
            emojiSection.set("code", emoji.getCode());
            emojiSection.set("char", emoji.getCodepoint());
            emojiSection.set("texture", emoji.getTexture());
            emojiSection.set("size", emoji.getSize());
            emojiSection.set("category", emoji.getCategory());
            if (emoji.isAnimated()) emojiSection.set("animated", true);
            if (emoji.isGlow()) emojiSection.set("glow", true);
            if (emoji.hasPermission()) emojiSection.set("permission", emoji.getPermission());
            if (emoji.getHeight() != null) emojiSection.set("height", emoji.getHeight());
            if (emoji.getAscent() != null) emojiSection.set("ascent", emoji.getAscent());
        }

        try {
            emojiConfig.save(emojiFile);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao salvar " + emojiFile.getName() + ": " + e.getMessage());
        }
    }

    public boolean isDirty() {
        return dirty;
    }

    /* ========================================================
     *  CADASTRO AUTOMATICO
     * ======================================================== */

    /**
     * Cadastra as PNGs soltas em {@code textures/} (categoria "general") e em
     * {@code textures/<categoria>/}.
     */
    private void scanTextures() {
        Set<File> used = new HashSet<>();
        for (Emoji emoji : emojis.values()) {
            used.add(textureFileOf(emoji));
        }

        File[] entries = textureFolder.listFiles();
        if (entries == null) return;
        Arrays.sort(entries);

        int before = emojis.size();
        boolean changed = false;
        for (File entry : entries) {
            if (entry.isDirectory()) {
                File[] files = entry.listFiles(File::isFile);
                if (files == null) continue;
                Arrays.sort(files);
                String category = TextureFiles.toId(entry.getName());
                for (File file : files) {
                    changed |= adopt(file, entry.getName() + "/" + file.getName(), category, used);
                }
            } else {
                changed |= adopt(entry, entry.getName(), "general", used);
            }
        }
        if (changed) {
            saveEmojis();
            plugin.getLogger().info("Cadastro automatico: " + (emojis.size() - before) + " emoji(s) novo(s).");
        }
    }

    private boolean adopt(File file, String relative, String category, Set<File> used) {
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".png") || used.contains(file)) return false;

        String id = TextureFiles.toId(file.getName());
        if (id.isEmpty()) {
            plugin.getLogger().warning("Nome de textura sem letras ou numeros: " + relative);
            return false;
        }
        String problem = problemOf(file);
        if (problem != null) {
            plugin.getLogger().warning("Textura ignorada (" + relative + "): " + problem);
            return false;
        }

        Emoji existing = emojis.get(id);
        if (existing == null) existing = byCode.get(id);
        if (existing != null) {
            if (hasTexture(existing)) {
                plugin.getLogger().warning("Textura ignorada (" + relative + "): o nome '" + id + "' ja esta em uso.");
                return false;
            }
            existing.setTexture(relative);
        } else {
            Emoji emoji = new Emoji(id, ":" + id + ":");
            emoji.setTexture(relative);
            emoji.setCategory(category);
            emoji.setCodepoint(nextFreeCodepoint());
            byCodepoint.put(emoji.getCodepoint(), id);
            index(emoji);
        }
        used.add(file);
        return true;
    }

    public String problemOf(File file) {
        try {
            if (file.length() > TextureFiles.MAX_BYTES) return "arquivo maior que 1 MB";
            return TextureFiles.problem(java.nio.file.Files.readAllBytes(file.toPath()));
        } catch (IOException e) {
            return "nao foi possivel ler: " + e.getMessage();
        }
    }

    /**
     * Grava a PNG baixada e cadastra o emoji. {@code id} e {@code category} ja
     * devem ter passado por {@link TextureFiles#toId}.
     */
    public synchronized void addTexture(String id, String category, byte[] data) throws IOException {
        String problem = TextureFiles.problem(data);
        if (problem != null) throw new IOException(problem);

        loadEmojis();
        if (broken) throw new IOException("o emojis.yml tem erro, corrija antes (veja o console)");
        Emoji existing = emojis.get(id);
        if (existing == null) existing = byCode.get(id);
        if (existing != null && hasTexture(existing)) {
            throw new IOException("ja existe um emoji com o nome '" + id + "'");
        }

        // Emoji ja cadastrado sem PNG: usa o arquivo que ele espera
        File target = existing != null ? textureFileOf(existing)
            : new File(textureFolder, (category.isEmpty() ? "" : category + "/") + id + ".png");
        if (target.exists()) throw new IOException("o arquivo " + target.getName() + " ja existe");
        target.getParentFile().mkdirs();
        java.nio.file.Files.write(target.toPath(), data);
        loadEmojis();
    }

    /* ========================================================
     *  REGISTRO
     * ======================================================== */

    private void index(Emoji emoji) {
        emojis.put(emoji.getId(), emoji);
        if (emoji.getCodeKey() != null) {
            Emoji previous = byCode.putIfAbsent(emoji.getCodeKey(), emoji);
            if (previous != null && !previous.getId().equals(emoji.getId())) {
                plugin.getLogger().warning(
                    "Codigo duplicado :" + emoji.getCodeKey() + ": '" + previous.getId() +
                    "' venceu, '" + emoji.getId() + "' nao responde a esse codigo."
                );
            }
        }
        categories.computeIfAbsent(emoji.getCategory(), key -> new ArrayList<>()).add(emoji);
    }

    private int nextFreeCodepoint() {
        for (int codepoint = EmojiUtils.PUA_START; codepoint <= EmojiUtils.PUA_END; codepoint++) {
            if (!byCodepoint.containsKey(codepoint)) return codepoint;
        }
        throw new IllegalStateException("Limite de " + (EmojiUtils.PUA_END - EmojiUtils.PUA_START + 1) + " emojis atingido");
    }

    /** Registers an emoji at runtime (API); the codepoint is handed out and saved. */
    public synchronized void register(Emoji emoji) {
        if (emoji == null || emoji.getId() == null) return;

        Emoji previous = emojis.get(emoji.getId());
        if (previous != null) {
            unregister(emoji.getId());
        }

        if (!emoji.hasCodepoint() || byCodepoint.containsKey(emoji.getCodepoint())) {
            emoji.setCodepoint(nextFreeCodepoint());
        }
        byCodepoint.put(emoji.getCodepoint(), emoji.getId());

        index(emoji);
        dirty = true;
        saveEmojis();
    }

    /** Removes an emoji (API), freeing its codepoint. */
    public synchronized boolean unregister(String id) {
        Emoji removed = emojis.remove(id);
        if (removed == null) return false;

        if (removed.getCodeKey() != null) {
            byCode.remove(removed.getCodeKey(), removed);
        }
        List<Emoji> category = categories.get(removed.getCategory());
        if (category != null) {
            category.remove(removed);
            if (category.isEmpty()) categories.remove(removed.getCategory());
        }
        byCodepoint.remove(removed.getCodepoint(), removed.getId());
        dirty = true;
        return true;
    }

    /* ========================================================
     *  CONSULTAS
     * ======================================================== */

    public synchronized Emoji getEmoji(String id) {
        return emojis.get(id);
    }

    /** Accepts {@code :heart:} and {@code heart}. */
    public Emoji getEmojiByCode(String code) {
        String key = EmojiUtils.normalizeCode(code);
        return key == null ? null : byCode.get(key);
    }

    public Emoji getEmojiByCodepoint(int codepoint) {
        String id = byCodepoint.get(codepoint);
        return id == null ? null : emojis.get(id);
    }

    public synchronized List<Emoji> getEmojis() {
        return new ArrayList<>(emojis.values());
    }

    public List<Emoji> getEmojisByCategory(String category) {
        return new ArrayList<>(categories.getOrDefault(category, Collections.emptyList()));
    }

    /** Sorted copy, so the GUI and the commands always list the same order. */
    public List<String> getCategories() {
        List<String> result = new ArrayList<>(categories.keySet());
        Collections.sort(result, String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    public int getEmojiCount() {
        return emojis.size();
    }

    public List<Emoji> searchEmojis(String query) {
        List<Emoji> results = new ArrayList<>();
        if (query == null) return results;
        String lowerQuery = query.toLowerCase(Locale.ROOT);
        for (Emoji emoji : emojis.values()) {
            if (emoji.getId().toLowerCase(Locale.ROOT).contains(lowerQuery) ||
                emoji.getCode().toLowerCase(Locale.ROOT).contains(lowerQuery) ||
                emoji.getCategory().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                results.add(emoji);
            }
        }
        return results;
    }

    /* ========================================================
     *  TEXTURAS
     * ======================================================== */

    /**
     * PNG of an emoji inside {@code plugins/Saphira/textures/}. The {@code texture}
     * field is optional: it defaults to {@code <id>.png}. Only the file name is used
     * (the folder is flat), which also fixes the old {@code textures/emojis/x.png}
     * paths from previous versions.
     */
    public File textureFileOf(Emoji emoji) {
        if (emoji == null) return null;
        String name = emoji.getTexture();
        if (name == null || name.isBlank()) {
            name = emoji.getId();
        }
        name = name.replace('\\', '/');
        if (!name.toLowerCase(Locale.ROOT).endsWith(".png")) {
            name += ".png";
        }
        // Subpasta de categoria (um nivel so, sem "..")
        if (name.matches("[^/]+/[^/]+") && !name.startsWith("..")) {
            File nested = new File(textureFolder, name);
            if (nested.isFile()) return nested;
        }
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        if (name.isBlank()) name = emoji.getId();
        if (!name.toLowerCase(Locale.ROOT).endsWith(".png")) {
            name += ".png";
        }
        return new File(textureFolder, name);
    }

    public boolean hasTexture(Emoji emoji) {
        File file = textureFileOf(emoji);
        return file != null && file.isFile();
    }

    /** Emojis without a PNG in the textures folder: they get no glyph in the pack. */
    public List<Emoji> getEmojisWithoutTexture() {
        List<Emoji> missing = new ArrayList<>();
        for (Emoji emoji : emojis.values()) {
            if (!hasTexture(emoji)) missing.add(emoji);
        }
        return missing;
    }

    private void writeTextureReadme() {
        File readme = new File(textureFolder, "LEIA-ME.txt");
        List<String> lines = List.of(
            "Coloque aqui as texturas dos emojis, uma PNG por emoji.",
            "O nome do arquivo vira o codigo (foguete.png = :foguete:).",
            "Uma subpasta vira a categoria (racing/turbo.png).",
            "",
            "Nome do arquivo: <id do emoji>.png  (ex: heart.png)",
            "Tamanho recomendado: quadrado (16x16, 32x32, 64x64...) com transparencia.",
            "",
            "O nome pode ser trocado no emojis.yml, no campo 'texture'.",
            "Depois rode /saphira pack (cadastra, monta e envia)."
        );
        try (java.io.Writer writer = new java.io.OutputStreamWriter(
            new java.io.FileOutputStream(readme), java.nio.charset.StandardCharsets.UTF_8
        )) {
            for (String line : lines) {
                writer.write(line + System.lineSeparator());
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Nao foi possivel criar o LEIA-ME das texturas: " + e.getMessage());
        }
    }

    /* ========================================================
     *  PADROES
     * ======================================================== */

    private void createDefaultEmojis() {
        emojiConfig = new YamlConfiguration();
        ConfigurationSection section = emojiConfig.createSection("emojis");
        emojiConfig.options().setHeader(HEADER);

        int slot = EmojiUtils.PUA_START;
        // Racing
        slot = addDefaultEmoji(section, "checkered_flag", ":checkered:", "racing", slot);
        slot = addDefaultEmoji(section, "yellow_flag", ":yellow_flag:", "racing", slot);
        slot = addDefaultEmoji(section, "red_flag", ":red_flag:", "racing", slot);
        slot = addDefaultEmoji(section, "green_flag", ":green_flag:", "racing", slot);
        slot = addDefaultEmoji(section, "trophy", ":trophy:", "competition", slot);
        slot = addDefaultEmoji(section, "medal_gold", ":medal_gold:", "competition", slot);
        slot = addDefaultEmoji(section, "medal_silver", ":medal_silver:", "competition", slot);
        slot = addDefaultEmoji(section, "medal_bronze", ":medal_bronze:", "competition", slot);
        slot = addDefaultEmoji(section, "drift", ":drift:", "actions", slot);
        slot = addDefaultEmoji(section, "boost", ":boost:", "actions", slot);
        // General
        slot = addDefaultEmoji(section, "heart", ":heart:", "general", slot);
        slot = addDefaultEmoji(section, "fire", ":fire:", "general", slot);
        slot = addDefaultEmoji(section, "star", ":star:", "general", slot);
        slot = addDefaultEmoji(section, "check", ":check:", "general", slot);
        addDefaultEmoji(section, "cross", ":cross:", "general", slot);

        try {
            emojiConfig.save(emojiFile);
            plugin.getLogger().info("Arquivo de emojis padrao criado em " + emojiFile.getName() + ".");
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao criar emojis padrao: " + e.getMessage());
        }
    }

    private int addDefaultEmoji(ConfigurationSection section, String id, String code, String category, int codepoint) {
        ConfigurationSection emojiSection = section.createSection(id);
        emojiSection.set("code", code);
        emojiSection.set("char", codepoint);
        emojiSection.set("texture", id + ".png");
        emojiSection.set("category", category);
        emojiSection.set("size", 16);
        return codepoint + 1;
    }
}
