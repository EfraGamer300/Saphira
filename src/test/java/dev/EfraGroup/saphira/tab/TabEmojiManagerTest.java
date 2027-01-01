package dev.EfraGroup.saphira.tab;

import dev.EfraGroup.saphira.emoji.EmojiManager;
import dev.EfraGroup.saphira.emoji.EmojiRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TabEmojiManagerTest {

    @TempDir
    Path tempDir;

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void normalizeColorCodesOnlyTouchesValidCodes() {
        assertEquals("&bOi &7mundo", TabEmojiManager.normalizeColorCodes("\u00A7bOi \u00A77mundo"));
        assertEquals("&a&lTitulo", TabEmojiManager.normalizeColorCodes("\u00A7a\u00A7lTitulo"));
        assertEquals("preco: R$ 5 & teste", TabEmojiManager.normalizeColorCodes("preco: R$ 5 & teste"));
        assertEquals("sinal \u00A7 solto", TabEmojiManager.normalizeColorCodes("sinal \u00A7 solto"));
        assertEquals("&bja convertido", TabEmojiManager.normalizeColorCodes("&bja convertido"));
        assertEquals("", TabEmojiManager.normalizeColorCodes(""));
        assertEquals(null, TabEmojiManager.normalizeColorCodes(null));
    }

    @Test
    void replaceImgPlaceholdersUsesResolverAndKeepsUnknown() {
        Map<String, String> chars = new HashMap<>();
        chars.put("heart", "H");
        chars.put("Foguete_Azul", "F");
        String result = TabEmojiManager.replaceImgPlaceholders(
            "oi %img_heart% %img_desconhecido% %img_Foguete_Azul%",
            chars::get
        );
        assertEquals("oi H %img_desconhecido% F", result);
        assertEquals("sem placeholder", TabEmojiManager.replaceImgPlaceholders("sem placeholder", key -> "X"));
        assertEquals("sem placeholder", TabEmojiManager.replaceImgPlaceholders("sem placeholder", null));
        assertEquals("%img_heart%", TabEmojiManager.replaceImgPlaceholders("%img_heart%", key -> null));
    }

    @Test
    void renderLinesJoinsLinesParsesColorsAndAppliesEmojiProcessor() {
        Component result = TabEmojiManager.renderLines(
            List.of("&bLinha :star:", "\u00A77Outra :heart:"),
            raw -> raw,
            component -> component.replaceText(builder -> builder
                .match(":(star|heart):")
                .replacement((match, original) ->
                    Component.text(match.group(1).equals("star") ? "S" : "H")))
        );

        assertEquals("Linha S\nOutra H", plain(result));
    }

    @Test
    void renderLinesSupportsPlaceholdersEmojiCodesAndCustomNames() {
        EmojiRegistry registry = new EmojiRegistry(tempDir.toFile(), Logger.getLogger("TabEmojiManagerTest"));
        registry.loadEmojis();
        registry.setCustomName("heart", "Coração Vermelho");
        EmojiManager manager = new EmojiManager(registry);

        String star = registry.getEmoji("star").getCharacter();
        String heart = registry.getEmoji("heart").getCharacter();
        String fire = registry.getEmoji("fire").getCharacter();

        // Simula o applyPlaceholders do TabEmojiManager (PAPI + %img_% proprio)
        java.util.function.Function<String, String> placeholders = raw -> {
            String replaced = TabEmojiManager.replaceImgPlaceholders(raw, key -> {
                var emoji = registry.resolveEmoji(key);
                return emoji == null ? null : emoji.getCharacter();
            });
            return replaced.replace("%player_name%", "Steve").replace("%server_online%", "3");
        };

        Component header = TabEmojiManager.renderLines(
            List.of(
                "&b%player_name% &7- online: %server_online% %img_star%",
                ":star: &fBem-vindo! :heart:"
            ),
            placeholders,
            component -> manager.processForTab(null, component).component()
        );

        String footerText = "&7Use :fire: no chat ou %img_Coração_Vermelho%";
        Component footer = TabEmojiManager.renderLines(
            List.of("&7Use :fire: no chat ou %img_coracao_vermelho%"),
            placeholders,
            component -> manager.processForTab(null, component).component()
        );

        assertEquals("Steve - online: 3 " + star + "\n" + star + " Bem-vindo! " + heart, plain(header));
        assertEquals("Use " + fire + " no chat ou " + heart, plain(footer));
        // a linha original nao e alterada
        assertEquals("&7Use :fire: no chat ou %img_Coração_Vermelho%", footerText);
    }

    @Test
    void renderLinesHandlesEmptyListsAndNullLines() {
        assertEquals(Component.empty(), TabEmojiManager.renderLines(List.of(), raw -> raw, c -> c));
        assertEquals(Component.empty(), TabEmojiManager.renderLines(null, raw -> raw, c -> c));
        assertEquals("", plain(TabEmojiManager.renderLines(java.util.Arrays.asList((String) null), raw -> raw, c -> c)));
        assertEquals("ok", plain(TabEmojiManager.renderLines(List.of("ok"), null, null)));
    }
}
