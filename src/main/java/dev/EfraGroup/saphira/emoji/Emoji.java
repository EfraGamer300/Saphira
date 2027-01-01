package dev.EfraGroup.saphira.emoji;

import java.util.Objects;

public class Emoji {

    private final String id;
    private final String code;
    /** Unicode codepoint (PUA) that renders this emoji; persisted in emojis.yml as {@code char}. */
    private int codepoint = -1;
    private String texture;
    /** Pixel size of the PNG, only informative (used in the missing texture report). */
    private int size;
    private String category;
    /** Nome personalizado opcional (exibicao e busca); {@code null} = usar o id. */
    private String customName;
    private boolean animated;
    private boolean glow;
    private String permission;
    /** Optional per emoji font overrides; {@code null} means "use the config default". */
    private Integer height;
    private Integer ascent;

    public Emoji(String id, String code) {
        this.id = id;
        this.code = code;
        this.size = 16;
        this.category = "general";
        this.animated = false;
        this.glow = false;
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    /** Normalized code without the colons, the key used by the lookups. */
    public String getCodeKey() {
        return EmojiUtils.normalizeCode(code);
    }

    public int getCodepoint() {
        return codepoint;
    }

    public void setCodepoint(int codepoint) {
        this.codepoint = codepoint;
    }

    public boolean hasCodepoint() {
        return EmojiUtils.isValidCodepoint(codepoint);
    }

    public String getTexture() {
        return texture;
    }

    public void setTexture(String texture) {
        this.texture = texture;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        String normalized = EmojiUtils.normalizeCategory(category);
        this.category = normalized.isEmpty() ? "general" : normalized;
    }

    /** Nome personalizado configurado, ou {@code null} quando o emoji usa o id. */
    public String getCustomName() {
        return customName;
    }

    public void setCustomName(String customName) {
        this.customName = EmojiUtils.cleanCustomName(customName);
    }

    public boolean hasCustomName() {
        return customName != null && !customName.isBlank();
    }

    /** Nome mostrado em buscas, menus e listagens: personalizado ou o id. */
    public String getDisplayName() {
        return hasCustomName() ? customName : id;
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    public boolean isGlow() {
        return glow;
    }

    public void setGlow(boolean glow) {
        this.glow = glow;
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public boolean hasPermission() {
        return permission != null && !permission.isEmpty();
    }

    /** Font height override, {@code null} when the emoji uses the config default. */
    public Integer getHeight() {
        return height;
    }

    public void setHeight(Integer height) {
        this.height = height;
    }

    /** Font ascent override, {@code null} when the emoji uses the config default. */
    public Integer getAscent() {
        return ascent;
    }

    public void setAscent(Integer ascent) {
        this.ascent = ascent;
    }

    public String getCharacter() {
        return EmojiUtils.toCharacter(codepoint);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Emoji emoji = (Emoji) o;
        return Objects.equals(id, emoji.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Emoji{" +
                "id='" + id + '\'' +
                ", code='" + code + '\'' +
                ", category='" + category + '\'' +
                ", name='" + customName + '\'' +
                ", codepoint=" + codepoint +
                '}';
    }
}
