package dev.EfraGroup.saphira.emoji;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmojiRegistryTest {

    @TempDir
    Path tempDir;

    private EmojiRegistry newRegistry() {
        EmojiRegistry registry = new EmojiRegistry(tempDir.toFile(), Logger.getLogger("EmojiRegistryTest"));
        registry.loadEmojis();
        return registry;
    }

    private void writeTexture(String relative, byte[] bytes) throws IOException {
        File file = new File(new File(tempDir.toFile(), "textures"), relative);
        File parent = file.getParentFile();
        if (parent != null) parent.mkdirs();
        Files.write(file.toPath(), bytes);
    }

    @Test
    void loadsDefaultsAndCreatesFiles() {
        EmojiRegistry registry = newRegistry();
        assertEquals(15, registry.getEmojiCount());
        assertTrue(new File(tempDir.toFile(), "emojis.yml").isFile());
        assertTrue(registry.getTextureFolder().isDirectory());
        assertTrue(new File(registry.getTextureFolder(), "LEIA-ME.txt").isFile());

        Emoji heart = registry.getEmoji("heart");
        assertNotNull(heart);
        assertEquals(":heart:", heart.getCode());
        assertEquals(EmojiUtils.PUA_START + 10, heart.getCodepoint());
        assertEquals("general", heart.getCategory());
        assertNotNull(registry.resolveEmoji(":heart:"));
        assertNotNull(registry.resolveEmoji("heart"));
        assertNotNull(registry.getEmojiByCodepoint(heart.getCodepoint()));

        assertEquals(List.of("actions", "competition", "general", "racing"), registry.getCategories());
        assertTrue(registry.getCategories().contains("general"));
        assertFalse(registry.getEmojisByCategory("racing").isEmpty());
    }

    @Test
    void addedEmojiIsStoredSavedAndReloaded() throws Exception {
        EmojiRegistry registry = newRegistry();
        byte[] png = EmojiUtilsAndTexturesTest.png(32, 32);

        Emoji added = registry.addEmoji("Foguete", "Minha Categoria", "Foguete Azul", png);

        assertEquals("foguete", added.getId());
        assertEquals(":foguete:", added.getCode());
        assertEquals("minha_categoria", added.getCategory());
        assertEquals("Foguete Azul", added.getCustomName());
        assertEquals("Foguete Azul", added.getDisplayName());
        assertEquals(32, added.getSize());
        assertTrue(added.hasCodepoint());

        File texture = new File(registry.getTextureFolder(), "minha_categoria/foguete.png");
        assertTrue(texture.isFile());
        assertTrue(registry.hasTexture(added));
        assertTrue(registry.getCategories().contains("minha_categoria"));

        // Cache/snapshot atualizado na hora
        assertEquals("foguete", registry.resolveEmoji(":foguete:").getId());
        assertEquals("foguete", registry.resolveEmoji("Foguete Azul").getId());
        assertEquals("foguete", registry.resolveEmoji("foguete_azul").getId());
        assertEquals(List.of("foguete"), registry.searchEmojis("foguete azul").stream().map(Emoji::getId).toList());
        assertEquals(16, registry.getEmojiCount());

        // Reinicio: um registro novo le o mesmo estado do disco
        EmojiRegistry reloaded = newRegistry();
        Emoji persisted = reloaded.getEmoji("foguete");
        assertNotNull(persisted);
        assertEquals(":foguete:", persisted.getCode());
        assertEquals("Foguete Azul", persisted.getCustomName());
        assertEquals("minha_categoria", persisted.getCategory());
        assertEquals(added.getCodepoint(), persisted.getCodepoint());
        assertEquals("minha_categoria/foguete.png", persisted.getTexture());
        assertTrue(reloaded.hasTexture(persisted));
        assertTrue(reloaded.getCategories().contains("minha_categoria"));
    }

    @Test
    void addRejectsDuplicatesConflictsAndInvalidData() throws Exception {
        EmojiRegistry registry = newRegistry();
        byte[] png = EmojiUtilsAndTexturesTest.png(16, 16);
        registry.addEmoji("foguete", null, "Foguete Azul", png);
        int before = registry.getEmojiCount();

        assertNotNull(registry.describeAddProblem("foguete", null, null), "id duplicado");
        assertNotNull(registry.describeAddProblem("FOGUETE", null, null), "id duplicado sem caixa");
        assertThrows(IllegalArgumentException.class, () -> registry.addEmoji("foguete", null, null, png));
        assertEquals(before, registry.getEmojiCount(), "duplicata nao pode alterar o registro");

        // nome personalizado nao pode colidir com id/codigo de outro emoji
        assertNotNull(registry.describeAddProblem("coracao", null, "Foguete Azul"));
        assertNotNull(registry.describeAddProblem("foguete_azul", null, null));
        assertNotNull(registry.describeAddProblem("novo", null, "heart"));
        assertNotNull(registry.describeAddProblem("novo", "!!!", null));
        assertNull(registry.describeAddProblem("novo", "racing", "Nome Novo"));

        // id invalido / imagem invalida
        assertNotNull(registry.describeAddProblem("###", null, null));
        assertThrows(IllegalArgumentException.class, () -> registry.addEmoji("###", null, null, png));
        assertThrows(IOException.class, () -> registry.addEmoji("invalido", null, null, "nao e png".getBytes()));
        assertTrue(registry.getEmoji("invalido") == null);

        // conflito tambem nao pode ser criado depois via setCustomName
        assertThrows(IllegalArgumentException.class, () -> registry.setCustomName("fire", "Foguete Azul"));
        assertThrows(IllegalArgumentException.class, () -> registry.setCustomName("fire", "heart"));
    }

    @Test
    void addCompletesEmojiThatHasNoTextureYet() throws Exception {
        EmojiRegistry registry = newRegistry();
        Emoji heart = registry.getEmoji("heart");
        assertFalse(registry.hasTexture(heart));
        int codepoint = heart.getCodepoint();

        Emoji updated = registry.addEmoji("heart", "general", "Coração", EmojiUtilsAndTexturesTest.png(16, 16));

        assertEquals("heart", updated.getId());
        assertEquals(codepoint, updated.getCodepoint(), "codepoint antigo e preservado");
        assertEquals("Coração", updated.getCustomName());
        assertTrue(registry.hasTexture(updated));
        assertEquals(15, registry.getEmojiCount());
    }

    @Test
    void removeByCodeOrNameDeletesTextureAndUpdatesCache() throws Exception {
        EmojiRegistry registry = newRegistry();
        byte[] png = EmojiUtilsAndTexturesTest.png(16, 16);
        registry.addEmoji("foguete", "racing", "Foguete Azul", png);
        Emoji added = registry.getEmoji("foguete");
        File texture = registry.textureFileOf(added);
        assertTrue(texture.isFile());

        EmojiRegistry.RemoveResult result = registry.removeEmoji(":foguete:");
        assertNotNull(result);
        assertEquals("foguete", result.emoji().getId());
        assertTrue(result.textureDeleted());
        assertFalse(texture.exists());
        assertNull(registry.getEmoji("foguete"));
        assertNull(registry.resolveEmoji("Foguete Azul"));
        assertTrue(registry.searchEmojis("foguete").isEmpty());
        assertEquals(15, registry.getEmojiCount());

        // o codepoint liberado pode ser reutilizado
        Emoji next = registry.addEmoji("novo", null, null, png);
        assertEquals(added.getCodepoint(), next.getCodepoint());

        // remover por nome personalizado
        registry.setCustomName("novo", "Nome Bonito");
        EmojiRegistry.RemoveResult byName = registry.removeEmoji("Nome Bonito");
        assertNotNull(byName);
        assertEquals("novo", byName.emoji().getId());
        assertTrue(byName.textureDeleted());

        // remover por id, sem textura no disco
        EmojiRegistry.RemoveResult noTexture = registry.removeEmoji("heart");
        assertNotNull(noTexture);
        assertFalse(noTexture.textureDeleted());
        assertNull(registry.getEmoji("heart"));

        // inexistente / vazio nao explodem
        assertNull(registry.removeEmoji("nao_existe"));
        assertNull(registry.removeEmoji(null));

        // o disco reflete a remocao
        EmojiRegistry reloaded = newRegistry();
        assertNull(reloaded.getEmoji("foguete"));
        assertNull(reloaded.getEmoji("novo"));
        assertNull(reloaded.getEmoji("heart"));
        assertEquals(14, reloaded.getEmojiCount());
    }

    @Test
    void removeKeepsTextureThatAnotherEmojiUses() throws Exception {
        EmojiRegistry registry = newRegistry();
        byte[] png = EmojiUtilsAndTexturesTest.png(16, 16);
        registry.addEmoji("compartilhado", null, null, png);

        Emoji alias = new Emoji("apelido", ":apelido:");
        alias.setTexture("compartilhado.png");
        registry.register(alias);

        File shared = new File(registry.getTextureFolder(), "compartilhado.png");
        assertTrue(shared.isFile());
        assertEquals(shared.getCanonicalFile(), registry.textureFileOf(registry.getEmoji("apelido")).getCanonicalFile());

        EmojiRegistry.RemoveResult first = registry.removeEmoji("compartilhado");
        assertNotNull(first);
        assertFalse(first.textureDeleted());
        assertTrue(first.textureNote().contains("mantida"));
        assertTrue(shared.isFile(), "textura usada por outro emoji nao pode ser apagada");

        EmojiRegistry.RemoveResult second = registry.removeEmoji("apelido");
        assertNotNull(second);
        assertTrue(second.textureDeleted());
        assertFalse(shared.exists());
    }

    @Test
    void categoriesCanBeCreatedDeletedAndPersistEvenWhenEmpty() throws Exception {
        EmojiRegistry registry = newRegistry();

        assertEquals("eventos", registry.createCategory("Eventos"));
        assertTrue(registry.getCategories().contains("eventos"));
        assertTrue(registry.getEmojisByCategory("eventos").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> registry.createCategory("eventos"));
        assertThrows(IllegalArgumentException.class, () -> registry.createCategory("###"));

        // categoria vazia sobrevive ao reinicio
        EmojiRegistry reloaded = newRegistry();
        assertTrue(reloaded.getCategories().contains("eventos"));
        assertTrue(reloaded.getEmojisByCategory("eventos").isEmpty());

        // mover emoji para categoria (cria a categoria se nao existir)
        EmojiRegistry.CategoryAssignResult moved = reloaded.addEmojiToCategory("heart", "Promocoes");
        assertTrue(moved.changed());
        assertTrue(moved.createdCategory());
        assertEquals("promocoes", moved.emoji().getCategory());
        assertTrue(reloaded.getCategories().contains("promocoes"));
        assertEquals(List.of("heart"), reloaded.getEmojisByCategory("promocoes").stream().map(Emoji::getId).toList());

        // mesma categoria de novo nao muda nada
        EmojiRegistry.CategoryAssignResult same = reloaded.addEmojiToCategory(":heart:", "promocoes");
        assertFalse(same.changed());
        assertFalse(same.createdCategory());

        // remover da categoria volta para general
        EmojiRegistry.CategoryAssignResult back = reloaded.removeEmojiFromCategory("heart", "promocoes");
        assertEquals("general", back.emoji().getCategory());
        assertThrows(IllegalArgumentException.class, () -> reloaded.removeEmojiFromCategory("heart", null));
        assertThrows(IllegalArgumentException.class, () -> reloaded.removeEmojiFromCategory("star", "promocoes"));

        // excluir categoria move os emojis para general e persiste
        reloaded.addEmojiToCategory("star", "promocoes");
        reloaded.addEmojiToCategory("fire", "promocoes");
        EmojiRegistry.CategoryDeleteResult deleted = reloaded.deleteCategory("Promocoes");
        assertEquals("promocoes", deleted.category());
        assertEquals(2, deleted.movedEmojis());
        assertEquals("general", reloaded.getEmoji("star").getCategory());
        assertEquals("general", reloaded.getEmoji("fire").getCategory());
        assertFalse(reloaded.getCategories().contains("promocoes"));

        // general nao pode ser excluida; inexistente da erro
        assertThrows(IllegalArgumentException.class, () -> reloaded.deleteCategory("general"));
        assertThrows(IllegalArgumentException.class, () -> reloaded.deleteCategory("nao_existe"));

        EmojiRegistry afterRestart = newRegistry();
        assertFalse(afterRestart.getCategories().contains("promocoes"));
        assertEquals("general", afterRestart.getEmoji("star").getCategory());
        assertTrue(afterRestart.getCategories().contains("eventos"));
    }

    @Test
    void customNameCanBeSetAndCleared() throws Exception {
        EmojiRegistry registry = newRegistry();
        registry.setCustomName("heart", "Coração Vermelho");
        assertEquals("heart", registry.resolveEmoji("Coração Vermelho").getId());
        assertEquals("heart", registry.resolveEmoji("coracao_vermelho").getId());
        assertEquals(List.of("heart"), registry.searchEmojis("coracao").stream().map(Emoji::getId).toList());

        EmojiRegistry reloaded = newRegistry();
        assertEquals("Coração Vermelho", reloaded.getEmoji("heart").getCustomName());

        reloaded.setCustomName("heart", null);
        assertFalse(reloaded.getEmoji("heart").hasCustomName());
        assertEquals("heart", reloaded.getEmoji("heart").getDisplayName());
        assertNull(reloaded.resolveEmoji("Coração Vermelho"));
        assertEquals("heart", reloaded.resolveEmoji("heart").getId());
    }

    @Test
    void loosePngFilesAreAdoptedOnLoad() throws Exception {
        writeTexture("sol.png", EmojiUtilsAndTexturesTest.png(16, 16));
        writeTexture("clima/chuva.png", EmojiUtilsAndTexturesTest.png(16, 16));
        writeTexture("texto.txt", "nao e png".getBytes(StandardCharsets.UTF_8));

        EmojiRegistry registry = newRegistry();
        assertEquals(17, registry.getEmojiCount());

        Emoji sol = registry.getEmoji("sol");
        assertNotNull(sol);
        assertEquals(":sol:", sol.getCode());
        assertEquals("general", sol.getCategory());
        assertEquals("sol.png", sol.getTexture());
        assertTrue(registry.hasTexture(sol));

        Emoji chuva = registry.getEmoji("chuva");
        assertNotNull(chuva);
        assertEquals("clima", chuva.getCategory());
        assertEquals("clima/chuva.png", chuva.getTexture());
        assertTrue(registry.hasTexture(chuva));
        assertTrue(registry.getCategories().contains("clima"));

        // reiniciar de novo nao duplica nem reclama
        EmojiRegistry reloaded = newRegistry();
        assertEquals(17, reloaded.getEmojiCount());
        assertEquals(chuva.getCodepoint(), reloaded.getEmoji("chuva").getCodepoint());
    }

    @Test
    void brokenYamlDoesNotWipeTheRegistryOrDiskFile() throws Exception {
        EmojiRegistry registry = newRegistry();
        File file = new File(tempDir.toFile(), "emojis.yml");
        String broken = "emojis: [isso nao fecha";
        Files.writeString(file.toPath(), broken, StandardCharsets.UTF_8);

        registry.loadEmojis();
        assertEquals(15, registry.getEmojiCount(), "estado anterior e mantido");
        assertNotNull(registry.describeAddProblem("novo", null, null));
        registry.saveEmojis();
        assertEquals(broken, Files.readString(file.toPath(), StandardCharsets.UTF_8), "arquivo quebrado nao e sobrescrito");
    }

    @Test
    void sharedTextureAndMissingFiles() throws Exception {
        EmojiRegistry registry = newRegistry();
        registry.addEmoji("sumido", null, null, EmojiUtilsAndTexturesTest.png(16, 16));
        Emoji emoji = registry.getEmoji("sumido");
        Files.delete(registry.textureFileOf(emoji).toPath());

        assertFalse(registry.hasTexture(emoji));
        assertTrue(registry.getEmojisWithoutTexture().stream().anyMatch(e -> e.getId().equals("sumido")));

        // sem textura o emoji continua cadastrado e podendo ser completado depois
        Emoji completed = registry.addEmoji("sumido", "racing", null, EmojiUtilsAndTexturesTest.png(8, 8));
        assertEquals("racing", completed.getCategory());
        assertEquals("sumido.png", completed.getTexture());
        assertEquals(8, completed.getSize());
        assertTrue(registry.hasTexture(completed));
    }
}
