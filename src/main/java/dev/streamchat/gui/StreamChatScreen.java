package dev.streamchat.gui;

import dev.streamchat.StreamChatMod;
import dev.streamchat.chat.ChatPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;

public final class StreamChatScreen extends Screen {
    private static final int PANEL_WIDTH = 540;
    private static final int PANEL_HEIGHT = 430;
    private final String[] inputs = new String[ChatPlatform.values().length];
    private int focusedInput = -1;
    private boolean waitingForKey;
    private boolean dragging;
    private boolean draggingAlpha;
    private boolean draggingHighlight;
    private int activeSliderLeft;
    private int activeSliderWidth;
    private int dragOffsetX;
    private int dragOffsetY;
    private int mouseX;
    private int mouseY;

    public StreamChatScreen() {
        for (ChatPlatform platform : ChatPlatform.values()) {
            inputs[platform.ordinal()] = StreamChatMod.CONFIG.channel(platform);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        fill(0, 0, width, height, 0xA5090D16);
        int left = Math.max(12, (width - PANEL_WIDTH) / 2);
        int top = Math.max(10, (height - PANEL_HEIGHT) / 2);
        int accent = StreamChatMod.CONFIG.accentColor();

        GlassRenderer.drawGlow(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14, accent);
        GlassRenderer.drawRoundedRect(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14, 0xE50B111B);
        GlassRenderer.drawRoundedRect(left + 1, top + 1, PANEL_WIDTH - 2, 68, 13,
                GlassRenderer.withAlpha(accent, 27));
        GlassRenderer.drawRoundedRect(left + 2, top + 2, PANEL_WIDTH - 4, PANEL_HEIGHT - 4, 12,
                GlassRenderer.withAlpha(StreamChatMod.CONFIG.backgroundColor(), 35));
        GlassRenderer.drawRoundedOutline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14,
                GlassRenderer.withAlpha(accent, 190), 1.0F);
        GlassRenderer.drawRoundedRect(left + 14, top + 65, PANEL_WIDTH - 28, 1, 1, 0x28FFFFFF);

        TextRenderer renderer = textRenderer;
        renderer.drawWithShadow("STREAMCHAT", left + 18, top + 14, 0xFFFFFFFF);
        renderer.drawWithShadow("LIQUID GLASS  /  NEON", left + 18, top + 31, accent);
        renderer.drawWithShadow("ПЛАТФОРМЫ", left + 18, top + 48, 0xFFB6C6D9);
        renderer.drawWithShadow("КАНАЛ / ССЫЛКА", left + 110, top + 48, 0xFFB6C6D9);
        renderer.drawWithShadow("HUD", left + 376, top + 48, 0xFFB6C6D9);
        renderer.drawWithShadow("СТАТУС", left + 442, top + 48, 0xFFB6C6D9);

        for (ChatPlatform platform : ChatPlatform.values()) {
            int y = top + 68 + platform.ordinal() * 48;
            boolean enabled = StreamChatMod.CONFIG.enabled(platform);
            boolean connected = StreamChatMod.CHAT.isConnected(platform);
            GlassRenderer.drawRoundedRect(left + 10, y, PANEL_WIDTH - 20, 43, 9,
                    enabled ? GlassRenderer.withAlpha(platform.color, 18) : 0x38131B27);
            if (enabled) {
                GlassRenderer.drawRoundedOutline(left + 10, y, PANEL_WIDTH - 20, 43, 9,
                        GlassRenderer.withAlpha(platform.color, 92), 1.0F);
                if (platform == ChatPlatform.TIKTOK) {
                    GlassRenderer.drawRoundedRect(left + 13, y + 7, 2, 29, 1, platform.secondaryColor);
                }
            }
            renderer.drawWithShadow(platform.badge, left + 18, y + 7, platform.color);
            renderer.drawWithShadow(platform.name(), left + 18, y + 21, 0xFFE3EAF5);

            int fieldX = left + 108;
            boolean focused = focusedInput == platform.ordinal();
            drawField(fieldX, y + 5, 245, 27, focused, accent);
            String value = inputs[platform.ordinal()];
            if (value.isEmpty()) {
                renderer.drawWithShadow("Вставьте ссылку или ник...", fieldX + 9, y + 14, 0xFF8997A9);
            } else {
                String shown = value.length() > 36 ? value.substring(value.length() - 36) : value;
                renderer.drawWithShadow(shown + (focused ? "_" : ""), fieldX + 9, y + 14, 0xFFEAF2FC);
            }

            drawToggle(left + 370, y + 10, enabled, platform.color);
            drawButton(left + 430, y + 7, 98, 28,
                    connected ? "ОТКЛЮЧИТЬ" : "ПОДКЛЮЧИТЬ",
                    connected ? 0xFF293443 : platform.color, connected ? 0xFF8997A9 : platform.secondaryColor);
            renderer.drawWithShadow(StreamChatMod.CHAT.status(platform), fieldX + 3, y + 34, 0xFF9EADBF);
        }

        int controlsY = top + 221;
        drawSectionTitle(left + 18, controlsY, "НАСТРОЙКИ HUD", accent);
        renderer.drawWithShadow("Сообщений: " + StreamChatMod.CONFIG.messageLimit,
                left + 104, controlsY + 22, 0xFFE7EDF5);
        renderer.drawWithShadow("Затухание: " + StreamChatMod.CONFIG.fadeSeconds + "с",
                left + 207, controlsY + 22, 0xFFE7EDF5);
        renderer.drawWithShadow("Цвет: " + StreamChatMod.CONFIG.colorPresetName(),
                left + 304, controlsY + 22, 0xFFE7EDF5);
        drawButton(left + 18, controlsY + 16, 74, 27,
                StreamChatMod.CONFIG.hudEnabled ? "HUD ВКЛ" : "HUD ВЫКЛ",
                StreamChatMod.CONFIG.hudEnabled ? accent : 0xFF293443, accent);
        drawButton(left + 103, controlsY + 40, 97, 25, "СООБЩЕНИЯ +/-", 0xFF202B39, accent);
        drawButton(left + 204, controlsY + 40, 91, 25, "ЗАТУХАНИЕ +/-", 0xFF202B39, accent);
        drawButton(left + 299, controlsY + 40, 97, 25, "ЦВЕТ ФОНА", 0xFF202B39, accent);
        renderer.drawWithShadow("ФОН", left + 405, controlsY + 36, 0xFFB6C6D9);
        renderer.drawWithShadow(StreamChatMod.CONFIG.backgroundAlpha + "%", left + 405, controlsY + 52, 0xFFEAF2FC);
        drawSlider(left + 430, controlsY + 43, 96, StreamChatMod.CONFIG.backgroundAlpha, accent);
        renderer.drawWithShadow("БЛИК", left + 405, controlsY + 70, 0xFFB6C6D9);
        renderer.drawWithShadow(StreamChatMod.CONFIG.highlight + "%", left + 405, controlsY + 86, 0xFFEAF2FC);
        drawSlider(left + 430, controlsY + 77, 96, StreamChatMod.CONFIG.highlight, accent);

        drawButton(left + 18, controlsY + 72, 83, 25,
                "МАСШТАБ " + Math.round(StreamChatMod.CONFIG.hudScale * 100) + "%", 0xFF202B39, accent);
        drawButton(left + 105, controlsY + 72, 82, 25,
                waitingForKey ? "НАЖМИТЕ" : "КЛАВИША " + Keyboard.getKeyName(StreamChatMod.CONFIG.openSettingsKey),
                waitingForKey ? accent : 0xFF202B39, accent);
        drawColorControls(left, controlsY + 103, accent);

        drawButton(width - 96, 12, 82, 26, "ГОТОВО", accent, accent);
        renderer.drawWithShadow("ЦВЕТ RGB: " + hex(StreamChatMod.CONFIG.customColor),
                left + 18, controlsY + 133, 0xFFB6C6D9);
        renderer.drawWithShadow("ПЕРЕТАЩИТЕ ПРЕДПРОСМОТР HUD, ЧТОБЫ ИЗМЕНИТЬ ЕГО ПОЗИЦИЮ",
                left + 18, controlsY + 150, 0xFF8997A9);
        drawHudPreview(left + 18, controlsY + 166, accent);
    }

    private void drawColorControls(int left, int y, int accent) {
        drawButton(left + 194, y, 38, 24, "R-", 0xFF33212A, accent);
        drawButton(left + 234, y, 38, 24, "R+", 0xFF202B39, accent);
        drawButton(left + 274, y, 38, 24, "G-", 0xFF33212A, accent);
        drawButton(left + 314, y, 38, 24, "G+", 0xFF202B39, accent);
        drawButton(left + 354, y, 38, 24, "B-", 0xFF33212A, accent);
        drawButton(left + 394, y, 38, 24, "B+", 0xFF202B39, accent);
    }

    private void drawHudPreview(int x, int y, int accent) {
        GlassRenderer.drawGlow(x, y, 140, 35, 8, accent);
        GlassRenderer.drawRoundedRect(x, y, 140, 35, 8, 0xC90A1019);
        GlassRenderer.drawRoundedRect(x + 2, y + 1, 136, 2, 2, 0x20FFFFFF);
        textRenderer.drawWithShadow("StreamChat [TT] Пример", x + 7, y + 7, 0xFFFFFFFF);
        textRenderer.drawWithShadow("Перетащить HUD", x + 7, y + 19, 0xFF9EADBF);
    }

    private void drawSectionTitle(int x, int y, String label, int accent) {
        GlassRenderer.drawRoundedRect(x, y + 2, 3, 11, 2, accent);
        textRenderer.drawWithShadow(label, x + 9, y + 3, 0xFFEAF2FC);
    }

    private void drawField(int x, int y, int fieldWidth, int fieldHeight, boolean focused, int accent) {
        boolean hovered = inside(mouseX, mouseY, x, y, fieldWidth, fieldHeight);
        GlassRenderer.drawRoundedRect(x, y, fieldWidth, fieldHeight, 7,
                focused ? 0xFF101C29 : hovered ? 0xFF111A26 : 0xD90D141E);
        if (focused) {
            GlassRenderer.drawGlow(x, y, fieldWidth, fieldHeight, 7, accent);
        } else {
            GlassRenderer.drawRoundedOutline(x, y, fieldWidth, fieldHeight, 7,
                    0x503F5268, 1.0F);
        }
    }

    private void drawToggle(int x, int y, boolean enabled, int accent) {
        int track = enabled ? accent : 0xFF303B49;
        GlassRenderer.drawRoundedRect(x, y, 53, 22, 11, track);
        if (enabled && inside(mouseX, mouseY, x, y, 53, 22)) {
            GlassRenderer.drawGlow(x, y, 53, 22, 11, accent);
        }
        GlassRenderer.drawRoundedRect(enabled ? x + 31 : x + 3, y + 3, 16, 16, 8, 0xFFF5F8FC);
    }

    private void drawButton(int x, int y, int buttonWidth, int buttonHeight,
                            String label, int color, int accent) {
        boolean hovered = inside(mouseX, mouseY, x, y, buttonWidth, buttonHeight);
        int fillColor = hovered ? blend(color, 0xFFFFFFFF, 24) : color;
        GlassRenderer.drawRoundedRect(x, y, buttonWidth, buttonHeight, Math.min(9, buttonHeight / 2.0F),
                GlassRenderer.withAlpha(fillColor, hovered ? 245 : 220));
        if (hovered) {
            GlassRenderer.drawGlow(x, y, buttonWidth, buttonHeight,
                    Math.min(9, buttonHeight / 2.0F), accent);
        } else {
            GlassRenderer.drawRoundedOutline(x, y, buttonWidth, buttonHeight,
                    Math.min(9, buttonHeight / 2.0F), GlassRenderer.withAlpha(accent, 95), 1.0F);
        }
        int textWidth = textRenderer.getWidth(label);
        int textX = x + Math.max(3, (buttonWidth - textWidth) / 2);
        int textY = y + (buttonHeight - 8) / 2;
        textRenderer.drawWithShadow(label, textX, textY, 0xFFF5F8FC);
    }

    private void drawSlider(int x, int y, int sliderWidth, int value, int accent) {
        GlassRenderer.drawRoundedRect(x, y, sliderWidth, 8, 4, 0xFF263342);
        GlassRenderer.drawRoundedRect(x, y, Math.max(8, sliderWidth * value / 100), 8, 4, accent);
        int knobX = x + sliderWidth * value / 100;
        GlassRenderer.drawGlow(knobX - 5, y - 4, 10, 16, 5, accent);
        GlassRenderer.drawRoundedRect(knobX - 3, y - 2, 6, 12, 3, 0xFFF4F8FC);
    }

    private void setSlider(int mouseX, int left, int sliderWidth, boolean alpha) {
        int value = Math.max(0, Math.min(100, (mouseX - left) * 100 / sliderWidth));
        if (alpha) {
            StreamChatMod.CONFIG.backgroundAlpha = value;
        } else {
            StreamChatMod.CONFIG.highlight = value;
        }
        StreamChatMod.CONFIG.save();
    }

    private void saveInputs() {
        for (ChatPlatform platform : ChatPlatform.values()) {
            StreamChatMod.CONFIG.setChannel(platform, inputs[platform.ordinal()]);
        }
        StreamChatMod.CONFIG.save();
    }

    private static int blend(int from, int to, int amount) {
        int r = (((from >>> 16) & 0xFF) * (100 - amount) + ((to >>> 16) & 0xFF) * amount) / 100;
        int g = (((from >>> 8) & 0xFF) * (100 - amount) + ((to >>> 8) & 0xFF) * amount) / 100;
        int b = ((from & 0xFF) * (100 - amount) + (to & 0xFF) * amount) / 100;
        return (from & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    private static String hex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    private static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x <= left + width && y >= top && y <= top + height;
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) {
            return;
        }
        int left = Math.max(12, (width - PANEL_WIDTH) / 2);
        int top = Math.max(10, (height - PANEL_HEIGHT) / 2);
        int controlsY = top + 221;
        focusedInput = -1;
        for (ChatPlatform platform : ChatPlatform.values()) {
            int y = top + 68 + platform.ordinal() * 48;
            if (inside(mouseX, mouseY, left + 108, y + 5, 245, 27)) {
                focusedInput = platform.ordinal();
                return;
            }
            if (inside(mouseX, mouseY, left + 370, y + 10, 53, 22)) {
                StreamChatMod.CONFIG.setEnabled(platform, !StreamChatMod.CONFIG.enabled(platform));
                StreamChatMod.CONFIG.save();
                return;
            }
            if (inside(mouseX, mouseY, left + 430, y + 7, 98, 28)) {
                if (StreamChatMod.CHAT.isConnected(platform)) {
                    StreamChatMod.CHAT.disconnect(platform);
                } else {
                    saveInputs();
                    StreamChatMod.CONFIG.setEnabled(platform, true);
                    StreamChatMod.CHAT.connect(platform, inputs[platform.ordinal()]);
                }
                StreamChatMod.CONFIG.save();
                return;
            }
        }
        if (inside(mouseX, mouseY, width - 96, 12, 82, 26)) {
            saveInputs();
            Minecraft.getInstance().openScreen(null);
            return;
        }
        if (inside(mouseX, mouseY, left + 18, controlsY + 16, 74, 27)) {
            StreamChatMod.CONFIG.hudEnabled = !StreamChatMod.CONFIG.hudEnabled;
        } else if (inside(mouseX, mouseY, left + 103, controlsY + 40, 97, 25)) {
            StreamChatMod.CONFIG.messageLimit = StreamChatMod.CONFIG.messageLimit >= 15
                    ? 3 : StreamChatMod.CONFIG.messageLimit + 1;
        } else if (inside(mouseX, mouseY, left + 204, controlsY + 40, 91, 25)) {
            StreamChatMod.CONFIG.fadeSeconds = StreamChatMod.CONFIG.fadeSeconds >= 120
                    ? 5 : StreamChatMod.CONFIG.fadeSeconds + 5;
        } else if (inside(mouseX, mouseY, left + 299, controlsY + 40, 97, 25)) {
            StreamChatMod.CONFIG.colorPreset = (StreamChatMod.CONFIG.colorPreset + 1) % 4;
        } else if (inside(mouseX, mouseY, left + 430, controlsY + 43, 96, 8)) {
            draggingAlpha = true;
            activeSliderLeft = left + 430;
            activeSliderWidth = 96;
            setSlider(mouseX, activeSliderLeft, activeSliderWidth, true);
        } else if (inside(mouseX, mouseY, left + 430, controlsY + 77, 96, 8)) {
            draggingHighlight = true;
            activeSliderLeft = left + 430;
            activeSliderWidth = 96;
            setSlider(mouseX, activeSliderLeft, activeSliderWidth, false);
        } else if (inside(mouseX, mouseY, left + 18, controlsY + 72, 83, 25)) {
            StreamChatMod.CONFIG.hudScale = StreamChatMod.CONFIG.hudScale >= 1.8F
                    ? 0.6F : StreamChatMod.CONFIG.hudScale + 0.1F;
        } else if (inside(mouseX, mouseY, left + 105, controlsY + 72, 82, 25)) {
            waitingForKey = true;
        } else if (inside(mouseX, mouseY, left + 194, controlsY + 103, 38, 24)) {
            adjustColor(16, -1);
        } else if (inside(mouseX, mouseY, left + 234, controlsY + 103, 38, 24)) {
            adjustColor(16, 1);
        } else if (inside(mouseX, mouseY, left + 274, controlsY + 103, 38, 24)) {
            adjustColor(8, -1);
        } else if (inside(mouseX, mouseY, left + 314, controlsY + 103, 38, 24)) {
            adjustColor(8, 1);
        } else if (inside(mouseX, mouseY, left + 354, controlsY + 103, 38, 24)) {
            adjustColor(0, -1);
        } else if (inside(mouseX, mouseY, left + 394, controlsY + 103, 38, 24)) {
            adjustColor(0, 1);
        } else if (inside(mouseX, mouseY, left + 18, controlsY + 166, 140, 35)) {
            dragging = true;
            dragOffsetX = mouseX - StreamChatMod.CONFIG.hudX;
            dragOffsetY = mouseY - StreamChatMod.CONFIG.hudY;
        }
        StreamChatMod.CONFIG.save();
    }

    private void adjustColor(int shift, int direction) {
        int color = StreamChatMod.CONFIG.customColor;
        int value = (color >>> shift) & 0xFF;
        value = Math.max(0, Math.min(255, value + direction * 16));
        int mask = 0xFF << shift;
        StreamChatMod.CONFIG.customColor = (color & ~mask) | (value << shift) | 0xFF000000;
        StreamChatMod.CONFIG.colorPreset = 3;
    }

    @Override
    public void mouseDragged(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        if (dragging && button == 0) {
            StreamChatMod.CONFIG.hudX = Math.max(0, mouseX - dragOffsetX);
            StreamChatMod.CONFIG.hudY = Math.max(0, mouseY - dragOffsetY);
        } else if (draggingAlpha && button == 0) {
            setSlider(mouseX, activeSliderLeft, activeSliderWidth, true);
        } else if (draggingHighlight && button == 0) {
            setSlider(mouseX, activeSliderLeft, activeSliderWidth, false);
        }
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {
        draggingAlpha = false;
        draggingHighlight = false;
        if (dragging) {
            dragging = false;
            StreamChatMod.CONFIG.save();
        }
    }

    @Override
    public void keyPressed(char typedChar, int keyCode) {
        if (waitingForKey) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                waitingForKey = false;
            } else {
                StreamChatMod.CONFIG.openSettingsKey = keyCode;
                waitingForKey = false;
                StreamChatMod.CONFIG.save();
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            saveInputs();
            Minecraft.getInstance().openScreen(null);
        } else if (focusedInput >= 0) {
            if (keyCode == Keyboard.KEY_BACK) {
                String value = inputs[focusedInput];
                if (!value.isEmpty()) {
                    inputs[focusedInput] = value.substring(0, value.length() - 1);
                }
            } else if (typedChar >= 0x20 && typedChar != 0x7F && inputs[focusedInput].length() < 180) {
                inputs[focusedInput] += typedChar;
            }
        }
    }
}
