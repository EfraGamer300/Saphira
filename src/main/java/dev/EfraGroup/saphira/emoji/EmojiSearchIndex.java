package dev.EfraGroup.saphira.emoji;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Indice imutavel de busca e resolucao de emojis.
 *
 * <p>Isolado do Bukkit de proposito: e construido uma vez a cada alteracao do
 * registro e consultado em qualquer thread (chat, TAB, comandos) sem lock.</p>
 *
 * <p>Fontes indexadas por emoji: id, codigo ({@code :code:}), nome
 * personalizado e categoria. A busca aceita varios termos (todos precisam
 * bater) e filtros explicitos:</p>
 * <pre>
 * heart              qualquer campo contem "heart"
 * cat:racing         categoria (tambem aceita @racing / categoria:racing)
 * id:checkered       so no id
 * code:checkered     so no codigo
 * nome:coracao       so no nome personalizado (name:)
 * </pre>
 *
 * <p>Os resultados saem ordenados por relevancia: igualdade exata &gt; prefixo
 * &gt; prefixo de palavra &gt; trecho; empate desempata pelo id.</p>
 */
public final class EmojiSearchIndex {

    private static final EmojiSearchIndex EMPTY = new EmojiSearchIndex(Collections.emptyList());

    private final List<Entry> entries;
    private final Map<String, Emoji> byId;
    private final Map<String, Emoji> byCode;
    private final Map<String, Emoji> byName;

    private EmojiSearchIndex(Collection<Emoji> emojis) {
        List<Entry> list = new ArrayList<>();
        Map<String, Emoji> ids = new LinkedHashMap<>();
        Map<String, Emoji> codes = new LinkedHashMap<>();
        Map<String, Emoji> names = new LinkedHashMap<>();

        for (Emoji emoji : emojis) {
            if (emoji == null || emoji.getId() == null || emoji.getId().isBlank()) continue;

            String idKey = fold(emoji.getId());
            String codeKey = EmojiUtils.normalizeCode(
                emoji.getCode() == null || emoji.getCode().isBlank() ? emoji.getId() : emoji.getCode()
            );
            if (codeKey == null || codeKey.isEmpty()) codeKey = idKey;
            codeKey = fold(codeKey);

            String nameKey = EmojiUtils.normalizeName(emoji.getCustomName());
            String nameSlug = nameKey == null ? "" : TextureFiles.toId(nameKey);
            String categoryKey = EmojiUtils.normalizeCategory(emoji.getCategory());

            ids.putIfAbsent(idKey, emoji);
            codes.putIfAbsent(codeKey, emoji);
            if (nameKey != null) {
                names.putIfAbsent(nameKey, emoji);
                if (!nameSlug.isEmpty()) names.putIfAbsent(nameSlug, emoji);
            }

            list.add(new Entry(
                emoji,
                idKey,
                codeKey,
                nameKey,
                nameSlug,
                categoryKey,
                tokens(idKey),
                tokens(codeKey),
                nameKey == null ? new String[0] : tokens(nameKey),
                nameSlug.isEmpty() ? new String[0] : tokens(nameSlug),
                tokens(categoryKey)
            ));
        }

        this.entries = Collections.unmodifiableList(list);
        this.byId = Collections.unmodifiableMap(ids);
        this.byCode = Collections.unmodifiableMap(codes);
        this.byName = Collections.unmodifiableMap(names);
    }

    public static EmojiSearchIndex empty() {
        return EMPTY;
    }

    /** Constroi o indice a partir da colecao atual (copia os dados). */
    public static EmojiSearchIndex of(Collection<Emoji> emojis) {
        if (emojis == null || emojis.isEmpty()) return EMPTY;
        return new EmojiSearchIndex(emojis);
    }

    /* ========================================================
     *  RESOLUCAO DE IDENTIFICADOR
     * ======================================================== */

    /**
     * Resolve um identificador exato: id, codigo ({@code :code:}/{@code code})
     * ou nome personalizado (sem diferenciar maiusculas/acentos). A ordem de
     * precedencia e id &gt; codigo &gt; nome.
     */
    public Emoji resolve(String raw) {
        if (raw == null) return null;
        String query = raw.trim();
        if (query.isEmpty()) return null;

        Emoji emoji = byId.get(fold(query));
        if (emoji != null) return emoji;

        String codeKey = EmojiUtils.normalizeCode(query);
        if (codeKey != null && !codeKey.isEmpty()) {
            emoji = byCode.get(fold(codeKey));
            if (emoji != null) return emoji;
        }

        String nameKey = EmojiUtils.normalizeName(query);
        if (nameKey != null) {
            emoji = byName.get(nameKey);
            if (emoji != null) return emoji;
        }

        // "Checkered Flag" ou "coracao_vermelho": tenta a forma slug
        String slug = TextureFiles.toId(query);
        if (!slug.isEmpty()) {
            emoji = byId.get(slug);
            if (emoji != null) return emoji;
            emoji = byCode.get(slug);
            if (emoji != null) return emoji;
            emoji = byName.get(slug);
            if (emoji != null) return emoji;
        }
        return null;
    }

    /**
     * Procura conflito entre um candidato (id/codigo/nome) e os emojis ja
     * cadastrados. Nomes personalizados nao podem colidir com ids nem com
     * codigos de outro emoji, e vice-versa.
     *
     * @param ignoreId id do proprio emoji (para edicoes), ou {@code null}
     * @return descricao do conflito, ou {@code null} quando esta livre
     */
    public String findConflict(String id, String code, String customName, String ignoreId) {
        String candidateId = foldNullable(id);
        String candidateCode = foldNullable(EmojiUtils.normalizeCode(code));
        String candidateName = EmojiUtils.normalizeName(customName);
        String candidateNameSlug = candidateName == null ? "" : TextureFiles.toId(candidateName);
        if (candidateNameSlug.isEmpty()) candidateNameSlug = null;

        for (Entry entry : entries) {
            if (ignoreId != null && entry.emoji.getId().equalsIgnoreCase(ignoreId)) continue;

            String conflict = matchCandidate(candidateId, entry, "id");
            if (conflict == null) conflict = matchCandidate(candidateCode, entry, "codigo");
            if (conflict == null) conflict = matchCandidate(candidateName, entry, "nome");
            if (conflict == null) conflict = matchCandidate(candidateNameSlug, entry, "nome");
            if (conflict != null) {
                return conflict + " (conflita com o emoji '" + entry.emoji.getId() + "')";
            }
        }
        return null;
    }

    private String matchCandidate(String candidate, Entry entry, String kind) {
        if (candidate == null || candidate.isEmpty()) return null;
        if (candidate.equals(entry.idKey)) return "o " + kind + " '" + candidate + "' ja e o id de outro emoji";
        if (candidate.equals(entry.codeKey)) return "o " + kind + " '" + candidate + "' ja e o codigo de outro emoji";
        if (candidate.equals(entry.nameKey)) return "o " + kind + " '" + candidate + "' ja e o nome de outro emoji";
        if (candidate.equals(entry.nameSlug)) return "o " + kind + " '" + candidate + "' ja e o nome de outro emoji";
        return null;
    }

    /* ========================================================
     *  BUSCA
     * ======================================================== */

    /** Resultado ordenado por relevancia (sem limite). */
    public List<Emoji> search(String query) {
        return search(query, 0);
    }

    /**
     * @param limit maximo de resultados; {@code <= 0} devolve todos
     */
    public List<Emoji> search(String query, int limit) {
        if (query == null) return Collections.emptyList();

        List<Term> terms = parse(query);
        List<Scored> scored = new ArrayList<>();

        if (terms.isEmpty()) {
            // sem termo util (vazio ou so filtro invalido): lista tudo em ordem de id
            for (Entry entry : entries) {
                scored.add(new Scored(entry.emoji, 0));
            }
        } else {
            for (Entry entry : entries) {
                int total = 0;
                boolean matches = true;
                for (Term term : terms) {
                    int score = score(entry, term);
                    if (score <= 0) {
                        matches = false;
                        break;
                    }
                    total += score;
                }
                if (matches) {
                    scored.add(new Scored(entry.emoji, total));
                }
            }
        }

        scored.sort((a, b) -> {
            int byScore = Integer.compare(b.score, a.score);
            if (byScore != 0) return byScore;
            int byName = a.emoji.getDisplayName().compareToIgnoreCase(b.emoji.getDisplayName());
            if (byName != 0) return byName;
            return a.emoji.getId().compareToIgnoreCase(b.emoji.getId());
        });

        int size = limit > 0 ? Math.min(limit, scored.size()) : scored.size();
        List<Emoji> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            result.add(scored.get(i).emoji);
        }
        return result;
    }

    private List<Term> parse(String query) {
        List<Term> terms = new ArrayList<>();
        for (String rawToken : query.trim().split("\\s+")) {
            if (rawToken.isEmpty()) continue;
            Field field = Field.ANY;
            String value = rawToken;
            String lower = rawToken.toLowerCase(Locale.ROOT);

            if (lower.startsWith("cat:") || lower.startsWith("categoria:") || lower.startsWith("category:")) {
                field = Field.CATEGORY;
                value = rawToken.substring(rawToken.indexOf(':') + 1);
            } else if (rawToken.startsWith("@") && rawToken.length() > 1) {
                field = Field.CATEGORY;
                value = rawToken.substring(1);
            } else if (lower.startsWith("id:")) {
                field = Field.ID;
                value = rawToken.substring(3);
            } else if (lower.startsWith("code:") || lower.startsWith("codigo:")) {
                field = Field.CODE;
                value = rawToken.substring(rawToken.indexOf(':') + 1);
            } else if (lower.startsWith("name:") || lower.startsWith("nome:")) {
                field = Field.NAME;
                value = rawToken.substring(rawToken.indexOf(':') + 1);
            }

            String normalized;
            switch (field) {
                case CATEGORY -> normalized = EmojiUtils.normalizeCategory(value);
                case CODE -> normalized = foldNullable(EmojiUtils.normalizeCode(value));
                case ID, NAME -> normalized = foldNullable(value);
                default -> normalized = normalizeAny(value);
            }
            if (normalized == null || normalized.isEmpty()) continue;
            terms.add(new Term(field, normalized));
        }
        return terms;
    }

    /** Para termo livre aceita {@code :code:} e {@code code} alem de texto normal. */
    private String normalizeAny(String value) {
        String trimmed = value.trim();
        if (trimmed.length() > 2 && trimmed.startsWith(":") && trimmed.endsWith(":")) {
            return foldNullable(EmojiUtils.normalizeCode(trimmed));
        }
        return foldNullable(trimmed);
    }

    private int score(Entry entry, Term term) {
        return switch (term.field) {
            case CATEGORY -> fieldScore(term.value, entry.categoryKey, entry.categoryTokens);
            case ID -> fieldScore(term.value, entry.idKey, entry.idTokens);
            case CODE -> fieldScore(term.value, entry.codeKey, entry.codeTokens);
            case NAME -> Math.max(
                fieldScore(term.value, entry.nameKey, entry.nameTokens),
                fieldScore(term.value, entry.nameSlug, entry.nameSlugTokens)
            );
            case ANY -> Math.max(
                Math.max(
                    fieldScore(term.value, entry.idKey, entry.idTokens),
                    fieldScore(term.value, entry.codeKey, entry.codeTokens)
                ),
                Math.max(
                    Math.max(
                        fieldScore(term.value, entry.nameKey, entry.nameTokens),
                        fieldScore(term.value, entry.nameSlug, entry.nameSlugTokens)
                    ),
                    fieldScore(term.value, entry.categoryKey, entry.categoryTokens)
                )
            );
        };
    }

    /** Pontuacao de um termo contra um campo: exato 100, prefixo 70, palavra 55, trecho 35. */
    private static int fieldScore(String query, String target, String[] tokens) {
        if (query == null || target == null || target.isEmpty()) return 0;
        if (target.equals(query)) return 100;
        if (target.startsWith(query)) return 70;
        if (tokens != null) {
            for (String token : tokens) {
                if (token.startsWith(query)) return 55;
            }
        }
        if (target.contains(query)) return 35;
        return 0;
    }

    /* ========================================================
     *  UTILITARIOS
     * ======================================================== */

    private static String foldNullable(String raw) {
        if (raw == null) return null;
        String folded = fold(raw);
        return folded.isEmpty() ? null : folded;
    }

    private static String fold(String raw) {
        if (raw == null) return "";
        return EmojiUtils.normalizeName(raw) == null ? "" : EmojiUtils.normalizeName(raw);
    }

    private static String[] tokens(String value) {
        if (value == null || value.isEmpty()) return new String[0];
        String[] parts = value.split("[^a-z0-9]+");
        List<String> result = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (!part.isEmpty()) result.add(part);
        }
        return result.toArray(new String[0]);
    }

    private enum Field {
        ANY, ID, CODE, NAME, CATEGORY
    }

    private record Term(Field field, String value) {
    }

    private record Scored(Emoji emoji, int score) {
    }

    private record Entry(
        Emoji emoji,
        String idKey,
        String codeKey,
        String nameKey,
        String nameSlug,
        String categoryKey,
        String[] idTokens,
        String[] codeTokens,
        String[] nameTokens,
        String[] nameSlugTokens,
        String[] categoryTokens
    ) {
    }
}
