package dev.EfraGroup.saphira.emoji;

import java.util.HashMap;
import java.util.Map;

public class EmojiUtils {

    // Unicode Private Use Area start
    private static final int PUA_START = 0xE000;
    private static int nextChar = PUA_START;
    private static final Map<String, String> idToChar = new HashMap<>();
    private static final Map<String, String> charToId = new HashMap<>();

    public static String idToCharacter(String id) {
        return idToChar.computeIfAbsent(id, k -> {
            String ch = String.valueOf((char) nextChar++);
            charToId.put(ch, id);
            return ch;
        });
    }

    public static String characterToId(String character) {
        return charToId.get(character);
    }

    public static String replaceCodesWithCharacters(String text) {
        // Replace :code: patterns with Unicode characters
        if (text == null) return null;
        StringBuilder result = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            if (text.charAt(i) == ':') {
                int end = text.indexOf(':', i + 1);
                if (end != -1) {
                    String code = text.substring(i + 1, end);
                    String ch = idToChar.get(code);
                    if (ch != null) {
                        result.append(ch);
                        i = end + 1;
                        continue;
                    }
                }
            }
            result.append(text.charAt(i));
            i++;
        }
        return result.toString();
    }

    public static String replaceCharactersWithCodes(String text) {
        if (text == null) return null;
        StringBuilder result = new StringBuilder();
        for (char c : text.toCharArray()) {
            String id = charToId.get(String.valueOf(c));
            if (id != null) {
                result.append(":").append(id).append(":");
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    public static void reset() {
        nextChar = PUA_START;
        idToChar.clear();
        charToId.clear();
    }
}
