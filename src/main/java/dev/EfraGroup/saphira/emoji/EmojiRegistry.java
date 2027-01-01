package dev.EfraGroup.saphira.emoji;

import dev.EfraGroup.saphira.Saphira;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;

/**
 * Registro central dos emojis: carrega/salva o {@code emojis.yml}, guarda as
 * texturas em {@code plugins/Saphira/textures/} e publica um snapshot imutavel
 * para leituras sem lock (chat, TAB, GUI, comandos).
 *
 * <p>Arquivo ({@code emojis.yml}):</p>
 * <pre>
 * emojis:
 *   heart:
 *     code: :heart:
 *     char: 57344
 *     texture: heart.png
 *     category: general
 *     name: Coracao        # opcional (nome personalizado)
 * categories:
 *   - general
 *   - racing
 * </pre>
 *
 * <p>A lista {@code categories} guarda as categorias criadas (inclusive as
 * vazias); categorias usadas por emojis tambem entram automaticamente.</p>
 */
public class EmojiRegistry {

    private static final String GENERAL_CATEGORY = "general";

    /** Cabecalho do emojis.yml, escrito tanto na criacao quanto no save normal. */
    private static final List<String> HEADER = List.of(
        "Saphira - emojis",
        "",
        "code:       :codigo: escrito no chat, placas, livros e TAB",
        "char:       codepoint na Private Use Area; NAO mude, e o caractere que ja esta gravado no mundo",
        "texture:    arquivo dentro de plugins/Saphira/textures (.png)",
        "size:       resolucao da PNG (informativo)",
        "category:   categoria do emoji (organiza a GUI e a busca)",
        "name:       opcional, nome personalizado (exibicao e busca)",
        "height:     opcional, altura do glifo em pixels (default: emoji.font-height)",
        "ascent:     opcional, pixels acima da linha de base (default: emoji.font-ascent)",
        "glow:       brilho no menu",
        "animated:   marcado como animado (font bitmap do vanilla nao anima)",
        "permission: permissao extra para usar este emoji",
        "",
        "categories: lista de categorias criadas pelos comandos (general e sempre padrao)"
    );

    /** Resultado de remover um emoji. */
    public record RemoveResult(Emoji emoji, boolean textureDeleted, String textureNote) {
    }

    /** Resultado de excluir uma categoria. */
    public record CategoryDeleteResult(String category, int movedEmojis) {
    }

    /** Resultado de mover um emoji para/de uma categoria. */
    public record CategoryAssignResult(Emoji emoji, String category, boolean createdCategory, boolean changed) {
    }

    /** Snapshot imutavel publicado a cada alteracao. */
    private record Snapshot(
        List<Emoji> emojis,
        Map<String, Emoji> byId,
        Map<Integer, Emoji> byCodepoint,
        Map<String, List<Emoji>> byCategory,
        List<String> categories,
        EmojiSearchIndex search
    ) {
        static Snapshot empty() {
            return new Snapshot(
                List.of(),
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptyMap(),
                List.of(GENERAL_CATEGORY),
                EmojiSearchIndex.empty()
            );
        }
    }

    private final Logger logger;
    private final File emojiFile;
    private final File textureFolder;

    /** id -> emoji, em ordem de arquivo. Guardado por {@code this}. */
    private final Map<String, Emoji> emojis = new LinkedHashMap<>();
    /** Categorias definidas explicitamente (criadas ou usadas); guardado por {@code this}. */
    private final Set<String> definedCategories = new LinkedHashSet<>();

    private volatile Snapshot snapshot = Snapshot.empty();

    private YamlConfiguration emojiConfig;
    private boolean dirty;
    /** emojis.yml com erro: nada e gravado ate o admin corrigir. */
    private boolean broken;

    public EmojiRegistry(Saphira plugin) {
        this(plugin.getDataFolder(), plugin.getLogger());
    }

    /** Construtor sem Bukkit, usado pelos testes (data folder + logger). */
    public EmojiRegistry(File dataFolder) {
        this(dataFolder, Logger.getLogger("Saphira-Test"));
    }

    public EmojiRegistry(File dataFolder, Logger logger) {
        this.logger = logger;
        this.emojiFile = new File(dataFolder, "emojis.yml");
        this.textureFolder = new File(dataFolder, "textures");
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

    /**
     * Le (ou cria) o emojis.yml e as texturas. A troca do snapshot e atomica:
     * quem esta lendo (chat/TAB) continua vendo o estado antigo ate o novo
     * estar completo.
     */
    public synchronized void loadEmojis() {
        if (!textureFolder.exists()) {
            textureFolder.mkdirs();
            writeTextureReadme();
        }

        if (!emojiFile.exists()) {
            createDefaultEmojis();
        }

        YamlConfiguration loaded = new YamlConfiguration();
        try {
            loaded.load(emojiFile);
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            broken = true;
            logger.severe("emojis.yml invalido, nada foi alterado: " + e.getMessage());
            return;
        }
        broken = false;

        ConfigurationSection section = loaded.getConfigurationSection("emojis");
        if (section == null) {
            logger.warning("Nenhuma secao 'emojis' encontrada em " + emojiFile.getName() + "!");
            section = loaded.createSection("emojis");
        }

        Map<String, Emoji> loadedEmojis = new LinkedHashMap<>();
        Set<Integer> usedCodepoints = new HashSet<>();
        boolean needsSave = false;

        for (String id : section.getKeys(false)) {
            ConfigurationSection emojiSection = section.getConfigurationSection(id);
            if (emojiSection == null) continue;

            Emoji emoji = new Emoji(id, emojiSection.getString("code", id));
            emoji.setTexture(emojiSection.getString("texture", ""));
            emoji.setSize(emojiSection.getInt("size", 16));
            String rawCategory = emojiSection.getString("category", GENERAL_CATEGORY);
            emoji.setCategory(rawCategory);
            if (!emoji.getCategory().equals(rawCategory)) needsSave = true;
            String rawName = emojiSection.getString("name", "");
            emoji.setCustomName(rawName);
            if ((rawName != null && !rawName.isBlank()) && !emoji.hasCustomName()) needsSave = true;
            emoji.setAnimated(emojiSection.getBoolean("animated", false));
            emoji.setGlow(emojiSection.getBoolean("glow", false));
            emoji.setPermission(emojiSection.getString("permission", ""));
            if (emojiSection.isInt("height")) emoji.setHeight(emojiSection.getInt("height"));
            if (emojiSection.isInt("ascent")) emoji.setAscent(emojiSection.getInt("ascent"));

            int stored = emojiSection.getInt("char", -1);
            if (EmojiUtils.isValidCodepoint(stored) && usedCodepoints.add(stored)) {
                emoji.setCodepoint(stored);
            } else if (EmojiUtils.isValidCodepoint(stored)) {
                logger.warning("Codepoint duplicado em '" + id + "' (U+" + String.format("%04X", stored) + "); um novo sera atribuido.");
                needsSave = true;
            }
            loadedEmojis.put(id, emoji);
        }

        // Segundo passo: quem ainda nao tem 'char' recebe o primeiro PUA livre.
        for (Emoji emoji : loadedEmojis.values()) {
            if (emoji.hasCodepoint()) continue;
            Integer free = freeCodepoint(usedCodepoints);
            if (free == null) {
                logger.severe("Limite de emojis PUA atingido; '" + emoji.getId() + "' ficou sem caractere.");
                continue;
            }
            emoji.setCodepoint(free);
            usedCodepoints.add(free);
            needsSave = true;
        }

        Set<String> loadedCategories = new LinkedHashSet<>();
        for (String raw : loaded.getStringList("categories")) {
            String category = EmojiUtils.normalizeCategory(raw);
            if (!category.isEmpty()) loadedCategories.add(category);
        }

        // Publica o estado carregado e completa com as texturas soltas da pasta.
        emojis.clear();
        emojis.putAll(loadedEmojis);
        definedCategories.clear();
        definedCategories.addAll(loadedCategories);
        emojiConfig = loaded;
        dirty = false;

        boolean scanned = scanTextures();
        rebuildSnapshot();

        if (needsSave || scanned) {
            dirty = true;
            saveEmojis();
        }

        logger.info(emojis.size() + " emojis carregados de " + emojiFile.getName() + ".");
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
            if (emoji.hasCustomName()) emojiSection.set("name", emoji.getCustomName());
            if (emoji.isAnimated()) emojiSection.set("animated", true);
            if (emoji.isGlow()) emojiSection.set("glow", true);
            if (emoji.hasPermission()) emojiSection.set("permission", emoji.getPermission());
            if (emoji.getHeight() != null) emojiSection.set("height", emoji.getHeight());
            if (emoji.getAscent() != null) emojiSection.set("ascent", emoji.getAscent());
        }

        emojiConfig.set("categories", new ArrayList<>(allCategories()));

        File parent = emojiFile.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        File tmp = new File(parent, emojiFile.getName() + ".tmp");
        try {
            emojiConfig.save(tmp);
            try {
                Files.move(tmp.toPath(), emojiFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp.toPath(), emojiFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException e) {
            logger.severe("Erro ao salvar " + emojiFile.getName() + ": " + e.getMessage());
            dirty = true;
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
     *
     * @return true se algum emoji foi criado/atualizado
     */
    private boolean scanTextures() {
        File[] entries = textureFolder.listFiles();
        if (entries == null) return false;
        Arrays.sort(entries);

        Set<File> used = new HashSet<>();
        Set<Integer> takenCodepoints = new HashSet<>();
        Map<String, Emoji> byCode = new HashMap<>();
        for (Emoji emoji : emojis.values()) {
            File file = textureFileOf(emoji);
            if (file != null) used.add(file.getAbsoluteFile());
            if (emoji.hasCodepoint()) takenCodepoints.add(emoji.getCodepoint());
            String codeKey = EmojiUtils.normalizeName(EmojiUtils.normalizeCode(emoji.getCode()));
            if (codeKey != null) byCode.putIfAbsent(codeKey, emoji);
        }

        int before = emojis.size();
        boolean changed = false;
        for (File entry : entries) {
            if (entry.isDirectory()) {
                File[] files = entry.listFiles(File::isFile);
                if (files == null) continue;
                Arrays.sort(files);
                String category = EmojiUtils.normalizeCategory(entry.getName());
                if (category.isEmpty()) category = GENERAL_CATEGORY;
                for (File file : files) {
                    changed |= adopt(file, entry.getName() + "/" + file.getName(), category, used, byCode, takenCodepoints);
                }
            } else {
                changed |= adopt(entry, entry.getName(), GENERAL_CATEGORY, used, byCode, takenCodepoints);
            }
        }
        if (changed) {
            logger.info("Cadastro automatico: " + (emojis.size() - before) + " emoji(s) novo(s).");
        }
        return changed;
    }

    private boolean adopt(File file, String relative, String category, Set<File> used,
                          Map<String, Emoji> byCode, Set<Integer> takenCodepoints) {
        File absolute = file.getAbsoluteFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".png") || used.contains(absolute)) return false;

        String id = TextureFiles.toId(file.getName());
        if (id.isEmpty()) {
            logger.warning("Nome de textura sem letras ou numeros: " + relative);
            return false;
        }
        String problem = problemOf(file);
        if (problem != null) {
            logger.warning("Textura ignorada (" + relative + "): " + problem);
            return false;
        }

        Emoji existing = emojis.get(id);
        if (existing == null) {
            String codeKey = EmojiUtils.normalizeName(EmojiUtils.normalizeCode(id));
            if (codeKey != null) existing = byCode.get(codeKey);
        }
        if (existing != null) {
            if (hasTexture(existing)) {
                logger.warning("Textura ignorada (" + relative + "): o nome '" + id + "' ja esta em uso.");
                return false;
            }
            existing.setTexture(relative);
            used.add(absolute);
            return true;
        }

        Integer free = freeCodepoint(takenCodepoints);
        if (free == null) {
            logger.severe("Limite de emojis PUA atingido; textura ignorada: " + relative);
            return false;
        }
        Emoji emoji = new Emoji(id, ":" + id + ":");
        emoji.setTexture(relative);
        emoji.setCategory(category);
        emoji.setCodepoint(free);
        takenCodepoints.add(free);
        emojis.put(id, emoji);
        String codeKey = EmojiUtils.normalizeName(EmojiUtils.normalizeCode(emoji.getCode()));
        if (codeKey != null) byCode.putIfAbsent(codeKey, emoji);
        used.add(absolute);
        return true;
    }

    public String problemOf(File file) {
        try {
            if (file.length() > TextureFiles.MAX_BYTES) return "arquivo maior que 1 MB";
            return TextureFiles.problem(Files.readAllBytes(file.toPath()));
        } catch (IOException e) {
            return "nao foi possivel ler: " + e.getMessage();
        }
    }

    /* ========================================================
     *  ADICIONAR / REMOVER
     * ======================================================== */

    /**
     * Compatibilidade com a assinatura antiga: adiciona a textura sem nome
     * personalizado.
     */
    public synchronized void addTexture(String id, String category, byte[] data) throws IOException {
        addEmoji(id, category == null || category.isBlank() ? null : category, null, data);
    }

    private record PreparedAdd(String id, String category, String customName, Emoji existing) {
    }

    /**
     * Checa tudo que da para checar sem baixar a imagem (id, categoria, nome
     * personalizado, duplicatas e conflitos de identificador).
     *
     * @return descricao do problema, ou {@code null} quando o cadastro e valido
     */
    public synchronized String describeAddProblem(String rawId, String rawCategory, String rawCustomName) {
        try {
            prepareAdd(rawId, rawCategory, rawCustomName);
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    private PreparedAdd prepareAdd(String rawId, String rawCategory, String rawCustomName) {
        if (broken) {
            throw new IllegalArgumentException("o emojis.yml esta com erro; corrija antes (veja o console)");
        }
        String id = TextureFiles.toId(rawId);
        if (id.isEmpty()) {
            throw new IllegalArgumentException("Nome invalido: use letras ou numeros.");
        }

        String category = null;
        if (rawCategory != null && !rawCategory.isBlank()) {
            category = EmojiUtils.normalizeCategory(rawCategory);
            if (category.isEmpty()) {
                throw new IllegalArgumentException("Categoria invalida: " + rawCategory + " (use letras ou numeros).");
            }
        }

        String customName = null;
        if (rawCustomName != null && !rawCustomName.isBlank()) {
            customName = EmojiUtils.cleanCustomName(rawCustomName);
            if (customName == null) {
                throw new IllegalArgumentException("Nome personalizado invalido.");
            }
        }

        Emoji existing = emojis.get(id);
        if (existing != null && hasTexture(existing)) {
            throw new IllegalArgumentException("Ja existe um emoji com o identificador '" + id + "'.");
        }

        String code = existing != null ? existing.getCode() : ":" + id + ":";
        String conflict = snapshot.search().findConflict(id, code, customName,
            existing != null ? existing.getId() : null);
        if (conflict != null) {
            throw new IllegalArgumentException(conflict);
        }

        if (existing == null) {
            String folder = category == null || category.equals(GENERAL_CATEGORY) ? "" : category + "/";
            File target = new File(textureFolder, folder + id + ".png");
            if (target.exists()) {
                throw new IllegalArgumentException("O arquivo textures/" + folder + id + ".png ja existe.");
            }
        }
        return new PreparedAdd(id, category, customName, existing);
    }

    /**
     * Valida a imagem, grava a PNG em {@code textures/} e cadastra o emoji.
     * Se ja existir um emoji com o id mas sem textura, completa o cadastro em
     * vez de duplicar.
     *
     * @param rawId       nome/id informado (normalizado com {@link TextureFiles#toId})
     * @param rawCategory categoria; {@code null}/vazio usa "general" (novo) ou mantem a atual
     * @param rawCustomName nome personalizado opcional
     * @param data        bytes da PNG
     * @return o emoji cadastrado/atualizado
     * @throws IOException              arquivo invalido ou falha de escrita
     * @throws IllegalArgumentException id/categoria/nome invalidos, duplicata ou conflito
     */
    public synchronized Emoji addEmoji(String rawId, String rawCategory, String rawCustomName, byte[] data) throws IOException {
        String problem = TextureFiles.problem(data);
        if (problem != null) throw new IOException(problem);

        PreparedAdd prepared = prepareAdd(rawId, rawCategory, rawCustomName);
        String id = prepared.id();
        String category = prepared.category();
        String customName = prepared.customName();
        Emoji existing = prepared.existing();

        File target;
        String relative;
        if (existing != null) {
            target = textureFileOf(existing);
            if (target == null) throw new IOException("nao foi possivel resolver o caminho da textura");
            relative = textureFolder.toPath().relativize(target.toPath()).toString().replace('\\', '/');
        } else {
            String folder = category == null || category.equals(GENERAL_CATEGORY) ? "" : category + "/";
            relative = folder + id + ".png";
            target = new File(textureFolder, relative);
        }

        File parent = target.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        try {
            Files.write(target.toPath(), data);
        } catch (IOException e) {
            throw new IOException("nao foi possivel gravar a textura: " + e.getMessage(), e);
        }

        int[] size = TextureFiles.pngSize(data);
        int pixelSize = size == null ? 16 : Math.max(size[0], size[1]);

        Emoji emoji;
        if (existing != null) {
            emoji = existing;
            emoji.setTexture(relative);
            emoji.setSize(pixelSize);
            if (category != null) emoji.setCategory(category);
            if (customName != null) emoji.setCustomName(customName);
        } else {
            emoji = new Emoji(id, ":" + id + ":");
            emoji.setTexture(relative);
            emoji.setSize(pixelSize);
            emoji.setCategory(category == null ? GENERAL_CATEGORY : category);
            emoji.setCustomName(customName);
            Integer free = freeCodepoint(usedCodepoints());
            if (free == null) {
                target.delete();
                throw new IOException("limite de emojis PUA atingido");
            }
            emoji.setCodepoint(free);
            emojis.put(id, emoji);
        }
        if (category != null) definedCategories.add(category);

        dirty = true;
        saveEmojis();
        rebuildSnapshot();
        return emoji;
    }

    /**
     * Remove o emoji (por id, codigo ou nome personalizado), apaga a textura
     * quando nenhum outro emoji usa o mesmo arquivo e atualiza o snapshot.
     *
     * @return resultado da remocao, ou {@code null} quando nao encontrado
     */
    public synchronized RemoveResult removeEmoji(String identifier) {
        requireWritable();
        Emoji emoji = snapshot.search().resolve(identifier);
        if (emoji == null) return null;

        File textureFile = textureFileOf(emoji);
        emojis.remove(emoji.getId());

        boolean deleted = false;
        String note;
        if (textureFile == null) {
            note = "sem textura";
        } else if (!textureFile.isFile()) {
            note = "a textura nao existia no disco";
        } else {
            boolean usedByOther = false;
            for (Emoji other : emojis.values()) {
                File otherFile = textureFileOf(other);
                if (otherFile != null && sameFile(otherFile, textureFile)) {
                    usedByOther = true;
                    break;
                }
            }
            if (usedByOther) {
                note = "textura mantida: usada por outro emoji";
            } else if (!isInsideTextures(textureFile)) {
                note = "textura mantida: fora da pasta textures";
            } else {
                try {
                    deleted = Files.deleteIfExists(textureFile.toPath());
                    cleanupEmptyFolders(textureFile.getParentFile());
                    note = deleted ? "textura removida" : "a textura nao existia no disco";
                } catch (IOException e) {
                    note = "nao foi possivel apagar a textura: " + e.getMessage();
                    logger.warning("Falha ao apagar textura de '" + emoji.getId() + "': " + e.getMessage());
                }
            }
        }

        dirty = true;
        saveEmojis();
        rebuildSnapshot();
        return new RemoveResult(emoji, deleted, note);
    }

    /** Registra um emoji em runtime (API); o codepoint e distribuido e salvo. */
    public synchronized void register(Emoji emoji) {
        if (emoji == null || emoji.getId() == null) return;
        requireWritable();

        Emoji previous = emojis.remove(emoji.getId());
        if (!emoji.hasCodepoint()) {
            Integer free = freeCodepoint(usedCodepoints());
            if (free != null) emoji.setCodepoint(free);
        } else {
            Emoji owner = snapshot.byCodepoint().get(emoji.getCodepoint());
            if (owner != null && !owner.getId().equals(emoji.getId())) {
                Integer free = freeCodepoint(usedCodepoints());
                if (free != null) emoji.setCodepoint(free);
            }
        }
        emojis.put(emoji.getId(), emoji);
        if (previous != null) {
            logger.info("Emoji '" + emoji.getId() + "' substituido via API.");
        }
        dirty = true;
        saveEmojis();
        rebuildSnapshot();
    }

    /**
     * Remove um emoji via API (sem apagar a textura), liberando o codepoint.
     * Use {@link #removeEmoji(String)} para o gerenciamento completo.
     */
    public synchronized boolean unregister(String id) {
        if (broken) return false;
        Emoji removed = emojis.remove(id);
        if (removed == null) return false;
        dirty = true;
        saveEmojis();
        rebuildSnapshot();
        return true;
    }

    /* ========================================================
     *  CATEGORIAS
     * ======================================================== */

    /** Cria uma categoria (persistida mesmo vazia). */
    public synchronized String createCategory(String rawName) {
        requireWritable();
        String name = EmojiUtils.normalizeCategory(rawName);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Nome de categoria invalido: use letras ou numeros.");
        }
        if (allCategories().contains(name)) {
            throw new IllegalArgumentException("A categoria '" + name + "' ja existe.");
        }
        definedCategories.add(name);
        dirty = true;
        saveEmojis();
        rebuildSnapshot();
        return name;
    }

    /** Exclui uma categoria; os emojis dela vao para "general". */
    public synchronized CategoryDeleteResult deleteCategory(String rawName) {
        requireWritable();
        String name = EmojiUtils.normalizeCategory(rawName);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Nome de categoria invalido.");
        }
        if (name.equals(GENERAL_CATEGORY)) {
            throw new IllegalArgumentException("A categoria 'general' e a padrao e nao pode ser excluida.");
        }
        if (!allCategories().contains(name)) {
            throw new IllegalArgumentException("Categoria nao encontrada: " + rawName);
        }
        int moved = 0;
        for (Emoji emoji : emojis.values()) {
            if (emoji.getCategory().equals(name)) {
                emoji.setCategory(GENERAL_CATEGORY);
                moved++;
            }
        }
        definedCategories.remove(name);
        dirty = true;
        saveEmojis();
        rebuildSnapshot();
        return new CategoryDeleteResult(name, moved);
    }

    /** Move um emoji para uma categoria (cria a categoria se ainda nao existir). */
    public synchronized CategoryAssignResult addEmojiToCategory(String identifier, String rawCategory) {
        requireWritable();
        Emoji emoji = resolveOrThrow(identifier);
        String category = EmojiUtils.normalizeCategory(rawCategory);
        if (category.isEmpty()) {
            throw new IllegalArgumentException("Categoria invalida: " + rawCategory);
        }
        boolean created = !allCategories().contains(category);
        boolean changed = !emoji.getCategory().equals(category);
        if (created) definedCategories.add(category);
        if (changed) emoji.setCategory(category);
        if (created || changed) {
            dirty = true;
            saveEmojis();
        }
        rebuildSnapshot();
        return new CategoryAssignResult(emoji, category, created, changed);
    }

    /** Remove um emoji da categoria atual (volta para "general"). */
    public synchronized CategoryAssignResult removeEmojiFromCategory(String identifier, String rawCategory) {
        requireWritable();
        Emoji emoji = resolveOrThrow(identifier);
        String current = emoji.getCategory();
        if (rawCategory != null && !rawCategory.isBlank()) {
            String category = EmojiUtils.normalizeCategory(rawCategory);
            if (!category.equals(current)) {
                throw new IllegalArgumentException(
                    "O emoji '" + emoji.getId() + "' nao esta em '" + rawCategory + "' (categoria atual: " + current + ")."
                );
            }
        }
        if (current.equals(GENERAL_CATEGORY)) {
            throw new IllegalArgumentException("O emoji '" + emoji.getId() + "' ja esta na categoria padrao 'general'.");
        }
        emoji.setCategory(GENERAL_CATEGORY);
        dirty = true;
        saveEmojis();
        rebuildSnapshot();
        return new CategoryAssignResult(emoji, GENERAL_CATEGORY, false, true);
    }

    /** Define/limpa o nome personalizado de um emoji. */
    public synchronized Emoji setCustomName(String identifier, String rawName) {
        requireWritable();
        Emoji emoji = resolveOrThrow(identifier);
        String name = EmojiUtils.cleanCustomName(rawName);
        if (rawName != null && !rawName.isBlank() && name == null) {
            throw new IllegalArgumentException("Nome personalizado invalido.");
        }
        if (name != null) {
            String conflict = snapshot.search().findConflict(emoji.getId(), emoji.getCode(), name, emoji.getId());
            if (conflict != null) throw new IllegalArgumentException(conflict);
        }
        emoji.setCustomName(name);
        dirty = true;
        saveEmojis();
        rebuildSnapshot();
        return emoji;
    }

    private Emoji resolveOrThrow(String identifier) {
        Emoji emoji = snapshot.search().resolve(identifier);
        if (emoji == null) {
            throw new IllegalArgumentException("Emoji nao encontrado: " + identifier);
        }
        return emoji;
    }

    /** Bloqueia alteracoes enquanto o emojis.yml estiver quebrado (nada seria salvo). */
    private void requireWritable() {
        if (broken) {
            throw new IllegalStateException("O emojis.yml esta com erro; corrija o arquivo antes (veja o console).");
        }
    }

    /* ========================================================
     *  CONSULTAS
     * ======================================================== */

    public Emoji getEmoji(String id) {
        if (id == null) return null;
        return snapshot.byId().get(id.toLowerCase(Locale.ROOT));
    }

    /** Aceita {@code :heart:}, {@code heart}, id ou nome personalizado. */
    public Emoji getEmojiByCode(String code) {
        if (code == null) return null;
        return snapshot.search().resolve(code);
    }

    /** Resolve id, codigo ({@code :code:}) ou nome personalizado. */
    public Emoji resolveEmoji(String query) {
        if (query == null) return null;
        return snapshot.search().resolve(query);
    }

    public Emoji getEmojiByCodepoint(int codepoint) {
        return snapshot.byCodepoint().get(codepoint);
    }

    public List<Emoji> getEmojis() {
        return snapshot.emojis();
    }

    public List<Emoji> getEmojisByCategory(String category) {
        String key = EmojiUtils.normalizeCategory(category);
        if (key.isEmpty()) return List.of();
        return snapshot.byCategory().getOrDefault(key, List.of());
    }

    /** Categorias existentes (definidas + usadas + "general"), ordenadas. */
    public List<String> getCategories() {
        return snapshot.categories();
    }

    public int getEmojiCount() {
        return snapshot.emojis().size();
    }

    /** Busca avancada ordenada por relevancia (ver {@link EmojiSearchIndex}). */
    public List<Emoji> searchEmojis(String query) {
        return snapshot.search().search(query);
    }

    public List<Emoji> searchEmojis(String query, int limit) {
        return snapshot.search().search(query, limit);
    }

    /* ========================================================
     *  TEXTURAS
     * ======================================================== */

    /**
     * PNG of an emoji inside {@code plugins/Saphira/textures/}. The {@code texture}
     * field is optional: it defaults to {@code <id>.png}. Subpasta de categoria
     * ({@code categoria/arquivo.png}) e suportada; o nome puro tambem funciona.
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
        for (Emoji emoji : snapshot.emojis()) {
            if (!hasTexture(emoji)) missing.add(emoji);
        }
        return missing;
    }

    private boolean isInsideTextures(File file) {
        try {
            java.nio.file.Path root = textureFolder.getCanonicalFile().toPath();
            java.nio.file.Path target = file.getCanonicalFile().toPath();
            return target.startsWith(root) && !target.equals(root);
        } catch (IOException e) {
            return false;
        }
    }

    private boolean sameFile(File a, File b) {
        try {
            return a.getCanonicalFile().equals(b.getCanonicalFile());
        } catch (IOException e) {
            return a.getAbsoluteFile().equals(b.getAbsoluteFile());
        }
    }

    /** Remove subpastas vazias dentro de textures (nunca a propria textures). */
    private void cleanupEmptyFolders(File folder) {
        try {
            File root = textureFolder.getCanonicalFile();
            File current = folder == null ? null : folder.getCanonicalFile();
            while (current != null && !current.equals(root) && current.toPath().startsWith(root.toPath())) {
                String[] children = current.list();
                if (children == null || children.length > 0) break;
                if (!current.delete()) break;
                current = current.getParentFile();
            }
        } catch (IOException ignored) {
            // limpeza e apenas cosmetica
        }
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
            "Categorias e nomes personalizados tambem podem ser definidos pelos comandos",
            "/saphira emoji add e /saphira category.",
            "Depois rode /saphira pack (cadastra, monta e envia)."
        );
        try (java.io.Writer writer = new java.io.OutputStreamWriter(
            new java.io.FileOutputStream(readme), java.nio.charset.StandardCharsets.UTF_8
        )) {
            for (String line : lines) {
                writer.write(line + System.lineSeparator());
            }
        } catch (IOException e) {
            logger.warning("Nao foi possivel criar o LEIA-ME das texturas: " + e.getMessage());
        }
    }

    /* ========================================================
     *  INDICES / SNAPSHOT
     * ======================================================== */

    private void rebuildSnapshot() {
        List<Emoji> list = List.copyOf(emojis.values());
        Map<String, Emoji> byId = new HashMap<>();
        Map<Integer, Emoji> byCodepoint = new HashMap<>();
        Map<String, List<Emoji>> byCategory = new LinkedHashMap<>();

        for (Emoji emoji : list) {
            byId.put(emoji.getId().toLowerCase(Locale.ROOT), emoji);
            if (emoji.hasCodepoint()) byCodepoint.put(emoji.getCodepoint(), emoji);
            byCategory.computeIfAbsent(emoji.getCategory(), key -> new ArrayList<>()).add(emoji);
        }

        Map<String, List<Emoji>> immutableByCategory = new LinkedHashMap<>();
        byCategory.forEach((key, value) -> immutableByCategory.put(key, List.copyOf(value)));

        snapshot = new Snapshot(
            list,
            Collections.unmodifiableMap(byId),
            Collections.unmodifiableMap(byCodepoint),
            Collections.unmodifiableMap(immutableByCategory),
            List.copyOf(allCategories()),
            EmojiSearchIndex.of(list)
        );
    }

    /** Categorias existentes: "general" + definidas + usadas por emojis. */
    private List<String> allCategories() {
        TreeSet<String> all = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        all.add(GENERAL_CATEGORY);
        all.addAll(definedCategories);
        for (Emoji emoji : emojis.values()) {
            all.add(emoji.getCategory());
        }
        return new ArrayList<>(all);
    }

    private Set<Integer> usedCodepoints() {
        Set<Integer> used = new HashSet<>();
        for (Emoji emoji : emojis.values()) {
            if (emoji.hasCodepoint()) used.add(emoji.getCodepoint());
        }
        return used;
    }

    private static Integer freeCodepoint(Set<Integer> used) {
        for (int codepoint = EmojiUtils.PUA_START; codepoint <= EmojiUtils.PUA_END; codepoint++) {
            if (!used.contains(codepoint)) return codepoint;
        }
        return null;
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

        List<String> categories = List.of("actions", "competition", "general", "racing");
        emojiConfig.set("categories", categories);

        try {
            emojiConfig.save(emojiFile);
            logger.info("Arquivo de emojis padrao criado em " + emojiFile.getName() + ".");
        } catch (IOException e) {
            logger.severe("Erro ao criar emojis padrao: " + e.getMessage());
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
