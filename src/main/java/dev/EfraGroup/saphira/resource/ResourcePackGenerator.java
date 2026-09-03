package dev.EfraGroup.saphira.resource;

import dev.EfraGroup.saphira.Saphira;
import dev.EfraGroup.saphira.emoji.Emoji;
import dev.EfraGroup.saphira.emoji.EmojiUtils;

import java.io.*;
import java.util.List;
import java.util.logging.Level;

public class ResourcePackGenerator {

    private final Saphira plugin;
    private File packFolder;
    private File assetsFolder;

    public ResourcePackGenerator(Saphira plugin) {
        this.plugin = plugin;
    }

    /**
     * Generate the resource pack with all emojis
     */
    public void generate() {
        packFolder = new File(plugin.getDataFolder(), "resource-pack");
        if (!packFolder.exists()) {
            packFolder.mkdirs();
        }

        // Create pack.mcmeta
        createPackMeta();

        // Create assets folder structure
        assetsFolder = new File(packFolder, "assets/saphira");
        new File(assetsFolder, "font").mkdirs();
        new File(assetsFolder, "textures/emoji").mkdirs();

        // Generate font file
        generateFont();

        // Generate emoji textures (placeholder for now)
        generateTexturePlaceholders();

        plugin.getLogger().info("Resource pack gerada em: " + packFolder.getAbsolutePath());
    }

    private void createPackMeta() {
        File mcmeta = new File(packFolder, "pack.mcmeta");
        try (FileWriter writer = new FileWriter(mcmeta)) {
            writer.write("{\n");
            writer.write("  \"pack\": {\n");
            writer.write("    \"pack_format\": 46,\n");
            writer.write("    \"description\": \"§b§lSaphira §7- Custom Emojis\"\n");
            writer.write("  }\n");
            writer.write("}\n");
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Erro ao criar pack.mcmeta!", e);
        }
    }

    private void generateFont() {
        File fontFile = new File(assetsFolder, "font/emojis.json");
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"providers\": [\n");

        List<Emoji> emojis = plugin.getEmojiRegistry().getEmojis();
        for (int i = 0; i < emojis.size(); i++) {
            Emoji emoji = emojis.get(i);
            json.append("    {\n");
            json.append("      \"type\": \"bitmap\",\n");
            json.append("      \"file\": \"saphira:emoji/").append(emoji.getId()).append("\",\n");
            json.append("      \"ascent\": 8,\n");
            json.append("      \"height\": ").append(emoji.getSize()).append(",\n");
            json.append("      \"chars\": [\"").append(escapeJson(emoji.getCharacter())).append("\"]\n");
            json.append("    }");
            if (i < emojis.size() - 1) json.append(",");
            json.append("\n");
        }

        json.append("  ]\n");
        json.append("}\n");

        try (FileWriter writer = new FileWriter(fontFile)) {
            writer.write(json.toString());
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Erro ao gerar fonte!", e);
        }
    }

    private void generateTexturePlaceholders() {
        // Create placeholder info file
        File infoFile = new File(new File(assetsFolder, "textures/emoji"), "README.txt");
        try (FileWriter writer = new FileWriter(infoFile)) {
            writer.write("Coloque as texturas dos emojis aqui:\n\n");
            for (Emoji emoji : plugin.getEmojiRegistry().getEmojis()) {
                writer.write(emoji.getId() + ".png (" + emoji.getSize() + "x" + emoji.getSize() + ")\n");
            }
            writer.write("\nFormato: PNG com transparencia\n");
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Erro ao criar README de texturas!", e);
        }
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public File getPackFolder() {
        return packFolder;
    }
}
