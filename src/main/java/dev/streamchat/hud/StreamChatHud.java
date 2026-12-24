package dev.streamchat.hud;

import dev.streamchat.StreamChatMod;
import dev.streamchat.chat.ChatMessage;
import dev.streamchat.chat.ChatPlatform;
import dev.streamchat.config.StreamChatConfig;
import dev.streamchat.gui.GlassRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.BufferUtils;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StreamChatHud {
    private static final int HEADER_HEIGHT = 23;
    private static final FontRenderContext FONT_CONTEXT = new FontRenderContext(new AffineTransform(), true, true);
    private static final Map<String, FontTexture> FONT_CACHE = new LinkedHashMap<String, FontTexture>(160, 0.75F, true);

    private StreamChatHud() {
    }

    public static void render() {
        if (StreamChatMod.INSTANCE == null || StreamChatMod.CONFIG == null || StreamChatMod.CHAT == null) {
            return;
        }
        StreamChatConfig config = StreamChatMod.CONFIG;
        if (!config.hudEnabled) {
            return;
        }
        List<ChatMessage> allMessages = StreamChatMod.CHAT.messages();
        int now = (int) (System.currentTimeMillis() / 1000L);
        int limit = config.messageLimit;
        int width = config.hudWidth;
        float textScale = config.fontScalePercent / 100.0F;
        int headerHeight = Math.max(HEADER_HEIGHT, Math.round(16.0F * textScale) + 7);
        int lineHeight = Math.max(9, Math.round(12.0F * textScale)) + config.lineSpacing;
        int panelHeight = headerHeight + Math.max(1, Math.min(limit, allMessages.size())) * (lineHeight + 5) + 9;
        float scale = config.hudScale;
        int accent = config.accentColor();
        int glowAlpha = Math.min(190, config.highlight * 2);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_LINE_BIT | GL11.GL_HINT_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        GL11.glTranslatef(config.hudX, config.hudY, 0.0F);
        GL11.glScalef(scale, scale, 1.0F);

        float radius = Math.min(config.cornerRadius, Math.min(width, panelHeight) / 2.0F);
        GlassRenderer.drawRoundedRect(-4, -3, width + 8, panelHeight + 6, radius + 2, 0x50000000);
        GlassRenderer.drawGlow(0, 0, width, panelHeight, radius,
                GlassRenderer.withAlpha(accent, glowAlpha));
        int base = config.backgroundColor();
        int alpha = (int) (((base >>> 24) & 0xFF) * config.backgroundAlpha / 100.0F);
        GlassRenderer.drawRoundedRect(0, 0, width, panelHeight, radius,
                (alpha << 24) | (base & 0x00FFFFFF));
        GlassRenderer.drawRoundedRect(1, 1, width - 2, headerHeight + 1, Math.max(0, radius - 1),
                GlassRenderer.withAlpha(accent, 26));
        GlassRenderer.drawRoundedRect(3, 2, width - 6, 1, 1, 0x20FFFFFF);
        GlassRenderer.drawRoundedOutline(0, 0, width, panelHeight, radius,
                GlassRenderer.withAlpha(accent, glowAlpha), 1.0F);
        GlassRenderer.drawRoundedRect(8, headerHeight, width - 16, 1, 1, 0x35FFFFFF);

        Minecraft client = Minecraft.getInstance();
        TextRenderer renderer = client.textRenderer;
        drawText("STREAMCHAT", 9, 7, 0xFFF1F7FF, false, config, renderer, textScale);
        String summary = connectionSummary();
        drawText(summary, width - textWidth(summary, false, config, renderer, textScale) - 9, 7,
                accent, false, config, renderer, textScale);
        int y = headerHeight + 5;
        int rendered = 0;
        for (int index = allMessages.size() - 1; index >= 0 && rendered < limit; index--) {
            ChatMessage message = allMessages.get(index);
            int age = now - (int) (message.receivedAt / 1000L);
            if (age >= config.fadeSeconds) {
                continue;
            }
            int fade = Math.max(40, 255 - (age * 210 / config.fadeSeconds));
            int foreground = (fade << 24) | 0x00FFFFFF;
            int badgeColor = (fade << 24) | (message.platform.color & 0x00FFFFFF);
            int available = width - 61;
            String username = trim(message.username, available,
                    config.customFont, config.usernameBold, renderer, textScale);
            int usernameWidth = textWidth(username, config.usernameBold, config, renderer, textScale);
            String content = trim(message.text, Math.max(8, available - usernameWidth),
                    config.customFont, config.messageBold, renderer, textScale);
            GlassRenderer.drawRoundedRect(8, y - 1, 29, 12, 5,
                    (fade * 46 / 255 << 24) | (message.platform.color & 0x00FFFFFF));
            renderer.drawWithShadow(message.platform.badge, 10, y + 1, badgeColor);
            int nameX = 43;
            drawText(username, nameX, y, (fade << 24) | (message.platform.color & 0x00FFFFFF),
                    config.usernameBold, config, renderer, textScale);
            int contentX = nameX + usernameWidth;
            drawText(": " + content, contentX, y, foreground, config.messageBold, config, renderer, textScale);
            y += lineHeight + 5;
            rendered++;
        }
        if (rendered == 0) {
            drawText("Ожидание сообщений...", 9, y, 0xFF9AA8BA, false, config, renderer, textScale);
        }
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static String trim(String text, float maxWidth, boolean customFont, boolean bold,
                               TextRenderer renderer, float textScale) {
        if (width(text, customFont, bold, renderer) * textScale <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + ellipsis, customFont, bold, renderer) * textScale > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }

    private static int textWidth(String text, boolean bold, StreamChatConfig config,
                                 TextRenderer renderer, float scale) {
        return Math.round(width(text, config.customFont, bold, renderer) * scale);
    }

    private static int width(String text, boolean customFont, boolean bold, TextRenderer renderer) {
        if (!customFont) {
            return renderer.getWidth((bold ? "\u00a7l" : "") + text);
        }
        return (int) Math.ceil(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, 10)
                .getStringBounds(text, FONT_CONTEXT).getWidth());
    }

    private static void drawText(String text, int x, int y, int color, boolean bold, StreamChatConfig config,
                                 TextRenderer renderer, float scale) {
        if (!config.customFont) {
            GL11.glPushMatrix();
            GL11.glTranslatef(x, y, 0.0F);
            GL11.glScalef(scale, scale, 1.0F);
            renderer.drawWithShadow((bold ? "\u00a7l" : "") + text, 0, 0, color);
            GL11.glPopMatrix();
        } else {
            FontTexture.draw(text, x, y, color, bold, Math.max(5, Math.round(10 * scale)));
        }
    }

    public static void drawPreviewText(String text, int x, int y, int color, boolean bold) {
        StreamChatConfig config = StreamChatMod.CONFIG;
        if (config != null) {
            float scale = config.fontScalePercent / 100.0F;
            TextRenderer renderer = Minecraft.getInstance().textRenderer;
            int previewWidth = Math.max(1, Math.min(320, config.hudWidth) - 16);
            String visible = trim(text, previewWidth, config.customFont, bold, renderer, scale);
            drawText(visible, x, y, color, bold, config, renderer, scale);
        }
    }

    private static String connectionSummary() {
        int active = 0;
        for (ChatPlatform platform : ChatPlatform.values()) {
            if (StreamChatMod.CHAT.isConnected(platform)) {
                active++;
            }
        }
        return active + "/3 online";
    }

    private static final class FontTexture {
        private final int texture;
        private final int width;
        private final int height;

        private FontTexture(String text, boolean bold, int size) {
            Font font = new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size);
            BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            graphics.setFont(font);
            java.awt.FontMetrics metrics = graphics.getFontMetrics();
            width = Math.max(1, metrics.stringWidth(text) + 2);
            height = Math.max(1, metrics.getHeight() + 2);
            graphics.dispose();
            image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            graphics = image.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setFont(font);
            graphics.setColor(java.awt.Color.WHITE);
            graphics.drawString(text, 1, graphics.getFontMetrics().getAscent() + 1);
            graphics.dispose();

            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
            for (int pixel : image.getRGB(0, 0, width, height, null, 0, width)) {
                pixels.put((byte) ((pixel >>> 16) & 0xFF));
                pixels.put((byte) ((pixel >>> 8) & 0xFF));
                pixels.put((byte) (pixel & 0xFF));
                pixels.put((byte) ((pixel >>> 24) & 0xFF));
            }
            pixels.flip();
            texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, width, height, 0,
                    GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        }

        private static FontTexture get(String text, boolean bold, int size) {
            String key = size + ":" + bold + ":" + text;
            FontTexture cached = FONT_CACHE.get(key);
            if (cached == null) {
                cached = new FontTexture(text, bold, size);
                FONT_CACHE.put(key, cached);
                if (FONT_CACHE.size() > 128) {
                    Iterator<FontTexture> iterator = FONT_CACHE.values().iterator();
                    FontTexture oldest = iterator.next();
                    iterator.remove();
                    GL11.glDeleteTextures(oldest.texture);
                }
            }
            return cached;
        }

        private static void draw(String text, float x, float y, int color, boolean bold, int size) {
            FontTexture font = get(text, bold, size);
            drawTexture(font, x + 1, y + 1, color & 0xFF000000);
            drawTexture(font, x, y, color);
        }

        private static void drawTexture(FontTexture font, float x, float y, int color) {
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT
                    | GL11.GL_CURRENT_BIT);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, font.texture);
            GL11.glColor4f(((color >>> 16) & 0xFF) / 255.0F, ((color >>> 8) & 0xFF) / 255.0F,
                    (color & 0xFF) / 255.0F, ((color >>> 24) & 0xFF) / 255.0F);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(0.0F, 1.0F); GL11.glVertex2f(x, y);
            GL11.glTexCoord2f(1.0F, 1.0F); GL11.glVertex2f(x + font.width, y);
            GL11.glTexCoord2f(1.0F, 0.0F); GL11.glVertex2f(x + font.width, y + font.height);
            GL11.glTexCoord2f(0.0F, 0.0F); GL11.glVertex2f(x, y + font.height);
            GL11.glEnd();
            GL11.glPopAttrib();
        }
    }
}
