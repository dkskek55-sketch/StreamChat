package dev.streamchat.gui;

import dev.streamchat.StreamChatMod;
import dev.streamchat.chat.ChannelParser;
import dev.streamchat.chat.ChatPlatform;
import dev.streamchat.hud.StreamChatHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;

import java.awt.Color;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;

public final class StreamChatScreen extends Screen {
    private static final int PANEL_WIDTH = 540;
    private static final int PANEL_HEIGHT = 470;
    private static final int MAX_CHANNEL_LENGTH = 256;
    private static final int PLATFORM_FIELD_X = 112;
    private static final int PLATFORM_FIELD_WIDTH = 186;
    private static final int PLATFORM_PASTE_X = 302;
    private static final int PLATFORM_PASTE_WIDTH = 60;
    private static final int PLATFORM_TOGGLE_X = 365;
    private static final int PLATFORM_CONNECT_X = 425;
    private static final String[] PRESETS = {
            "ЧЕРНЫЙ НЕОН", "ТЕМНО-СИНИЙ", "КИБЕР-ФИОЛЕТ", "РУБИН",
            "ИЗУМРУД", "ПРОЗРАЧНОЕ СТЕКЛО", "СВОЙ"
    };
    private static final int[] PRESET_BACKGROUNDS = {
            0xFF080B12, 0xFF071A35, 0xFF170B29, 0xFF3A080D,
            0xFF06251D, 0xFF14232D, 0xFF080B12
    };
    private static final int[] PRESET_ACCENTS = {
            0xFF00F2EA, 0xFF628CFF, 0xFFCE55FF, 0xFFFF3B55,
            0xFF35E6A1, 0xFF8DEBFF, 0xFF00F2EA
    };

    private enum Slider {
        ALPHA, HIGHLIGHT, WIDTH, MESSAGES, SPACING, FONT_SIZE, RADIUS, HUD_SCALE, FADE
    }

    private final String[] inputs = new String[ChatPlatform.values().length];
    private int focusedInput = -1;
    private int activeTab;
    private boolean hexFocused;
    private boolean waitingForKey;
    private boolean draggingPreview;
    private boolean draggingHue;
    private boolean draggingSquare;
    private Slider draggingSlider;
    private int sliderLeft;
    private int sliderWidth;
    private int lastDragX;
    private int lastDragY;
    private int mouseX;
    private int mouseY;
    private boolean editingAccent;
    private String hexInput = "";
    private float hue;
    private float saturation;
    private float brightness;

    public StreamChatScreen() {
        for (ChatPlatform platform : ChatPlatform.values()) {
            String channel = StreamChatMod.CONFIG.channel(platform);
            inputs[platform.ordinal()] = channel.length() > MAX_CHANNEL_LENGTH
                    ? channel.substring(0, MAX_CHANNEL_LENGTH) : channel;
        }
        syncColorToHsv();
        syncHex();
    }

    private static int neonAccent() {
        if (!StreamChatMod.CONFIG.chromaNeon) {
            return StreamChatMod.CONFIG.accentColor();
        }
        float hue = (System.currentTimeMillis() % 6000L) / 6000.0F;
        return Color.HSBtoRGB(hue, 0.86F, 1.0F) | 0xFF000000;
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        fill(0, 0, width, height, 0xA5090D16);
        int left = Math.max(12, (width - PANEL_WIDTH) / 2);
        int top = Math.max(10, (height - PANEL_HEIGHT) / 2);
        int accent = neonAccent();

        GlassRenderer.drawGlow(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14, accent);
        GlassRenderer.drawRoundedRect(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14, 0xE50B111B);
        GlassRenderer.drawRoundedRect(left + 1, top + 1, PANEL_WIDTH - 2, 67, 13,
                GlassRenderer.withAlpha(accent, 27));
        GlassRenderer.drawRoundedRect(left + 2, top + 2, PANEL_WIDTH - 4, PANEL_HEIGHT - 4, 12,
                GlassRenderer.withAlpha(StreamChatMod.CONFIG.backgroundColor(), 35));
        GlassRenderer.drawRoundedOutline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 14,
                GlassRenderer.withAlpha(accent, 190), 1.0F);
        textRenderer.drawWithShadow("STREAMCHAT", left + 18, top + 14, 0xFFFFFFFF);
        textRenderer.drawWithShadow("LIQUID GLASS  /  NEON", left + 18, top + 33, accent);

        drawTabs(left, top, accent);
        if (activeTab == 0) {
            drawPlatforms(left, top, accent);
        } else if (activeTab == 1) {
            drawAppearance(left, top, accent);
        } else {
            drawTextSettings(left, top, accent);
        }
        drawPreview(left + 18, top + 382, accent);
        drawButton(width - 96, 12, 82, 26, "ГОТОВО", accent, accent);
    }

    private void drawTabs(int left, int top, int accent) {
        String[] labels = {"ПЛАТФОРМЫ", "ВНЕШНИЙ ВИД И ЦВЕТ", "ТЕКСТ И РАЗМЕРЫ"};
        int[] widths = {139, 195, 176};
        int x = left + 14;
        for (int index = 0; index < labels.length; index++) {
            drawButton(x, top + 72, widths[index], 25, labels[index],
                    activeTab == index ? accent : 0xFF202B39, accent);
            x += widths[index] + 4;
        }
    }

    private void drawPlatforms(int left, int top, int accent) {
        textRenderer.drawWithShadow("Включите источники и укажите канал, ник или ссылку.",
                left + 18, top + 108, 0xFFB6C6D9);
        for (ChatPlatform platform : ChatPlatform.values()) {
            int y = top + 128 + platform.ordinal() * 64;
            boolean enabled = StreamChatMod.CONFIG.enabled(platform);
            boolean connected = StreamChatMod.CHAT.isConnected(platform);
            GlassRenderer.drawRoundedRect(left + 12, y, PANEL_WIDTH - 24, 55, 9,
                    enabled ? GlassRenderer.withAlpha(platform.color, 18) : 0x38131B27);
            if (enabled) {
                GlassRenderer.drawRoundedOutline(left + 12, y, PANEL_WIDTH - 24, 55, 9,
                        GlassRenderer.withAlpha(platform.color, 92), 1.0F);
            }
            textRenderer.drawWithShadow(platform.badge, left + 22, y + 10, platform.color);
            textRenderer.drawWithShadow(platform.name(), left + 22, y + 25, 0xFFE3EAF5);
            int fieldX = left + PLATFORM_FIELD_X;
            boolean focused = focusedInput == platform.ordinal();
            drawField(fieldX, y + 8, PLATFORM_FIELD_WIDTH, 27, focused, accent);
            String value = inputs[platform.ordinal()];
            String shown = value.isEmpty() ? "Канал / ссылка..." :
                    textRenderer.trim(value, focused ? 164 : 170);
            textRenderer.drawWithShadow(shown + (focused ? "_" : ""),
                    fieldX + 8, y + 17, value.isEmpty() ? 0xFF8997A9 : 0xFFEAF2FC);
            drawButton(left + PLATFORM_PASTE_X, y + 8, PLATFORM_PASTE_WIDTH, 27,
                    "ВСТАВИТЬ", 0xFF202B39, accent);
            drawToggle(left + PLATFORM_TOGGLE_X, y + 12, enabled, platform.color);
            drawButton(left + PLATFORM_CONNECT_X, y + 10, 98, 29, connected ? "ОТКЛЮЧИТЬ" : "ПОДКЛЮЧИТЬ",
                    connected ? 0xFF293443 : platform.color, connected ? 0xFF8997A9 : platform.secondaryColor);
            textRenderer.drawWithShadow(StreamChatMod.CHAT.status(platform), fieldX + 3, y + 39, 0xFF9EADBF);
        }
    }

    private void drawAppearance(int left, int top, int accent) {
        int squareX = left + 20;
        int squareY = top + 119;
        GlassRenderer.drawColorSquare(squareX, squareY, 180, 95, hue);
        GlassRenderer.drawRoundedOutline(squareX, squareY, 180, 95, 4, 0xBFFFFFFF, 1.0F);
        int markerX = squareX + Math.round(saturation * 180);
        int markerY = squareY + Math.round((1.0F - brightness) * 95);
        GlassRenderer.drawRoundedOutline(markerX - 4, markerY - 4, 8, 8, 4, 0xFFFFFFFF, 1.5F);
        GlassRenderer.drawHueBar(squareX, squareY + 105, 180, 10);
        GlassRenderer.drawRoundedOutline(squareX, squareY + 105, 180, 10, 4, 0xBFFFFFFF, 1.0F);

        textRenderer.drawWithShadow("ПАЛИТРА HSV", squareX, top + 105, 0xFFEAF2FC);
        drawButton(left + 220, top + 107, 145, 26, "ФОН / ПОДЛОЖКА",
                editingAccent ? 0xFF202B39 : accent, accent);
        drawButton(left + 374, top + 107, 145, 26, "НЕОНОВАЯ ОБВОДКА",
                editingAccent ? accent : 0xFF202B39, accent);
        textRenderer.drawWithShadow("HEX  (Ctrl+V)", left + 220, top + 143, 0xFFB6C6D9);
        drawField(left + 220, top + 158, 145, 27, hexFocused, accent);
        textRenderer.drawWithShadow(hexInput + (hexFocused ? "_" : ""), left + 230, top + 167, 0xFFEAF2FC);
        int swatch = editingAccent ? StreamChatMod.CONFIG.accentColor() : StreamChatMod.CONFIG.backgroundColor();
        GlassRenderer.drawRoundedRect(left + 374, top + 158, 145, 27, 7, swatch);
        GlassRenderer.drawRoundedOutline(left + 374, top + 158, 145, 27, 7, 0x80FFFFFF, 1.0F);

        for (int index = 0; index < PRESETS.length; index++) {
            int column = index % 3;
            int row = index / 3;
            int x = left + 18 + column * 164;
            int y = top + 237 + row * 28;
            drawButton(x, y, 158, 24, PRESETS[index],
                    StreamChatMod.CONFIG.colorPreset == index ? PRESET_BACKGROUNDS[index] : 0xFF202B39,
                    PRESET_ACCENTS[index]);
        }
        drawButton(left + 374, top + 187, 145, 21,
                "RGB-ПЕРЕЛИВ: " + (StreamChatMod.CONFIG.chromaNeon ? "ON" : "OFF"),
                StreamChatMod.CONFIG.chromaNeon ? accent : 0xFF202B39, accent);
        drawLabeledSlider(left + 220, top + 212, 298, "ПРОЗРАЧНОСТЬ ФОНА",
                StreamChatMod.CONFIG.backgroundAlpha + "%", StreamChatMod.CONFIG.backgroundAlpha, Slider.ALPHA, accent);
        drawLabeledSlider(left + 220, top + 252, 298, "ИНТЕНСИВНОСТЬ НЕОНА",
                StreamChatMod.CONFIG.highlight + "%", StreamChatMod.CONFIG.highlight, Slider.HIGHLIGHT, accent);
        drawLabeledSlider(left + 220, top + 292, 298, "СКРУГЛЕНИЕ УГЛОВ",
                StreamChatMod.CONFIG.cornerRadius + "px", StreamChatMod.CONFIG.cornerRadius, Slider.RADIUS, accent);
    }

    private void drawTextSettings(int left, int top, int accent) {
        drawButton(left + 18, top + 108, 155, 28,
                StreamChatMod.CONFIG.customFont ? "ГЛАДКИЙ ШРИФТ: ON" : "ВАНИЛЬНЫЙ ШРИФТ",
                StreamChatMod.CONFIG.customFont ? accent : 0xFF202B39, accent);
        drawButton(left + 185, top + 108, 152, 28,
                "НИКИ ЖИРНЫЕ: " + (StreamChatMod.CONFIG.usernameBold ? "ON" : "OFF"),
                StreamChatMod.CONFIG.usernameBold ? accent : 0xFF202B39, accent);
        drawButton(left + 349, top + 108, 171, 28,
                "СООБЩЕНИЯ ЖИРНЫЕ: " + (StreamChatMod.CONFIG.messageBold ? "ON" : "OFF"),
                StreamChatMod.CONFIG.messageBold ? accent : 0xFF202B39, accent);

        drawLabeledSlider(left + 18, top + 164, 230, "МАСШТАБ ТЕКСТА",
                StreamChatMod.CONFIG.fontScalePercent + "%", StreamChatMod.CONFIG.fontScalePercent, Slider.FONT_SIZE, accent);
        drawLabeledSlider(left + 278, top + 164, 230, "ШИРИНА HUD",
                StreamChatMod.CONFIG.hudWidth + "px", StreamChatMod.CONFIG.hudWidth, Slider.WIDTH, accent);
        drawLabeledSlider(left + 18, top + 224, 230, "ЛИМИТ СООБЩЕНИЙ",
                Integer.toString(StreamChatMod.CONFIG.messageLimit), StreamChatMod.CONFIG.messageLimit, Slider.MESSAGES, accent);
        drawLabeledSlider(left + 278, top + 224, 230, "ОТСТУП МЕЖДУ СТРОКАМИ",
                StreamChatMod.CONFIG.lineSpacing + "px", StreamChatMod.CONFIG.lineSpacing, Slider.SPACING, accent);
        drawLabeledSlider(left + 18, top + 284, 230, "МАСШТАБ ОКНА",
                Math.round(StreamChatMod.CONFIG.hudScale * 100) + "%", Math.round(StreamChatMod.CONFIG.hudScale * 100),
                Slider.HUD_SCALE, accent);
        drawLabeledSlider(left + 278, top + 284, 230, "ЗАТУХАНИЕ",
                StreamChatMod.CONFIG.fadeSeconds + "с", StreamChatMod.CONFIG.fadeSeconds, Slider.FADE, accent);
        drawButton(left + 18, top + 324, 108, 25, StreamChatMod.CONFIG.hudEnabled ? "HUD ВКЛ" : "HUD ВЫКЛ",
                StreamChatMod.CONFIG.hudEnabled ? accent : 0xFF293443, accent);
        drawButton(left + 136, top + 324, 220, 25,
                waitingForKey ? "НАЖМИТЕ КЛАВИШУ" :
                        "КЛАВИША " + Keyboard.getKeyName(StreamChatMod.CONFIG.openSettingsKey),
                waitingForKey ? accent : 0xFF202B39, accent);
        drawButton(left + 365, top + 324, 155, 25,
                "СКЛЕЙКА xN: " + (StreamChatMod.CONFIG.mergeRepeatedMessages ? "ON" : "OFF"),
                StreamChatMod.CONFIG.mergeRepeatedMessages ? accent : 0xFF202B39, accent);
        drawButton(left + 18, top + 352, 155, 23, "ОЧИСТИТЬ ЧАТ", 0xFF293443, accent);
    }

    private void drawPreview(int x, int y, int accent) {
        int previewWidth = Math.min(320, StreamChatMod.CONFIG.hudWidth);
        float previewScale = StreamChatMod.CONFIG.fontScalePercent / 100.0F;
        int lineOffset = Math.max(12, Math.round(13 * previewScale)) + 2;
        int previewHeight = Math.max(48, 5 + lineOffset + Math.max(12, Math.round(13 * previewScale)) + 7);
        GlassRenderer.drawRoundedRect(x, y, previewWidth, previewHeight, StreamChatMod.CONFIG.cornerRadius,
                GlassRenderer.withAlpha(StreamChatMod.CONFIG.backgroundColor(),
                        StreamChatMod.CONFIG.backgroundAlpha * 255 / 100));
        GlassRenderer.drawGlow(x, y, previewWidth, previewHeight, StreamChatMod.CONFIG.cornerRadius,
                GlassRenderer.withAlpha(accent, Math.min(190, StreamChatMod.CONFIG.highlight * 2)));
        GlassRenderer.drawRoundedOutline(x, y, previewWidth, previewHeight, StreamChatMod.CONFIG.cornerRadius,
                GlassRenderer.withAlpha(accent, 180), 1.0F);
        StreamChatHud.drawPreviewText("StreamChat [TT]", x + 8, y + 5, 0xFFF1F7FF, StreamChatMod.CONFIG.usernameBold);
        StreamChatHud.drawPreviewText("Пример сообщения", x + 8, y + 5 + lineOffset,
                0xFFB6C6D9, StreamChatMod.CONFIG.messageBold);
        textRenderer.drawWithShadow("HUD " + StreamChatMod.CONFIG.hudWidth + "px · перетащите",
                x + 330, y + 18, 0xFF8997A9);
    }

    private void drawLabeledSlider(int x, int y, int sliderWidth, String label, String value,
                                   int current, Slider slider, int accent) {
        textRenderer.drawWithShadow(label, x, y, 0xFFB6C6D9);
        int valueWidth = textRenderer.getWidth(value);
        textRenderer.drawWithShadow(value, x + sliderWidth - valueWidth, y, 0xFFEAF2FC);
        drawSlider(x, y + 17, sliderWidth, sliderPercent(current, slider), accent);
        GlassRenderer.drawRoundedOutline(x, y + 17, sliderWidth, 8, 4, 0x503F5268, 1.0F);
    }

    private int sliderPercent(int value, Slider slider) {
        int min = min(slider);
        return (value - min) * 100 / (max(slider) - min);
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
        GlassRenderer.drawRoundedRect(x, y, 48, 22, 11, enabled ? accent : 0xFF303B49);
        if (enabled && inside(mouseX, mouseY, x, y, 48, 22)) {
            GlassRenderer.drawGlow(x, y, 48, 22, 11, accent);
        }
        GlassRenderer.drawRoundedRect(enabled ? x + 28 : x + 3, y + 3, 16, 16, 8, 0xFFF5F8FC);
    }

    private void drawButton(int x, int y, int buttonWidth, int buttonHeight,
                            String label, int color, int accent) {
        boolean hovered = inside(mouseX, mouseY, x, y, buttonWidth, buttonHeight);
        int fillColor = hovered ? blend(color, 0xFFFFFFFF, 24) : color;
        GlassRenderer.drawRoundedRect(x, y, buttonWidth, buttonHeight,
                Math.min(9, buttonHeight / 2.0F), GlassRenderer.withAlpha(fillColor, hovered ? 245 : 220));
        if (hovered) {
            GlassRenderer.drawGlow(x, y, buttonWidth, buttonHeight, Math.min(9, buttonHeight / 2.0F), accent);
        } else {
            GlassRenderer.drawRoundedOutline(x, y, buttonWidth, buttonHeight,
                    Math.min(9, buttonHeight / 2.0F), GlassRenderer.withAlpha(accent, 95), 1.0F);
        }
        int textWidth = textRenderer.getWidth(label);
        textRenderer.drawWithShadow(label, x + Math.max(3, (buttonWidth - textWidth) / 2),
                y + (buttonHeight - 8) / 2, 0xFFF5F8FC);
    }

    private void drawSlider(int x, int y, int sliderWidth, int percent, int accent) {
        GlassRenderer.drawRoundedRect(x, y, sliderWidth, 8, 4, 0xFF263342);
        GlassRenderer.drawRoundedRect(x, y, Math.max(0, sliderWidth * percent / 100), 8, 4, accent);
        int knobX = x + sliderWidth * percent / 100;
        GlassRenderer.drawGlow(knobX - 5, y - 4, 10, 16, 5, accent);
        GlassRenderer.drawRoundedRect(knobX - 3, y - 2, 6, 12, 3, 0xFFF4F8FC);
    }

    private void drawColorHex() {
        String value = hexInput.startsWith("#") ? hexInput.substring(1) : hexInput;
        if (!value.matches("[0-9a-fA-F]{6}")) {
            return;
        }
        int color = 0xFF000000 | Integer.parseInt(value, 16);
        if (editingAccent) {
            StreamChatMod.CONFIG.neonColor = color;
        } else {
            StreamChatMod.CONFIG.backgroundColorCustom = color;
            StreamChatMod.CONFIG.customColor = color;
        }
        StreamChatMod.CONFIG.colorPreset = 6;
    }

    private void applyPreset(int index) {
        StreamChatMod.CONFIG.colorPreset = index;
        if (index < 6) {
            StreamChatMod.CONFIG.backgroundColorCustom = PRESET_BACKGROUNDS[index];
            StreamChatMod.CONFIG.customColor = PRESET_BACKGROUNDS[index];
            StreamChatMod.CONFIG.neonColor = PRESET_ACCENTS[index];
            if (index == 5) {
                StreamChatMod.CONFIG.backgroundAlpha = 35;
            }
        }
        syncColorToHsv();
        syncHex();
        StreamChatMod.CONFIG.save();
    }

    private void syncColorToHsv() {
        int color = editingAccent ? StreamChatMod.CONFIG.accentColor() : StreamChatMod.CONFIG.backgroundColor();
        float[] hsv = Color.RGBtoHSB((color >>> 16) & 0xFF, (color >>> 8) & 0xFF, color & 0xFF, null);
        hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
    }

    private void syncHex() {
        int color = editingAccent ? StreamChatMod.CONFIG.accentColor() : StreamChatMod.CONFIG.backgroundColor();
        hexInput = String.format("#%06X", color & 0xFFFFFF);
    }

    private void setPickerColor() {
        int color = 0xFF000000 | (Color.HSBtoRGB(hue, saturation, brightness) & 0xFFFFFF);
        if (editingAccent) {
            StreamChatMod.CONFIG.neonColor = color;
        } else {
            StreamChatMod.CONFIG.backgroundColorCustom = color;
            StreamChatMod.CONFIG.customColor = color;
        }
        StreamChatMod.CONFIG.colorPreset = 6;
        syncHex();
    }

    private void updatePicker(int x, int y, boolean square) {
        int left = Math.max(12, (width - PANEL_WIDTH) / 2);
        int top = Math.max(10, (height - PANEL_HEIGHT) / 2);
        if (square) {
            saturation = clamp((x - (left + 20)) / 180.0F, 0.0F, 1.0F);
            brightness = 1.0F - clamp((y - (top + 119)) / 95.0F, 0.0F, 1.0F);
        } else {
            hue = clamp((x - (left + 20)) / 180.0F, 0.0F, 1.0F);
        }
        setPickerColor();
    }

    private void startSlider(int mouseX, int x, int sliderWidth, Slider slider) {
        draggingSlider = slider;
        sliderLeft = x;
        this.sliderWidth = sliderWidth;
        updateSlider(mouseX);
    }

    private void updateSlider(int mouseX) {
        int range = max(draggingSlider) - min(draggingSlider);
        float amount = clamp((mouseX - sliderLeft) / (float) sliderWidth, 0.0F, 1.0F);
        int step = step(draggingSlider);
        int value = min(draggingSlider) + Math.round((amount * range) / step) * step;
        value = Math.max(min(draggingSlider), Math.min(max(draggingSlider), value));
        switch (draggingSlider) {
            case ALPHA: StreamChatMod.CONFIG.backgroundAlpha = value; break;
            case HIGHLIGHT: StreamChatMod.CONFIG.highlight = value; break;
            case WIDTH: StreamChatMod.CONFIG.hudWidth = value; break;
            case MESSAGES: StreamChatMod.CONFIG.messageLimit = value; break;
            case SPACING: StreamChatMod.CONFIG.lineSpacing = value; break;
            case FONT_SIZE: StreamChatMod.CONFIG.fontScalePercent = value; break;
            case RADIUS: StreamChatMod.CONFIG.cornerRadius = value; break;
            case HUD_SCALE: StreamChatMod.CONFIG.hudScale = value / 100.0F; break;
            case FADE: StreamChatMod.CONFIG.fadeSeconds = value; break;
            default: throw new IllegalStateException("Unhandled slider " + draggingSlider);
        }
    }

    private static int min(Slider slider) {
        switch (slider) {
            case ALPHA: case HIGHLIGHT: return 0;
            case WIDTH: return 150;
            case MESSAGES: return 3;
            case SPACING: case RADIUS: return 0;
            case FONT_SIZE: return 50;
            case HUD_SCALE: return 60;
            case FADE: return 3;
            default: throw new IllegalStateException("Unhandled slider " + slider);
        }
    }

    private static int max(Slider slider) {
        switch (slider) {
            case ALPHA: case HIGHLIGHT: return 100;
            case WIDTH: return 600;
            case MESSAGES: return 25;
            case SPACING: return 10;
            case FONT_SIZE: return 250;
            case RADIUS: return 20;
            case HUD_SCALE: return 180;
            case FADE: return 300;
            default: throw new IllegalStateException("Unhandled slider " + slider);
        }
    }

    private static int step(Slider slider) {
        return slider == Slider.FONT_SIZE || slider == Slider.HUD_SCALE ? 5 : 1;
    }

    private void saveInputs() {
        for (ChatPlatform platform : ChatPlatform.values()) {
            StreamChatMod.CONFIG.setChannel(platform, inputs[platform.ordinal()]);
        }
        StreamChatMod.CONFIG.save();
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) {
            return;
        }
        int left = Math.max(12, (width - PANEL_WIDTH) / 2);
        int top = Math.max(10, (height - PANEL_HEIGHT) / 2);
        if (!inside(mouseX, mouseY, left, top, PANEL_WIDTH, PANEL_HEIGHT)
                && StreamChatHud.handleMouseClick(mouseX, mouseY, button, false)) {
            return;
        }
        focusedInput = -1;
        hexFocused = false;
        int tabX = left + 14;
        int[] tabWidths = {139, 195, 176};
        for (int tab = 0; tab < tabWidths.length; tab++) {
            if (inside(mouseX, mouseY, tabX, top + 72, tabWidths[tab], 25)) {
                activeTab = tab;
                return;
            }
            tabX += tabWidths[tab] + 4;
        }
        if (inside(mouseX, mouseY, width - 96, 12, 82, 26)) {
            saveInputs();
            Minecraft.getInstance().openScreen(null);
            return;
        }
        int previewHeight = previewHeight();
        if (inside(mouseX, mouseY, left + 18, top + 382, Math.min(320, StreamChatMod.CONFIG.hudWidth), previewHeight)) {
            draggingPreview = true;
            lastDragX = mouseX;
            lastDragY = mouseY;
            return;
        }
        if (activeTab == 0) {
            clickPlatforms(mouseX, mouseY, left, top);
        } else if (activeTab == 1) {
            clickAppearance(mouseX, mouseY, left, top);
        } else {
            clickTextSettings(mouseX, mouseY, left, top);
        }
        StreamChatMod.CONFIG.save();
    }

    private void clickPlatforms(int mouseX, int mouseY, int left, int top) {
        for (ChatPlatform platform : ChatPlatform.values()) {
            int y = top + 128 + platform.ordinal() * 64;
            if (inside(mouseX, mouseY, left + PLATFORM_FIELD_X, y + 8, PLATFORM_FIELD_WIDTH, 27)) {
                focusedInput = platform.ordinal();
                return;
            }
            if (inside(mouseX, mouseY, left + PLATFORM_PASTE_X, y + 8, PLATFORM_PASTE_WIDTH, 27)) {
                pasteChannel(platform.ordinal());
                return;
            }
            if (inside(mouseX, mouseY, left + PLATFORM_TOGGLE_X, y + 12, 48, 22)) {
                StreamChatMod.CONFIG.setEnabled(platform, !StreamChatMod.CONFIG.enabled(platform));
                return;
            }
            if (inside(mouseX, mouseY, left + PLATFORM_CONNECT_X, y + 10, 98, 29)) {
                if (StreamChatMod.CHAT.isConnected(platform)) {
                    StreamChatMod.CHAT.disconnect(platform);
                } else {
                    connectPlatform(platform);
                }
                return;
            }
        }
    }

    private void clickAppearance(int mouseX, int mouseY, int left, int top) {
        if (inside(mouseX, mouseY, left + 20, top + 119, 180, 95)) {
            draggingSquare = true;
            updatePicker(mouseX, mouseY, true);
        } else if (inside(mouseX, mouseY, left + 20, top + 224, 180, 10)) {
            draggingHue = true;
            updatePicker(mouseX, mouseY, false);
        } else if (inside(mouseX, mouseY, left + 220, top + 107, 145, 26)) {
            editingAccent = false;
            syncColorToHsv();
            syncHex();
        } else if (inside(mouseX, mouseY, left + 374, top + 107, 145, 26)) {
            editingAccent = true;
            syncColorToHsv();
            syncHex();
        } else if (inside(mouseX, mouseY, left + 220, top + 158, 145, 27)) {
            hexFocused = true;
        } else if (inside(mouseX, mouseY, left + 374, top + 187, 145, 21)) {
            StreamChatMod.CONFIG.chromaNeon = !StreamChatMod.CONFIG.chromaNeon;
        } else if (inside(mouseX, mouseY, left + 220, top + 229, 298, 8)) {
            startSlider(mouseX, left + 220, 298, Slider.ALPHA);
        } else if (inside(mouseX, mouseY, left + 220, top + 269, 298, 8)) {
            startSlider(mouseX, left + 220, 298, Slider.HIGHLIGHT);
        } else if (inside(mouseX, mouseY, left + 220, top + 309, 298, 8)) {
            startSlider(mouseX, left + 220, 298, Slider.RADIUS);
        } else {
            for (int index = 0; index < PRESETS.length; index++) {
                int x = left + 18 + index % 3 * 164;
                int y = top + 237 + index / 3 * 28;
                if (inside(mouseX, mouseY, x, y, 158, 24)) {
                    applyPreset(index);
                    return;
                }
            }
        }
    }

    private void clickTextSettings(int mouseX, int mouseY, int left, int top) {
        if (inside(mouseX, mouseY, left + 18, top + 108, 155, 28)) {
            StreamChatMod.CONFIG.customFont = !StreamChatMod.CONFIG.customFont;
        } else if (inside(mouseX, mouseY, left + 185, top + 108, 152, 28)) {
            StreamChatMod.CONFIG.usernameBold = !StreamChatMod.CONFIG.usernameBold;
        } else if (inside(mouseX, mouseY, left + 349, top + 108, 171, 28)) {
            StreamChatMod.CONFIG.messageBold = !StreamChatMod.CONFIG.messageBold;
        } else if (inside(mouseX, mouseY, left + 18, top + 181, 230, 8)) {
            startSlider(mouseX, left + 18, 230, Slider.FONT_SIZE);
        } else if (inside(mouseX, mouseY, left + 278, top + 181, 230, 8)) {
            startSlider(mouseX, left + 278, 230, Slider.WIDTH);
        } else if (inside(mouseX, mouseY, left + 18, top + 241, 230, 8)) {
            startSlider(mouseX, left + 18, 230, Slider.MESSAGES);
        } else if (inside(mouseX, mouseY, left + 278, top + 241, 230, 8)) {
            startSlider(mouseX, left + 278, 230, Slider.SPACING);
        } else if (inside(mouseX, mouseY, left + 18, top + 301, 230, 8)) {
            startSlider(mouseX, left + 18, 230, Slider.HUD_SCALE);
        } else if (inside(mouseX, mouseY, left + 278, top + 301, 230, 8)) {
            startSlider(mouseX, left + 278, 230, Slider.FADE);
        } else if (inside(mouseX, mouseY, left + 18, top + 324, 108, 25)) {
            StreamChatMod.CONFIG.hudEnabled = !StreamChatMod.CONFIG.hudEnabled;
        } else if (inside(mouseX, mouseY, left + 136, top + 324, 220, 25)) {
            waitingForKey = true;
        } else if (inside(mouseX, mouseY, left + 365, top + 324, 155, 25)) {
            StreamChatMod.CONFIG.mergeRepeatedMessages = !StreamChatMod.CONFIG.mergeRepeatedMessages;
        } else if (inside(mouseX, mouseY, left + 18, top + 352, 155, 23)) {
            StreamChatMod.CHAT.clearMessages();
        }
    }

    @Override
    public void mouseDragged(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        if (button != 0) {
            return;
        }
        if (draggingPreview) {
            StreamChatMod.CONFIG.hudX = Math.max(0, StreamChatMod.CONFIG.hudX + mouseX - lastDragX);
            StreamChatMod.CONFIG.hudY = Math.max(0, StreamChatMod.CONFIG.hudY + mouseY - lastDragY);
            StreamChatHud.clampHudPosition(width, height);
            lastDragX = mouseX;
            lastDragY = mouseY;
        } else if (draggingSlider != null) {
            updateSlider(mouseX);
        } else if (draggingSquare) {
            updatePicker(mouseX, mouseY, true);
        } else if (draggingHue) {
            updatePicker(mouseX, mouseY, false);
        }
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {
        if (button == 0) {
            draggingPreview = false;
            draggingHue = false;
            draggingSquare = false;
            draggingSlider = null;
            StreamChatMod.CONFIG.save();
        }
    }

    @Override
    public void keyPressed(char typedChar, int keyCode) {
        if (waitingForKey) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                waitingForKey = false;
            } else {
                if (keyCode > 0 && keyCode <= 255) {
                    StreamChatMod.CONFIG.openSettingsKey = keyCode;
                    StreamChatMod.CONFIG.save();
                }
                waitingForKey = false;
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            saveInputs();
            Minecraft.getInstance().openScreen(null);
            return;
        }
        if (hexFocused) {
            if ((Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))
                    && keyCode == Keyboard.KEY_V) {
                pasteHex();
            } else if (keyCode == Keyboard.KEY_RETURN) {
                drawColorHex();
                hexFocused = false;
                syncHex();
                StreamChatMod.CONFIG.save();
            } else if (keyCode == Keyboard.KEY_BACK) {
                if (!hexInput.isEmpty()) {
                    hexInput = hexInput.substring(0, hexInput.length() - 1);
                    drawColorHex();
                }
            } else if ((typedChar == '#' && hexInput.isEmpty()) ||
                    (Character.digit(typedChar, 16) >= 0 && hexInput.length() < 7)) {
                hexInput += typedChar;
                drawColorHex();
            }
            return;
        }
        if (focusedInput >= 0) {
            boolean controlDown = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)
                    || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
            if (controlDown && isPasteKey(typedChar, keyCode)) {
                pasteChannel(focusedInput);
                return;
            } else if (keyCode == Keyboard.KEY_BACK) {
                String value = inputs[focusedInput];
                if (!value.isEmpty()) {
                    inputs[focusedInput] = value.substring(0, value.length() - 1);
                }
            } else if (typedChar >= 0x20 && typedChar != 0x7F
                    && inputs[focusedInput].length() < MAX_CHANNEL_LENGTH) {
                inputs[focusedInput] += typedChar;
            }
            saveInputs();
        }
    }

    private void connectPlatform(ChatPlatform platform) {
        saveInputs();
        int index = platform.ordinal();
        String input = inputs[index].trim();
        StreamChatMod.CONFIG.setChannel(platform, input);
        String channel = ChannelParser.parse(platform, input);
        if (channel.isEmpty()) {
            StreamChatMod.CHAT.setStatus(platform, "Неверный адрес канала");
            StreamChatMod.CONFIG.save();
            StreamChatMod.sendGameMessage("\u00a7c[StreamChat] Неверный адрес канала: " + platformLabel(platform));
            return;
        }
        inputs[index] = channel;
        StreamChatMod.CONFIG.setChannel(platform, channel);
        StreamChatMod.CONFIG.setEnabled(platform, true);
        StreamChatMod.CONFIG.save();
        StreamChatMod.sendGameMessage("\u00a7e[StreamChat] Подключаюсь к " + platformLabel(platform) + "...");
        StreamChatMod.CHAT.connect(platform, channel);
    }

    private static String platformLabel(ChatPlatform platform) {
        switch (platform) {
            case TIKTOK: return "TikTok";
            case TWITCH: return "Twitch";
            case YOUTUBE: return "YouTube";
            default: throw new IllegalArgumentException("Unknown platform " + platform);
        }
    }

    private int previewHeight() {
        float previewScale = StreamChatMod.CONFIG.fontScalePercent / 100.0F;
        int lineOffset = Math.max(12, Math.round(13 * previewScale)) + 2;
        return Math.max(48, 5 + lineOffset + Math.max(12, Math.round(13 * previewScale)) + 7);
    }

    private void pasteChannel(int inputIndex) {
        focusedInput = inputIndex;
        try {
            Object clipboard = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            if (clipboard instanceof String) {
                String value = ((String) clipboard).replace("\r", "").replace("\n", "").trim();
                inputs[inputIndex] = value.length() > MAX_CHANNEL_LENGTH
                        ? value.substring(0, MAX_CHANNEL_LENGTH) : value;
                saveInputs();
            }
        } catch (Exception exception) {
            StreamChatMod.LOGGER.warn("Unable to paste channel from clipboard", exception);
        }
    }

    private static boolean isPasteKey(char typedChar, int keyCode) {
        return keyCode == Keyboard.KEY_V || typedChar == 'v' || typedChar == 'V'
                || typedChar == '\u043c' || typedChar == '\u041c';
    }

    private void pasteHex() {
        try {
            Object clipboard = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            if (clipboard instanceof String) {
                String candidate = ((String) clipboard).trim();
                if (candidate.matches("#?[0-9a-fA-F]{6}")) {
                    hexInput = candidate.startsWith("#") ? candidate : "#" + candidate;
                    drawColorHex();
                }
            }
        } catch (Exception exception) {
            StreamChatMod.LOGGER.warn("Unable to read HEX color from clipboard", exception);
        }
    }

    private static int blend(int from, int to, int amount) {
        int r = (((from >>> 16) & 0xFF) * (100 - amount) + ((to >>> 16) & 0xFF) * amount) / 100;
        int g = (((from >>> 8) & 0xFF) * (100 - amount) + ((to >>> 8) & 0xFF) * amount) / 100;
        int b = ((from & 0xFF) * (100 - amount) + (to & 0xFF) * amount) / 100;
        return (from & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x <= left + width && y >= top && y <= top + height;
    }
}
