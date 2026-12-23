package dev.streamchat.hud;

import dev.streamchat.StreamChatMod;
import dev.streamchat.chat.ChatMessage;
import dev.streamchat.chat.ChatPlatform;
import dev.streamchat.config.StreamChatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import org.lwjgl.opengl.GL11;

import java.util.List;

public final class StreamChatHud {
    private static final int WIDTH = 270;
    private static final int HEADER_HEIGHT = 20;
    private static final int LINE_HEIGHT = 13;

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
        int panelHeight = HEADER_HEIGHT + Math.max(1, Math.min(limit, allMessages.size())) * LINE_HEIGHT + 8;
        float scale = config.hudScale;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LINE_BIT);
        GL11.glPushMatrix();
        GL11.glTranslatef(config.hudX, config.hudY, 0.0F);
        GL11.glScalef(scale, scale, 1.0F);
        roundedRect(-3, -2, WIDTH + 3, panelHeight + 2, 8, 0x50000000);
        int base = config.backgroundColor();
        int alpha = (int) (((base >>> 24) & 0xFF) * config.backgroundAlpha / 100.0F);
        roundedRect(0, 0, WIDTH, panelHeight, 7, (alpha << 24) | (base & 0x00FFFFFF));
        int highlightAlpha = (int) (config.highlight * 2.0F);
        roundedOutline(0, 0, WIDTH, panelHeight, 7, (highlightAlpha << 24) | 0x00FFFFFF);
        roundedRect(2, 1, WIDTH - 2, 2, 1, ((highlightAlpha / 2) << 24) | 0x00FFFFFF);

        Minecraft client = Minecraft.getInstance();
        TextRenderer renderer = client.textRenderer;
        renderer.drawWithShadow("StreamChat", 9, 6, 0xFFEAF4FF);
        renderer.drawWithShadow(connectionSummary(), WIDTH - 92, 6, 0xFFB9C7D8);
        int y = HEADER_HEIGHT + 2;
        int rendered = 0;
        for (int index = allMessages.size() - 1; index >= 0 && rendered < limit; index--) {
            ChatMessage message = allMessages.get(index);
            int age = now - (int) (message.receivedAt / 1000L);
            if (age >= config.fadeSeconds) {
                continue;
            }
            int fade = Math.max(40, 255 - (age * 210 / config.fadeSeconds));
            int usernameColor = (fade << 24) | 0x00FFFFFF;
            String username = renderer.trim(message.username, 76);
            String content = renderer.trim(message.text, Math.max(32, WIDTH - 60 - renderer.getWidth(username)));
            renderer.drawWithShadow(message.platform.badge, 8, y, (fade << 24) | (message.platform.color & 0x00FFFFFF));
            renderer.drawWithShadow(username, 44, y, usernameColor);
            int nameWidth = renderer.getWidth(username);
            renderer.drawWithShadow(": " + content, 47 + nameWidth, y, (fade << 24) | 0x00D8E0EA);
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

    private static void roundedRect(float x, float y, float width, float height, float radius, int color) {
        drawRoundShape(x, y, width, height, radius, color, false);
    }

    private static void roundedOutline(float x, float y, float width, float height, float radius, int color) {
        drawRoundShape(x, y, width, height, radius, color, true);
    }

    private static void drawRoundShape(float x, float y, float width, float height,
                                       float radius, int color, boolean outline) {
        float a = ((color >>> 24) & 0xFF) / 255.0F;
        float r = ((color >>> 16) & 0xFF) / 255.0F;
        float g = ((color >>> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(outline ? GL11.GL_LINE_LOOP : GL11.GL_POLYGON);
        for (int corner = 0; corner < 4; corner++) {
            float centerX = x + (corner == 0 || corner == 3 ? radius : width - radius);
            float centerY = y + (corner < 2 ? radius : height - radius);
            float start = -180.0F + corner * 90.0F;
            for (int step = 0; step <= 6; step++) {
                double angle = Math.toRadians(start + step * 15.0F);
                GL11.glVertex2d(centerX + Math.cos(angle) * radius, centerY + Math.sin(angle) * radius);
            }
        }
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
