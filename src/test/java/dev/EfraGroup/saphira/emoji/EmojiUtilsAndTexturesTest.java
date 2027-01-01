package dev.EfraGroup.saphira.emoji;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmojiUtilsAndTexturesTest {

    static byte[] png(int width, int height) {
        try {
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            image.setRGB(0, 0, 0xFFFF0000);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void codepointRoundTrip() {
        assertEquals(":heart:", EmojiUtils.formatCode("Heart"));
        assertEquals("heart", EmojiUtils.normalizeCode(" :HEART: "));
        assertTrue(EmojiUtils.isValidCodepoint(EmojiUtils.PUA_START));
        assertTrue(EmojiUtils.isValidCodepoint(EmojiUtils.PUA_END));
        assertFalse(EmojiUtils.isValidCodepoint(EmojiUtils.PUA_START - 1));
        String character = EmojiUtils.toCharacter(EmojiUtils.PUA_START);
        assertEquals(EmojiUtils.PUA_START, EmojiUtils.toCodepoint(character));
        assertEquals("", EmojiUtils.toCharacter(65));
    }

    @Test
    void codeReplacementKeepsUnknownCodes() {
        String text = "oi :heart: e :desconhecido: e :heart:";
        String result = EmojiUtils.replaceCodes(text, key -> key.equals("heart") ? "X" : null);
        assertEquals("oi X e :desconhecido: e X", result);
    }

    @Test
    void customNameNormalizationAndCleaning() {
        assertEquals("coracao vermelho", EmojiUtils.normalizeName("  Coração   Vermelho "));
        assertNull(EmojiUtils.normalizeName("   "));
        assertEquals("minha_categoria", EmojiUtils.normalizeCategory("Minha Categoria"));
        assertEquals("racing", EmojiUtils.normalizeCategory("Racing"));
        assertEquals("", EmojiUtils.normalizeCategory("!!!"));
        assertEquals("Coracao Vermelho", EmojiUtils.cleanCustomName("  Cora\u0007cao   Vermelho "));
        assertNull(EmojiUtils.cleanCustomName("   "));
        assertNull(EmojiUtils.cleanCustomName(null));
        assertEquals(EmojiUtils.MAX_NAME_LENGTH, EmojiUtils.cleanCustomName("a".repeat(200)).length());
        assertEquals("sem cor", EmojiUtils.cleanCustomName("sem \u00A7ccor"));
    }

    @Test
    void textureIdsMatchTheOldRules() {
        assertEquals("foguete_azul", TextureFiles.toId("Foguete Azul.png"));
        assertEquals("checkered_flag", TextureFiles.toId("checkered_flag.PNG"));
        assertEquals("", TextureFiles.toId("###"));
        assertEquals("a".repeat(32), TextureFiles.toId("a".repeat(64)));
    }

    @Test
    void pngValidation() {
        byte[] valid = png(16, 16);
        assertNull(TextureFiles.problem(valid));
        int[] size = TextureFiles.pngSize(valid);
        assertNotNull(size);
        assertEquals(16, size[0]);
        assertEquals(16, size[1]);

        assertEquals("arquivo vazio", TextureFiles.problem(null));
        assertEquals("nao e um PNG", TextureFiles.problem(new byte[] {1, 2, 3}));
        assertEquals("nao e um PNG", TextureFiles.problem("nao sou png".getBytes()));
        assertTrue(TextureFiles.problem(png(257, 16)).contains("257x16"));
        byte[] huge = new byte[TextureFiles.MAX_BYTES + 1];
        assertTrue(TextureFiles.problem(huge).contains("1 MB"));
    }
}
