package dev.EfraGroup.saphira.emoji;

import java.util.Objects;

public class Emoji {

    private final String id;
    private final String code;
    private String texture;
    private int size;
    private String category;
    private boolean animated;
    private boolean glow;
    private String permission;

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
        this.category = category;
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

    public String getCharacter() {
        // Returns the Unicode character for this emoji
        return EmojiUtils.idToCharacter(id);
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
                '}';
    }
}
