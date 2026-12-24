package dev.streamchat.gui;

import dev.streamchat.StreamChatMod;
import dev.streamchat.chat.ChatPlatform;
import dev.streamchat.config.StreamChatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.TextRenderer;
import org.lwjgl.input.Keyboard;

import java.awt.Color;
import java.awt.datatransfer.DataFlavor;
import java.awt.Toolkit;
import java.io.IOException;
import java.awt.datatransfer.UnsupportedFlavorException;

public final class StreamChatScreen extends Screen {
    private static final int PANEL_WIDTH = 640;
    private static final int PANEL_HEIGHT = 440;
    private static final String[] TABS = {"ПЛАТФОРМЫ", "ВНЕШНИЙ ВИД И ЦВЕТ", "ТЕКСТ И РАЗМЕРЫ"};
    private final String[] inputs = new String[ChatPlatform.values().length];
    private int focusedInput = -1;
    private boolean focusedHex;
    private String hexInput = "";
    private boolean waitingForKey;
    private int selectedTab;
    private boolean editingNeon = true;
    private boolean draggingAlpha;
    private boolean draggingHighlight;
    private boolean draggingPicker;
    private boolean draggingHue;
    private boolean draggingPreview;
    private int activeSlider;
    private int dragOffsetX;
    private int dragOffsetY;
    private int previewX = -1;
    private int previewY = -1;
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
        drawPanel(left, top, accent);
        drawTabs(left, top, accent);
        if (selectedTab == 0) {
            drawPlatforms(left, top, accent);
        } else if (selectedTab == 1) {
            drawAppearance(left, top, accent);
        } else {
            drawTextSettings(left, top, accent);
        }
        drawPreview(left, top, accent);
        drawButton(width - 96, 12, 82, 26, "ГОТОВО", accent, accent);
    }

    private void drawPanel(int left, int top, int accent) {
        GlassRenderer.drawGlow(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14, accent);
        GlassRenderer.drawRoundedRect(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14, 0xE50B111B);
        GlassRenderer.drawRoundedRect(left + 1, top + 1, PANEL_WIDTH - 2, 48, 13,
                GlassRenderer.withAlpha(accent, 27));
        GlassRenderer.drawRoundedRect(left + 2, top + 2, PANEL_WIDTH - 4, PANEL_HEIGHT - 4, 12,
                GlassRenderer.withAlpha(StreamChatMod.CONFIG.backgroundColor(), 35));
        GlassRenderer.drawRoundedOutline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14,
                GlassRenderer.withAlpha(accent, 190), 1.0F);
        GlassRenderer.drawRoundedRect(left + 14, top + 47, PANEL_WIDTH - 28, 1, 1, 0x28FFFFFF);
        textRenderer.drawWithShadow("STREAMCHAT", left + 18, top + 10, 0xFFFFFFFF);
        textRenderer.drawWithShadow("LIQUID GLASS  /  NEON", left + 18, top + 27, accent);
    }

    private void drawTabs(int left, int top, int accent) {
        int tabWidth = 196;
        for (int index = 0; index < TABS.length; index++) {
            int x = left + 16 + index * 202;
            boolean selected = selectedTab == index;
            drawButton(x, top + 54, tabWidth, 27, TABS[index],
                    selected ? GlassRenderer.withAlpha(accent, 130) : 0xFF182331, accent);
        }
    }

    private void drawPlatforms(int left, int top, int accent) {
        textRenderer.drawWithShadow("ПЛАТФОРМА", left + 20, top + 91, 0xFFB6C6D9);
        textRenderer.drawWithShadow("КАНАЛ / ССЫЛКА", left + 130, top + 91, 0xFFB6C6D9);
        textRenderer.drawWithShadow("HUD", left + 435, top + 91, 0xFFB6C6D9);
        textRenderer.drawWithShadow("СОЕДИНЕНИЕ", left + 500, top + 91, 0xFFB6C6D9);
        for (ChatPlatform platform : ChatPlatform.values()) {
            int y = top + 101 + platform.ordinal() * 76;
            boolean enabled = StreamChatMod.CONFIG.enabled(platform);
            boolean connected = StreamChatMod.CHAT.isConnected(platform);
            GlassRenderer.drawRoundedRect(left + 12, y, PANEL_WIDTH - 24, 67, 9,
                    enabled ? GlassRenderer.withAlpha(platform.color, 18) : 0x38131B27);
            if (enabled) {
                GlassRenderer.drawRoundedOutline(left + 12, y, PANEL_WIDTH - 24, 67, 9,
                        GlassRenderer.withAlpha(platform.color, 92), 1.0F);
                if (platform == ChatPlatform.TIKTOK) {
                    GlassRenderer.drawRoundedRect(left + 15, y + 9, 2, 47, 1, platform.secondaryColor);
                }
            }
            textRenderer.drawWithShadow(platform.badge, left + 22, y + 14, platform.color);
            textRenderer.drawWithShadow(platform.name(), left + 22, y + 29, 0xFFE3EAF5);
            int fieldX = left + 126;
            boolean focused = focusedInput == platform.ordinal();
            drawField(fieldX, y + 9, 286, 28, focused, accent);
            String value = inputs[platform.ordinal()];
            if (value.isEmpty()) {
                textRenderer.drawWithShadow("Вставьте ссылку или ник...", fieldX + 9, y + 19, 0xFF8997A9);
            } else {
                String shown = value.length() > 42 ? value.substring(value.length() - 42) : value;
                textRenderer.drawWithShadow(shown + (focused ? "_" : ""), fieldX + 9, y + 19, 0xFFEAF2FC);
            }
            drawToggle(left + 435, y + 22, enabled, platform.color);
            drawButton(left + 500, y + 18, 124, 31,
                    connected ? "ОТКЛЮЧИТЬ" : "ПОДКЛЮЧИТЬ",
                    connected ? 0xFF293443 : platform.color, connected ? 0xFF8997A9 : platform.secondaryColor);
            textRenderer.drawWithShadow(StreamChatMod.CHAT.status(platform), fieldX + 4, y + 45, 0xFF9EADBF);
        }
    }

    private void drawAppearance(int left, int top, int accent) {
        int y = top + 96;
        drawSectionTitle(left + 20, y, "ЦВЕТ НАСТРОЙКИ", accent);
        drawButton(left + 20, y + 19, 98, 26, "ПОДЛОЖКА",
                editingNeon ? 0xFF182331 : accent, accent);
        drawButton(left + 124, y + 19, 98, 26, "НЕОН",
                editingNeon ? accent : 0xFF182331, accent);
        textRenderer.drawWithShadow("HEX", left + 238, y + 25, 0xFFB6C6D9);
        drawField(left + 272, y + 19, 122, 26, focusedHex, accent);
        String currentHex = focusedHex && !hexInput.isEmpty()
                ? hexInput : hex(colorBeingEdited());
        textRenderer.drawWithShadow(currentHex + (focusedHex ? "_" : ""),
                left + 281, y + 28, 0xFFEAF2FC);

        drawColorSquare(left + 20, y + 56, 160, 94, accent);
        drawHueSlider(left + 20, y + 157, 160, 10);
        textRenderer.drawWithShadow("ПРЕСЕТЫ", left + 210, y + 59, 0xFFB6C6D9);
        for (int index = 0; index < StreamChatConfig.colorPresetCount(); index++) {
            int column = index % 3;
            int row = index / 3;
            int x = left + 208 + column * 137;
            int presetY = y + 75 + row * 37;
            drawPreset(x, presetY, index, accent);
        }

        drawLabeledSlider(left + 20, y + 183, 270, 100, StreamChatMod.CONFIG.backgroundAlpha,
                "ПРОЗРАЧНОСТЬ ПОДЛОЖКИ", "%", 1, accent);
        drawLabeledSlider(left + 326, y + 183, 270, 100, StreamChatMod.CONFIG.highlight,
                "ИНТЕНСИВНОСТЬ НЕОНА", "%", 2, accent);
        drawLabeledSlider(left + 20, y + 232, 270, 20, StreamChatMod.CONFIG.cornerRadius,
                "СКРУГЛЕНИЕ УГЛОВ", "px", 7, accent);
        int selectedColor = colorBeingEdited();
        GlassRenderer.drawRoundedRect(left + 400, y + 228, 185, 31, 8, selectedColor);
        GlassRenderer.drawRoundedOutline(left + 400, y + 228, 185, 31, 8,
                GlassRenderer.withAlpha(accent, 180), 1.0F);
        textRenderer.drawWithShadow((editingNeon ? "НЕОНОВАЯ ОБВОДКА " : "ПОДЛОЖКА ") + hex(selectedColor),
                left + 411, y + 239, 0xFFF4F8FC);
    }

    private void drawTextSettings(int left, int top, int accent) {
        int y = top + 97;
        drawSectionTitle(left + 20, y, "СТИЛЬ ТЕКСТА", accent);
        drawButton(left + 20, y + 18, 190, 31,
                StreamChatMod.CONFIG.customFont ? "ГЛАДКИЙ ШРИФТ  ✓" : "ВАНИЛЬНЫЙ ШРИФТ  ✓",
                0xFF1B2938, accent);
        drawButton(left + 218, y + 18, 190, 31,
                StreamChatMod.CONFIG.customFont ? "ВАНИЛЬНЫЙ ШРИФТ" : "ГЛАДКИЙ ШРИФТ",
                0xFF1B2938, accent);
        drawButton(left + 420, y + 18, 93, 31,
                "НИК " + (StreamChatMod.CONFIG.usernameBold ? "BOLD" : "OFF"),
                StreamChatMod.CONFIG.usernameBold ? accent : 0xFF1B2938, accent);
        drawButton(left + 519, y + 18, 105, 31,
                "ТЕКСТ " + (StreamChatMod.CONFIG.messageBold ? "BOLD" : "OFF"),
                StreamChatMod.CONFIG.messageBold ? accent : 0xFF1B2938, accent);

        drawSectionTitle(left + 20, y + 65, "ГЕОМЕТРИЯ HUD", accent);
        drawLabeledSlider(left + 20, y + 88, 275, 50, Math.round(StreamChatMod.CONFIG.hudScale * 100),
                "МАСШТАБ ШРИФТА", "%", 3, accent);
        drawLabeledSlider(left + 326, y + 88, 275, 150, StreamChatMod.CONFIG.hudWidth,
                "ШИРИНА ОКНА", "px", 4, accent);
        drawLabeledSlider(left + 20, y + 139, 275, 3, StreamChatMod.CONFIG.messageLimit,
                "ЛИМИТ СООБЩЕНИЙ", "", 5, accent);
        drawLabeledSlider(left + 326, y + 139, 275, 0, StreamChatMod.CONFIG.lineSpacing,
                "ИНТЕРВАЛ СТРОК", "px", 6, accent);
        drawButton(left + 20, y + 192, 120, 27,
                StreamChatMod.CONFIG.hudEnabled ? "HUD ВКЛЮЧЕН" : "HUD ВЫКЛЮЧЕН",
                StreamChatMod.CONFIG.hudEnabled ? accent : 0xFF1B2938, accent);
        drawButton(left + 148, y + 192, 266, 27,
                waitingForKey ? "НАЖМИТЕ КЛАВИШУ..." :
                        "КЛАВИША НАСТРОЕК: " + Keyboard.getKeyName(StreamChatMod.CONFIG.openSettingsKey),
                waitingForKey ? accent : 0xFF1B2938, accent);
        drawButton(left + 422, y + 192, 202, 27, "СБРОСИТЬ ПОЗИЦИЮ HUD", 0xFF1B2938, accent);
    }

    private void drawPreview(int left, int top, int accent) {
        textRenderer.drawWithShadow("ПРЕДПРОСМОТР — ПЕРЕТАЩИТЕ ДЛЯ ПОЗИЦИИ HUD",
                left + 20, top + 373, 0xFF8997A9);
        int x = previewX < 0 ? left + 20 : previewX;
        int y = previewY < 0 ? top + 388 : previewY;
        int previewWidth = Math.max(170, Math.min(360, Math.round(StreamChatMod.CONFIG.hudWidth * 0.55F)));
        int previewHeight = 43;
        int radius = StreamChatMod.CONFIG.cornerRadius;
        GlassRenderer.drawGlow(x, y, previewWidth, previewHeight, radius,
                GlassRenderer.withAlpha(accent, Math.max(30, StreamChatMod.CONFIG.highlight * 2)));
        int bg = StreamChatMod.CONFIG.backgroundColor();
        GlassRenderer.drawRoundedRect(x, y, previewWidth, previewHeight, radius,
                GlassRenderer.withAlpha(bg, StreamChatMod.CONFIG.backgroundAlpha * 255 / 100));
        GlassRenderer.drawRoundedRect(x + 2, y + 2, previewWidth - 4, 17,
                Math.max(0, radius - 1), GlassRenderer.withAlpha(accent, 45));
        GlassRenderer.drawRoundedOutline(x, y, previewWidth, previewHeight, radius,
                GlassRenderer.withAlpha(accent, 210), 1.0F);
        drawPreviewText("STREAMCHAT  •  [TT] Пример сообщения",
                x + 8, y + 7, 0xFFF1F7FF, StreamChatMod.CONFIG.usernameBold);
        drawPreviewText("Гладкий шрифт / кириллица 123",
                x + 8, y + 23, 0xFFDCE7F4, StreamChatMod.CONFIG.messageBold);
    }

    private void drawPreviewText(String text, int x, int y, int color, boolean bold) {
        if (StreamChatMod.CONFIG.customFont) {
            SmoothTextRenderer.draw(text, x, y, color, bold);
        } else {
            textRenderer.drawWithShadow((bold ? "\u00a7l" : "") + text, x, y, color);
        }
    }

    private void drawColorSquare(int x, int y, int pickerWidth, int pickerHeight, int accent) {
        float[] hsv = Color.RGBtoHSB((colorBeingEdited() >>> 16) & 0xFF,
                (colorBeingEdited() >>> 8) & 0xFF, colorBeingEdited() & 0xFF, null);
        int columns = 24;
        int rows = 14;
        float cellWidth = (float) pickerWidth / columns;
        float cellHeight = (float) pickerHeight / rows;
        for (int row = 0; row < rows; row++) {
            float value = 1.0F - (float) row / (rows - 1);
            for (int column = 0; column < columns; column++) {
                float saturation = (float) column / (columns - 1);
                int rgb = Color.HSBtoRGB(hsv[0], saturation, value);
                GlassRenderer.drawRoundedRect(x + column * cellWidth, y + row * cellHeight,
                        cellWidth + 0.5F, cellHeight + 0.5F, 0, 0xFF000000 | (rgb & 0xFFFFFF));
            }
        }
        int markerX = x + Math.round(hsv[1] * (pickerWidth - 1));
        int markerY = y + Math.round((1.0F - hsv[2]) * (pickerHeight - 1));
        GlassRenderer.drawRoundedOutline(markerX - 4, markerY - 4, 8, 8, 4, 0xFFFFFFFF, 1.5F);
        GlassRenderer.drawRoundedOutline(x, y, pickerWidth, pickerHeight, 5,
                GlassRenderer.withAlpha(accent, 190), 1.0F);
    }

    private void drawHueSlider(int x, int y, int sliderWidth, int sliderHeight) {
        GlassRenderer.drawHueSpectrum(x, y, sliderWidth, sliderHeight, 36);
        float[] hsv = Color.RGBtoHSB((colorBeingEdited() >>> 16) & 0xFF,
                (colorBeingEdited() >>> 8) & 0xFF, colorBeingEdited() & 0xFF, null);
        int markerX = x + Math.round(hsv[0] * sliderWidth);
        GlassRenderer.drawRoundedOutline(markerX - 3, y - 2, 6, sliderHeight + 4, 3, 0xFFFFFFFF, 1.5F);
    }

    private void drawPreset(int x, int y, int index, int accent) {
        GlassRenderer.drawRoundedRect(x, y, 128, 30, 7, StreamChatConfig.colorPresetBackground(index));
        GlassRenderer.drawRoundedRect(x + 4, y + 4, 7, 22, 3, StreamChatConfig.colorPresetAccent(index));
        GlassRenderer.drawRoundedOutline(x, y, 128, 30, 7,
                GlassRenderer.withAlpha(accent, 105), 1.0F);
        textRenderer.drawWithShadow(StreamChatConfig.colorPresetName(index), x + 16, y + 11, 0xFFEAF2FC);
    }

    private void drawLabeledSlider(int x, int y, int sliderWidth, int min, int value,
                                   String label, String suffix, int slider, int accent) {
        textRenderer.drawWithShadow(label, x, y, 0xFFB6C6D9);
        String display = value + suffix;
        textRenderer.drawWithShadow(display, x + sliderWidth - textRenderer.getWidth(display), y, 0xFFEAF2FC);
        drawSlider(x, y + 19, sliderWidth, value, min, sliderMaximum(slider), slider, accent);
    }

    private int sliderMaximum(int slider) {
        switch (slider) {
            case 1:
            case 2: return 100;
            case 3: return 250;
            case 4: return 600;
            case 5: return 25;
            case 6: return 10;
            case 7: return 20;
            default: return 100;
        }
    }

    private void drawSlider(int x, int y, int sliderWidth, int value, int min, int max,
                            int slider, int accent) {
        GlassRenderer.drawRoundedRect(x, y, sliderWidth, 7, 4, 0xFF263342);
        float progress = (float) (value - min) / (max - min);
        int fillWidth = Math.round(sliderWidth * progress);
        if (fillWidth > 0) {
            GlassRenderer.drawRoundedRect(x, y, fillWidth, 7, 4, accent);
        }
        int knobX = x + fillWidth;
        GlassRenderer.drawGlow(knobX - 5, y - 4, 10, 15, 5, accent);
        GlassRenderer.drawRoundedRect(knobX - 3, y - 2, 6, 11, 3, 0xFFF4F8FC);
        if (activeSlider == slider || inside(mouseX, mouseY, x, y - 4, sliderWidth, 15)) {
            String valueText = Integer.toString(value);
            textRenderer.drawWithShadow(valueText, knobX - textRenderer.getWidth(valueText) / 2, y - 15, 0xFFFFFFFF);
        }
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
            GlassRenderer.drawRoundedOutline(x, y, fieldWidth, fieldHeight, 7, 0x503F5268, 1.0F);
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
        GlassRenderer.drawRoundedRect(x, y, buttonWidth, buttonHeight,
                Math.min(9, buttonHeight / 2.0F), GlassRenderer.withAlpha(fillColor, hovered ? 245 : 220));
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

    private int colorBeingEdited() {
        return editingNeon ? StreamChatMod.CONFIG.neonColor : StreamChatMod.CONFIG.customColor;
    }

    private void setEditedColor(int color) {
        if (editingNeon) {
            StreamChatMod.CONFIG.setCustomNeon(color);
        } else {
            StreamChatMod.CONFIG.setCustomBackground(color);
        }
        hexInput = hex(color);
    }

    private void setPickerColor(int mouseX, int mouseY, int x, int y, int pickerWidth, int pickerHeight) {
        int current = colorBeingEdited();
        float[] hsv = Color.RGBtoHSB((current >>> 16) & 0xFF, (current >>> 8) & 0xFF,
                current & 0xFF, null);
        hsv[1] = clampFloat((float) (mouseX - x) / pickerWidth, 0.0F, 1.0F);
        hsv[2] = 1.0F - clampFloat((float) (mouseY - y) / pickerHeight, 0.0F, 1.0F);
        setEditedColor(Color.HSBtoRGB(hsv[0], hsv[1], hsv[2]));
    }

    private void setHue(int mouseX, int x, int sliderWidth) {
        int current = colorBeingEdited();
        float[] hsv = Color.RGBtoHSB((current >>> 16) & 0xFF, (current >>> 8) & 0xFF,
                current & 0xFF, null);
        hsv[0] = clampFloat((float) (mouseX - x) / sliderWidth, 0.0F, 1.0F);
        setEditedColor(Color.HSBtoRGB(hsv[0], hsv[1], hsv[2]));
    }

    private int sliderValue(int mouseX, int left, int sliderWidth, int min, int max, int step) {
        float fraction = clampFloat((float) (mouseX - left) / sliderWidth, 0.0F, 1.0F);
        int raw = Math.round(min + fraction * (max - min));
        return Math.max(min, Math.min(max, min + Math.round((float) (raw - min) / step) * step));
    }

    private void updateSlider(int mouseX, int left, int sliderWidth) {
        StreamChatConfig config = StreamChatMod.CONFIG;
        switch (activeSlider) {
            case 1: config.backgroundAlpha = sliderValue(mouseX, left, sliderWidth, 0, 100, 1); break;
            case 2: config.highlight = sliderValue(mouseX, left, sliderWidth, 0, 100, 1); break;
            case 3: config.hudScale = sliderValue(mouseX, left, sliderWidth, 50, 250, 5) / 100.0F; break;
            case 4: config.hudWidth = sliderValue(mouseX, left, sliderWidth, 150, 600, 5); break;
            case 5: config.messageLimit = sliderValue(mouseX, left, sliderWidth, 3, 25, 1); break;
            case 6: config.lineSpacing = sliderValue(mouseX, left, sliderWidth, 0, 10, 1); break;
            case 7: config.cornerRadius = sliderValue(mouseX, left, sliderWidth, 0, 20, 1); break;
            default: return;
        }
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

    private static float clampFloat(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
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
        focusedInput = -1;
        focusedHex = false;

        if (inside(mouseX, mouseY, width - 96, 12, 82, 26)) {
            saveInputs();
            Minecraft.getInstance().openScreen(null);
            return;
        }
        int previewX = this.previewX < 0 ? left + 20 : this.previewX;
        int previewY = this.previewY < 0 ? top + 388 : this.previewY;
        int previewWidth = Math.max(170, Math.min(360, Math.round(StreamChatMod.CONFIG.hudWidth * 0.55F)));
        if (inside(mouseX, mouseY, previewX, previewY, previewWidth, 43)) {
            this.previewX = previewX;
            this.previewY = previewY;
            dragOffsetX = mouseX - previewX;
            dragOffsetY = mouseY - previewY;
            draggingPreview = true;
            return;
        }
        for (int index = 0; index < TABS.length; index++) {
            if (inside(mouseX, mouseY, left + 16 + index * 202, top + 54, 196, 27)) {
                selectedTab = index;
                return;
            }
        }

        if (selectedTab == 0) {
            clickPlatforms(mouseX, mouseY, left, top);
        } else if (selectedTab == 1) {
            clickAppearance(mouseX, mouseY, left, top);
        } else {
            clickTextSettings(mouseX, mouseY, left, top);
        }
        StreamChatMod.CONFIG.save();
    }

    private void clickPlatforms(int mouseX, int mouseY, int left, int top) {
        for (ChatPlatform platform : ChatPlatform.values()) {
            int y = top + 101 + platform.ordinal() * 76;
            if (inside(mouseX, mouseY, left + 126, y + 9, 286, 28)) {
                focusedInput = platform.ordinal();
                return;
            }
            if (inside(mouseX, mouseY, left + 435, y + 22, 53, 22)) {
                StreamChatMod.CONFIG.setEnabled(platform, !StreamChatMod.CONFIG.enabled(platform));
                return;
            }
            if (inside(mouseX, mouseY, left + 500, y + 18, 124, 31)) {
                if (StreamChatMod.CHAT.isConnected(platform)) {
                    StreamChatMod.CHAT.disconnect(platform);
                } else {
                    saveInputs();
                    StreamChatMod.CONFIG.setEnabled(platform, true);
                    StreamChatMod.CHAT.connect(platform, inputs[platform.ordinal()]);
                }
                return;
            }
        }
    }

    private void clickAppearance(int mouseX, int mouseY, int left, int top) {
        int y = top + 96;
        if (inside(mouseX, mouseY, left + 20, y + 19, 98, 26)) {
            editingNeon = false;
        } else if (inside(mouseX, mouseY, left + 124, y + 19, 98, 26)) {
            editingNeon = true;
        } else if (inside(mouseX, mouseY, left + 272, y + 19, 122, 26)) {
            focusedHex = true;
            hexInput = hex(colorBeingEdited());
        } else if (inside(mouseX, mouseY, left + 20, y + 56, 160, 94)) {
            draggingPicker = true;
            setPickerColor(mouseX, mouseY, left + 20, y + 56, 160, 94);
        } else if (inside(mouseX, mouseY, left + 20, y + 157, 160, 10)) {
            draggingHue = true;
            setHue(mouseX, left + 20, 160);
        } else {
            boolean presetClicked = false;
            for (int index = 0; index < StreamChatConfig.colorPresetCount(); index++) {
                int x = left + 208 + (index % 3) * 137;
                int presetY = y + 75 + (index / 3) * 37;
                if (inside(mouseX, mouseY, x, presetY, 128, 30)) {
                    StreamChatMod.CONFIG.selectColorPreset(index);
                    editingNeon = true;
                    presetClicked = true;
                    break;
                }
            }
            if (presetClicked) {
                return;
            }
            if (inside(mouseX, mouseY, left + 20, y + 202, 270, 7)) {
                activeSlider = 1;
                draggingAlpha = true;
                updateSlider(mouseX, left + 20, 270);
            } else if (inside(mouseX, mouseY, left + 326, y + 202, 270, 7)) {
                activeSlider = 2;
                draggingHighlight = true;
                updateSlider(mouseX, left + 326, 270);
            } else if (inside(mouseX, mouseY, left + 20, y + 251, 270, 7)) {
                activeSlider = 7;
                updateSlider(mouseX, left + 20, 270);
            }
        }
    }

    private void clickTextSettings(int mouseX, int mouseY, int left, int top) {
        int y = top + 97;
        if (inside(mouseX, mouseY, left + 20, y + 18, 190, 31)) {
            StreamChatMod.CONFIG.customFont = false;
        } else if (inside(mouseX, mouseY, left + 218, y + 18, 190, 31)) {
            StreamChatMod.CONFIG.customFont = true;
        } else if (inside(mouseX, mouseY, left + 420, y + 18, 93, 31)) {
            StreamChatMod.CONFIG.usernameBold = !StreamChatMod.CONFIG.usernameBold;
        } else if (inside(mouseX, mouseY, left + 519, y + 18, 105, 31)) {
            StreamChatMod.CONFIG.messageBold = !StreamChatMod.CONFIG.messageBold;
        } else if (inside(mouseX, mouseY, left + 20, y + 107, 275, 7)) {
            activeSlider = 3;
            updateSlider(mouseX, left + 20, 275);
        } else if (inside(mouseX, mouseY, left + 326, y + 107, 275, 7)) {
            activeSlider = 4;
            updateSlider(mouseX, left + 326, 275);
        } else if (inside(mouseX, mouseY, left + 20, y + 158, 275, 7)) {
            activeSlider = 5;
            updateSlider(mouseX, left + 20, 275);
        } else if (inside(mouseX, mouseY, left + 326, y + 158, 275, 7)) {
            activeSlider = 6;
            updateSlider(mouseX, left + 326, 275);
        } else if (inside(mouseX, mouseY, left + 20, y + 192, 120, 27)) {
            StreamChatMod.CONFIG.hudEnabled = !StreamChatMod.CONFIG.hudEnabled;
        } else if (inside(mouseX, mouseY, left + 148, y + 192, 266, 27)) {
            waitingForKey = true;
        } else if (inside(mouseX, mouseY, left + 422, y + 192, 202, 27)) {
            StreamChatMod.CONFIG.hudX = 12;
            StreamChatMod.CONFIG.hudY = 40;
        }
    }

    @Override
    public void mouseDragged(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        if (button != 0) {
            return;
        }
        int left = Math.max(12, (width - PANEL_WIDTH) / 2);
        int top = Math.max(10, (height - PANEL_HEIGHT) / 2);
        if (draggingPicker) {
            setPickerColor(mouseX, mouseY, left + 20, top + 152, 160, 94);
        } else if (draggingHue) {
            setHue(mouseX, left + 20, 160);
        } else if (draggingAlpha) {
            updateSlider(mouseX, left + 20, 270);
        } else if (draggingHighlight) {
            updateSlider(mouseX, left + 326, 270);
        } else if (activeSlider == 3 || activeSlider == 5 || activeSlider == 6) {
            updateSlider(mouseX, left + 20, 275);
        } else if (activeSlider == 4) {
            updateSlider(mouseX, left + 326, 275);
        } else if (activeSlider == 7) {
            updateSlider(mouseX, left + 20, 270);
        } else if (draggingPreview) {
            previewX = Math.max(0, mouseX - dragOffsetX);
            previewY = Math.max(0, mouseY - dragOffsetY);
            StreamChatMod.CONFIG.hudX = previewX;
            StreamChatMod.CONFIG.hudY = previewY;
        }
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {
        draggingAlpha = false;
        draggingHighlight = false;
        draggingPicker = false;
        draggingHue = false;
        draggingPreview = false;
        activeSlider = 0;
        StreamChatMod.CONFIG.save();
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
            return;
        }
        if (focusedHex) {
            if ((keyCode == Keyboard.KEY_V) &&
                    (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
                pasteHex();
            } else if (keyCode == Keyboard.KEY_BACK) {
                if (!hexInput.isEmpty()) {
                    hexInput = hexInput.substring(0, hexInput.length() - 1);
                }
            } else if (typedChar == '#' && hexInput.isEmpty()) {
                hexInput = "#";
            } else if (isHexDigit(typedChar) && hexInput.replace("#", "").length() < 6) {
                hexInput += Character.toUpperCase(typedChar);
            }
            applyHexInput();
        } else if (focusedInput >= 0) {
            if ((keyCode == Keyboard.KEY_V) &&
                    (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
                pasteChannel();
            } else if (keyCode == Keyboard.KEY_BACK) {
                String value = inputs[focusedInput];
                if (!value.isEmpty()) {
                    inputs[focusedInput] = value.substring(0, value.length() - 1);
                }
            } else if (typedChar >= 0x20 && typedChar != 0x7F && inputs[focusedInput].length() < 180) {
                inputs[focusedInput] += typedChar;
            }
        }
    }

    private void applyHexInput() {
        String value = hexInput.startsWith("#") ? hexInput.substring(1) : hexInput;
        if (value.length() == 6) {
            try {
                setEditedColor(Integer.parseInt(value, 16));
                StreamChatMod.CONFIG.save();
            } catch (NumberFormatException exception) {
                StreamChatMod.LOGGER.warn("Invalid StreamChat HEX color: {}", hexInput);
            }
        }
    }

    private void pasteHex() {
        String pasted = clipboardText();
        if (pasted == null) {
            return;
        }
        String value = pasted.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.matches("(?i)[0-9a-f]{6}")) {
            hexInput = "#" + value.toUpperCase();
            applyHexInput();
        }
    }

    private void pasteChannel() {
        String pasted = clipboardText();
        if (pasted != null && !pasted.isEmpty()) {
            inputs[focusedInput] = (inputs[focusedInput] + pasted).substring(0,
                    Math.min(180, inputs[focusedInput].length() + pasted.length()));
        }
    }

    private String clipboardText() {
        try {
            Object value = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            return value instanceof String ? (String) value : null;
        } catch (UnsupportedFlavorException | IOException | IllegalStateException exception) {
            StreamChatMod.LOGGER.error("Unable to read text from the clipboard", exception);
            return null;
        }
    }

    private static boolean isHexDigit(char character) {
        return character >= '0' && character <= '9'
                || character >= 'a' && character <= 'f'
                || character >= 'A' && character <= 'F';
    }
}
