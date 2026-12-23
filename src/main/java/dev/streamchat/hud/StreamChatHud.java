package dev.streamchat.hud;

import dev.streamchat.StreamChatMod;
import dev.streamchat.chat.ChatMessage;
import dev.streamchat.chat.ChatPlatform;
import dev.streamchat.config.StreamChatConfig;
import dev.streamchat.gui.GlassRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import org.lwjgl.opengl.GL11;

import java.util.List;

public final class StreamChatHud {
    private static final int WIDTH = 270;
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
        int panelHeight = HEADER_HEIGHT + Math.max(1, Math.min(limit, allMessages.size())) * LINE_HEIGHT + 9;
        float scale = config.hudScale;
        int accent = config.accentColor();
        int glowAlpha = Math.min(190, config.highlight * 2);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_LINE_BIT | GL11.GL_HINT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslatef(config.hudX, config.hudY, 0.0F);
        GL11.glScalef(scale, scale, 1.0F);

        GlassRenderer.drawRoundedRect(-4, -3, WIDTH + 8, panelHeight + 6, 12, 0x50000000);
        GlassRenderer.drawGlow(0, 0, WIDTH, panelHeight, 10,
                GlassRenderer.withAlpha(accent, glowAlpha));
        int base = config.backgroundColor();
        int alpha = (int) (((base >>> 24) & 0xFF) * config.backgroundAlpha / 100.0F);
        GlassRenderer.drawRoundedRect(0, 0, WIDTH, panelHeight, 10,
                (alpha << 24) | (base & 0x00FFFFFF));
        GlassRenderer.drawRoundedRect(1, 1, WIDTH - 2, HEADER_HEIGHT + 1, 9,
                GlassRenderer.withAlpha(accent, 26));
        GlassRenderer.drawRoundedRect(3, 2, WIDTH - 6, 1, 1, 0x20FFFFFF);
        GlassRenderer.drawRoundedOutline(0, 0, WIDTH, panelHeight, 10,
                GlassRenderer.withAlpha(accent, glowAlpha), 1.0F);
        GlassRenderer.drawRoundedRect(8, HEADER_HEIGHT, WIDTH - 16, 1, 1, 0x35FFFFFF);

        Minecraft client = Minecraft.getInstance();
        TextRenderer renderer = client.textRenderer;
        renderer.drawWithShadow("STREAMCHAT", 9, 7, 0xFFF1F7FF);
        renderer.drawWithShadow(connectionSummary(), WIDTH - 74, 7, accent);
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
            String username = renderer.trim(message.username, 76);
            String content = renderer.trim(message.text,
                    Math.max(32, WIDTH - 61 - renderer.getWidth(username)));
            GlassRenderer.drawRoundedRect(8, y - 1, 29, 12, 5,
                    (fade * 46 / 255 << 24) | (message.platform.color & 0x00FFFFFF));
            renderer.drawWithShadow(message.platform.badge, 10, y + 1, badgeColor);
            int nameX = 43;
            renderer.drawWithShadow(username, nameX, y, (fade << 24) | (message.platform.color & 0x00FFFFFF));
            int contentX = nameX + renderer.getWidth(username);
            renderer.drawWithShadow(": " + content, contentX, y, foreground);
            y += LINE_HEIGHT;
            rendered++;
        }
        if (rendered == 0) {
            renderer.drawWithShadow("Ожидание сообщений...", 9, y, 0xFF9AA8BA);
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
}
