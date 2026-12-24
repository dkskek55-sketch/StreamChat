package dev.streamchat.hud;

import dev.streamchat.StreamChatMod;
import dev.streamchat.chat.ChatMessage;
import dev.streamchat.chat.ChatPlatform;
import dev.streamchat.config.StreamChatConfig;
import dev.streamchat.gui.GlassRenderer;
import dev.streamchat.gui.SmoothTextRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import org.lwjgl.opengl.GL11;

import java.util.List;

public final class StreamChatHud {
    private static final int HEADER_HEIGHT = 23;
    private static final int LINE_HEIGHT = 14;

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
        int panelHeight = HEADER_HEIGHT + Math.max(1, Math.min(limit, allMessages.size()))
                * (LINE_HEIGHT + config.lineSpacing) + 9;
        float scale = config.hudScale;
        int accent = config.accentColor();
        int glowAlpha = Math.min(190, config.highlight * 2);
        float radius = config.cornerRadius;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_LINE_BIT | GL11.GL_HINT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslatef(config.hudX, config.hudY, 0.0F);
        GL11.glScalef(scale, scale, 1.0F);

        GlassRenderer.drawRoundedRect(-4, -3, width + 8, panelHeight + 6, radius, 0x50000000);
        GlassRenderer.drawGlow(0, 0, width, panelHeight, radius,
                GlassRenderer.withAlpha(accent, glowAlpha));
        int base = config.backgroundColor();
        int alpha = (int) (((base >>> 24) & 0xFF) * config.backgroundAlpha / 100.0F);
        GlassRenderer.drawRoundedRect(0, 0, width, panelHeight, radius,
                (alpha << 24) | (base & 0x00FFFFFF));
        GlassRenderer.drawRoundedRect(1, 1, width - 2, HEADER_HEIGHT + 1, Math.max(0, radius - 1),
                GlassRenderer.withAlpha(accent, 26));
        GlassRenderer.drawRoundedRect(3, 2, width - 6, 1, 1, 0x20FFFFFF);
        GlassRenderer.drawRoundedOutline(0, 0, width, panelHeight, radius,
                GlassRenderer.withAlpha(accent, glowAlpha), 1.0F);
        GlassRenderer.drawRoundedRect(8, HEADER_HEIGHT, width - 16, 1, 1, 0x35FFFFFF);

        Minecraft client = Minecraft.getInstance();
        TextRenderer renderer = client.textRenderer;
        drawText(config, renderer, "STREAMCHAT", 9, 7, 0xFFF1F7FF, false);
        String summary = connectionSummary();
        int summaryWidth = textWidth(config, renderer, summary, false);
        drawText(config, renderer, summary, width - summaryWidth - 9, 7, accent, false);
        int y = HEADER_HEIGHT + 5;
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
            String username = textTrim(config, renderer, message.username, Math.max(20, width - 90),
                    config.usernameBold);
            int usernameWidth = textWidth(config, renderer, username, config.usernameBold);
            String content = textTrim(config, renderer, message.text,
                    Math.max(12, width - 61 - usernameWidth), config.messageBold);
            GlassRenderer.drawRoundedRect(8, y - 1, 29, 12, Math.min(5, radius),
                    (fade * 46 / 255 << 24) | (message.platform.color & 0x00FFFFFF));
            drawText(config, renderer, message.platform.badge, 10, y + 1, badgeColor, false);
            int nameX = 43;
            drawText(config, renderer, username, nameX, y,
                    (fade << 24) | (message.platform.color & 0x00FFFFFF), config.usernameBold);
            int contentX = nameX + usernameWidth;
            drawText(config, renderer, ": " + content, contentX, y, foreground, config.messageBold);
            y += LINE_HEIGHT + config.lineSpacing;
            rendered++;
        }
        if (rendered == 0) {
            drawText(config, renderer, "Ожидание сообщений...", 9, y, 0xFF9AA8BA, false);
        }
        GL11.glPopMatrix();
        GL11.glPopAttrib();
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

    private static void drawText(StreamChatConfig config, TextRenderer renderer, String text,
                                 int x, int y, int color, boolean bold) {
        if (config.customFont) {
            SmoothTextRenderer.draw(text, x, y, color, bold);
        } else {
            renderer.drawWithShadow((bold ? "\u00a7l" : "") + text, x, y, color);
        }
    }

    private static int textWidth(StreamChatConfig config, TextRenderer renderer, String text, boolean bold) {
        return config.customFont ? SmoothTextRenderer.width(text, bold) : renderer.getWidth(text);
    }

    private static String textTrim(StreamChatConfig config, TextRenderer renderer, String text,
                                   int maxWidth, boolean bold) {
        return config.customFont ? SmoothTextRenderer.trim(text, maxWidth, bold) : renderer.trim(text, maxWidth);
    }
}
