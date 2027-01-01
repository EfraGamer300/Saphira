package dev.EfraGroup.saphira.emoji;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Codec between the emoji code ({@code :heart:}), the id ({@code heart}) and the
 * single character that is actually written into the text.
 *
 * <p>Every emoji owns a fixed codepoint in the Unicode Private Use Area
 * ({@code U+E000}..{@code U+F8FF}), stored in {@code emojis.yml} as
 * {@code char: 57344}. The character is what goes inside the resource pack font
 * (see {@code font/emojis.json}), so it has to be <b>stable</b>: assigning it by
 * load order (the old behaviour) made every message already sent change meaning
 * as soon as an emoji was added or removed above another in the file.</p>
 */
public final class EmojiUtils {

    /** First codepoint of the Unicode Private Use Area. */
    public static final int PUA_START = 0xE000;
    /** Last codepoint of the Unicode Private Use Area (BMP). */
    public static final int PUA_END = 0xF8FF;

    /** Tamanho maximo de um nome personalizado (usado so para exibicao/busca). */
    public static final int MAX_NAME_LENGTH = 48;

    /** {@code :code:} written in chat, signs and books. */
    public static final Pattern CODE_PATTERN = Pattern.compile(":([A-Za-z0-9_+\\-]{1,32}):");
    /** Any already converted emoji character, used to detect text that already has emojis. */
    public static final Pattern CHARACTER_PATTERN = Pattern.compile("[\\uE000-\\uF8FF]");

    private EmojiUtils() {
    }

    public static boolean isValidCodepoint(int codepoint) {
        return codepoint >= PUA_START && codepoint <= PUA_END;
    }

    /** Moves a codepoint into the PUA when it falls outside it. */
    public static int clampCodepoint(int codepoint) {
        if (codepoint < PUA_START) return PUA_START;
        if (codepoint > PUA_END) return PUA_END;
        return codepoint;
    }

    /** The character the client renders with the bitmap from the resource pack. */
    public static String toCharacter(int codepoint) {
        if (!isValidCodepoint(codepoint)) return "";
        return new String(Character.toChars(codepoint));
    }

    /** Codepoint of a single character, or -1 when the text is not one character. */
    public static int toCodepoint(String character) {
        if (character == null || character.isEmpty()) return -1;
        return character.codePointAt(0);
    }

    /** {@code :heart:} and {@code heart} both become {@code heart}. */
    public static String normalizeCode(String raw) {
        if (raw == null) return null;
        String code = raw.trim();
        if (code.startsWith(":")) code = code.substring(1);
        if (code.endsWith(":")) code = code.substring(0, code.length() - 1);
        return code.toLowerCase(java.util.Locale.ROOT);
    }

    /** {@code heart} becomes {@code :heart:}. */
    public static String formatCode(String name) {
        String code = normalizeCode(name);
        return code == null || code.isEmpty() ? "" : ":" + code + ":";
    }

    /**
     * Chave de busca/comparacao de nomes personalizados: minuscula, sem acentos
     * e com espacos colapsados. Nao mexe em {@code _} nem {@code -}, para nao
     * confundir nomes diferentes.
     */
    public static String normalizeName(String raw) {
        if (raw == null) return null;
        String value = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("\\s+", " ");
        return value.isBlank() ? null : value;
    }

    /**
     * Chave canonica de categoria ({@code "Racing"} -> {@code "racing"},
     * {@code "Minha Categoria"} -> {@code "minha_categoria"}). Vazio quando o
     * texto nao tem nenhuma letra/numero.
     */
    public static String normalizeCategory(String raw) {
        if (raw == null) return "";
        return TextureFiles.toId(raw);
    }

    /**
     * Limpa um nome personalizado vindo de comando/config: remove caracteres de
     * controle e de formatacao ({@code §}) e limita ao tamanho maximo.
     *
     * @return o nome limpo, ou {@code null} quando vazio
     */
    public static String cleanCustomName(String raw) {
        if (raw == null) return null;
        String value = raw
            .replaceAll("\u00A7[0-9a-fk-orA-FK-ORxX]", "")
            .replaceAll("[\\p{Cntrl}\\u00A7]", "")
            .trim()
            .replaceAll("\\s+", " ");
        if (value.isEmpty()) return null;
        return value.length() > MAX_NAME_LENGTH ? value.substring(0, MAX_NAME_LENGTH) : value;
    }

    /** Replaces every {@code :code:} of a plain string, ignoring permissions. */
    public static String replaceCodes(String text, java.util.function.Function<String, String> characterLookup) {
        if (text == null) return null;
        Matcher matcher = CODE_PATTERN.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String character = characterLookup.apply(matcher.group(1));
            matcher.appendReplacement(
                result,
                Matcher.quoteReplacement(character == null ? matcher.group() : character)
            );
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /** Text written with emojis, back to {@code :code:} form (used by the API and logs). */
    public static String charactersToCodes(String text, java.util.function.IntFunction<String> idLookup) {
        if (text == null) return null;
        StringBuilder result = new StringBuilder();
        int index = 0;
        while (index < text.length()) {
            int codepoint = text.codePointAt(index);
            String id = isValidCodepoint(codepoint) ? idLookup.apply(codepoint) : null;
            if (id != null) {
                result.append(':').append(id).append(':');
            } else {
                result.appendCodePoint(codepoint);
            }
            index += Character.charCount(codepoint);
        }
        return result.toString();
    }
}
