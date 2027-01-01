package dev.EfraGroup.saphira.emoji;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmojiSearchIndexTest {

    private static Emoji emoji(String id, String code, String category, String customName) {
        Emoji emoji = new Emoji(id, code);
        emoji.setCategory(category);
        emoji.setCustomName(customName);
        return emoji;
    }

    private static List<Emoji> sample() {
        List<Emoji> list = new ArrayList<>();
        list.add(emoji("heart", ":heart:", "general", "Coração Vermelho"));
        list.add(emoji("flag_heart", ":flag_heart:", "racing", null));
        list.add(emoji("yellow_flag", ":yellow_flag:", "racing", "Bandeira Amarela"));
        list.add(emoji("star", ":star:", "general", null));
        return list;
    }

    private static List<String> ids(List<Emoji> emojis) {
        return emojis.stream().map(Emoji::getId).toList();
    }

    @Test
    void resolveByEverything() {
        EmojiSearchIndex index = EmojiSearchIndex.of(sample());
        Emoji heart = index.resolve("heart");
        assertNotNull(heart);
        assertEquals("heart", heart.getId());

        assertSame(heart, index.resolve(":heart:"));
        assertSame(heart, index.resolve("HEART"));
        assertSame(heart, index.resolve("Coração Vermelho"));
        assertSame(heart, index.resolve("coracao vermelho"));
        assertSame(heart, index.resolve("coracao_vermelho"));
        assertEquals("star", index.resolve(":star:").getId());
        assertNull(index.resolve("nao_existe"));
        assertNull(index.resolve(null));
        assertNull(index.resolve("  "));
    }

    @Test
    void conflictsIncludeIdCodeAndCustomName() {
        EmojiSearchIndex index = EmojiSearchIndex.of(sample());

        assertNotNull(index.findConflict("heart", ":heart:", null, null), "id repetido");
        assertNotNull(index.findConflict("novo", ":heart:", null, null), "codigo repetido");
        assertNotNull(index.findConflict("novo", ":novo:", "heart", null), "nome igual a id");
        assertNotNull(index.findConflict("coracao_vermelho", ":x:", null, null), "id igual ao slug do nome");
        assertNotNull(index.findConflict("novo", ":x:", "Bandeira Amarela", null), "nome repetido");
        assertNotNull(index.findConflict("novo", ":bandeira_amarela:", null, null), "codigo igual ao slug do nome");

        assertNull(index.findConflict("novo", ":novo:", "Nome Novo", null));
        // O proprio emoji pode manter o proprio nome/codigo
        assertNull(index.findConflict("heart", ":heart:", "Coração Vermelho", "heart"));
    }

    @Test
    void searchByFieldsAndAccents() {
        EmojiSearchIndex index = EmojiSearchIndex.of(sample());

        assertEquals(List.of("heart", "flag_heart"), ids(index.search("heart")));
        assertEquals(List.of("heart", "flag_heart"), ids(index.search(":heart:")));
        assertEquals(List.of("heart"), ids(index.search("coracao")));
        assertEquals(List.of("heart"), ids(index.search("Coração")));
        assertEquals(List.of("heart"), ids(index.search("nome:vermelho")));
        assertEquals(List.of("yellow_flag"), ids(index.search("name:bandeira")));
        assertEquals(List.of("heart", "flag_heart"), ids(index.search("id:heart")));
        assertEquals(List.of("flag_heart"), ids(index.search("id:flag_heart")));
        assertEquals(List.of("yellow_flag"), ids(index.search("code:yellow")));
        assertEquals(List.of("yellow_flag", "flag_heart"), ids(index.search("cat:racing")));
        // flag_heart comeca com "flag" (prefixo vence "flag" no meio do id de yellow_flag)
        assertEquals(List.of("flag_heart", "yellow_flag"), ids(index.search("@racing flag")));
        assertEquals(List.of("flag_heart"), ids(index.search("cat:racing heart")));
        assertEquals(List.of("yellow_flag"), ids(index.search("cat:racing amarela")));
        assertTrue(index.search("cat:general inexistente").isEmpty());
    }

    @Test
    void rankingPutsExactThenPrefixThenContains() {
        List<Emoji> list = new ArrayList<>();
        list.add(emoji("meu_flag_especial", ":a:", "general", null));
        list.add(emoji("flag_extra", ":b:", "general", null));
        list.add(emoji("flag", ":c:", "general", null));
        EmojiSearchIndex index = EmojiSearchIndex.of(list);

        assertEquals(List.of("flag", "flag_extra", "meu_flag_especial"), ids(index.search("flag")));
        // limite respeitado
        assertEquals(List.of("flag", "flag_extra"), ids(index.search("flag", 2)));
    }

    @Test
    void emptyQueryListsAllAndLimitZeroMeansAll() {
        EmojiSearchIndex index = EmojiSearchIndex.of(sample());
        assertEquals(4, index.search("").size());
        assertTrue(index.search(null).isEmpty());
        assertEquals(4, index.search("   ").size());
        assertEquals(2, index.search("", 2).size());
        assertEquals(0, EmojiSearchIndex.empty().search("heart").size());
    }

    @Test
    void customNameWithoutAccentMatchesCustomNameWithAccent() {
        EmojiSearchIndex index = EmojiSearchIndex.of(sample());
        List<String> found = ids(index.search("coracao vermelho"));
        assertEquals(List.of("heart"), found);
    }
}
