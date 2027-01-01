package dev.EfraGroup.saphira.emoji;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmojiManagerTest {

    @TempDir
    Path tempDir;

    private EmojiRegistry registry;
    private EmojiManager manager;
    private String heart;
    private String fire;

    @BeforeEach
    void setUp() {
        registry = new EmojiRegistry(tempDir.toFile(), Logger.getLogger("EmojiManagerTest"));
        registry.loadEmojis();
        manager = new EmojiManager(registry);
        heart = registry.getEmoji("heart").getCharacter();
        fire = registry.getEmoji("fire").getCharacter();
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void replacesCodesAndKeepsUnknownText() {
        Component input = Component.text("Oi :heart: e :desconhecido: e :HEART:!");
        EmojiManager.ProcessResult result = manager.process(null, input, 0);

        assertTrue(result.changed());
        assertEquals(2, result.replaced());
        assertEquals(0, result.denied());
        assertEquals(0, result.overLimit());
        assertEquals("Oi " + heart + " e :desconhecido: e " + heart + "!", plain(result.component()));
    }

    @Test
    void textWithoutEmojiIsUnchanged() {
        Component input = Component.text("mensagem normal :nao_existe: :)");
        EmojiManager.ProcessResult result = manager.process(null, input, 10);
        assertFalse(result.changed());
        assertEquals(0, result.replaced());
        assertEquals(plain(input), plain(result.component()));
    }

    @Test
    void enforcesLimitPerMessage() {
        Component input = Component.text(":heart::fire::star::heart:");
        EmojiManager.ProcessResult result = manager.process(null, input, 2);

        assertEquals(2, result.replaced());
        assertEquals(2, result.overLimit());
        assertEquals(heart + fire + ":star::heart:", plain(result.component()));
    }

    @Test
    void keepsFormattingAroundTheEmoji() {
        Component input = Component.text("prefixo ", NamedTextColor.RED)
            .append(Component.text(":heart:", NamedTextColor.BLUE))
            .append(Component.text(" fim", NamedTextColor.GREEN));

        Component processed = manager.process(null, input, 0).component();

        assertEquals("prefixo " + heart + " fim", plain(processed));
        assertEquals(NamedTextColor.RED, processed.color());
        // o texto original nao e alterado (Component e imutavel)
        assertEquals("prefixo :heart: fim", plain(input));
    }

    @Test
    void permissionedEmojiIsDeniedForPlayerlessContext() {
        Emoji vip = new Emoji("vip", ":vip:");
        vip.setPermission("saphira.emoji.vip");
        registry.register(vip);

        Component input = Component.text(":vip: :heart:");
        EmojiManager.ProcessResult result = manager.process(null, input, 0);

        assertEquals(1, result.replaced());
        assertEquals(1, result.denied());
        assertEquals(":vip: " + heart, plain(result.component()));
    }

    @Test
    void plainTextApiProcessesCodes() {
        assertEquals("Oi " + heart + " e :x:", manager.processText(null, "Oi :heart: e :x:"));
        assertEquals("Oi " + heart, manager.processChatMessage(null, "Oi :heart:"));
        assertNull(manager.processText(null, null));
    }

    @Test
    void categoriesAndCountsComeFromRegistry() {
        assertTrue(manager.getCategories().contains("general"));
        assertEquals(15, manager.countUsableEmojis(null));
        assertFalse(manager.getEmojisByCategory("racing").isEmpty());
        assertTrue(manager.canUseEmoji(null, registry.getEmoji("heart")));
        assertTrue(manager.getUsableEmojis(null).size() == 15);
    }

    @Test
    void tabProcessingHasNoMessageLimit() {
        StringBuilder input = new StringBuilder();
        for (int i = 0; i < 20; i++) input.append(":heart:");
        EmojiManager.ProcessResult result = manager.processForTab(null, Component.text(input.toString()));
        assertEquals(20, result.replaced());
        assertEquals(0, result.overLimit());
        assertEquals(heart.repeat(20), plain(result.component()));
        assertNull(manager.processForTab(null, null).component());
    }

    @Test
    void signProcessingDoesNotAddColor() {
        Component input = Component.text(":heart:");
        EmojiManager.ProcessResult result = manager.processForSign(null, input, 0);
        assertEquals(heart, plain(result.component()));
        assertNull(result.component().color());
    }
}
