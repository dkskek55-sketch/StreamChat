package dev.streamchat.gui;

import dev.streamchat.StreamChatMod;
import dev.streamchat.chat.ChatPlatform;
import dev.streamchat.config.StreamChatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;

public final class StreamChatScreen extends Screen {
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

    public StreamChatScreen() {
        for (ChatPlatform platform : ChatPlatform.values()) {
            inputs[platform.ordinal()] = StreamChatMod.CONFIG.channel(platform);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        fill(0, 0, width, height, 0xC010141D);
        int left = Math.max(15, width / 2 - 270);
        int top = Math.max(12, height / 2 - 225);
        fill(left, top, width - left, height - top, 0xF019202C);
        TextRenderer renderer = textRenderer;
        renderer.drawWithShadow("StreamChat - настройки", left + 18, top + 12, 0xFFFFFFFF);
        renderer.drawWithShadow("Платформа", left + 18, top + 39, 0xFFB6C6D9);
        renderer.drawWithShadow("Канал или ссылка", left + 110, top + 39, 0xFFB6C6D9);
        renderer.drawWithShadow("Активно", left + 368, top + 39, 0xFFB6C6D9);
        renderer.drawWithShadow("Подключение", left + 430, top + 39, 0xFFB6C6D9);

        for (ChatPlatform platform : ChatPlatform.values()) {
            int y = top + 60 + platform.ordinal() * 48;
            renderer.drawWithShadow(platform.badge + " " + platform.name(), left + 18, y + 7, platform.color);
            drawButton(left + 108, y, 245, 28, 0xFF101722);
            String value = inputs[platform.ordinal()];
            String shown = value.length() > 36 ? value.substring(value.length() - 36) : value;
            renderer.drawWithShadow(shown + (focusedInput == platform.ordinal() ? "_" : ""),
                    left + 114, y + 9, 0xFFE5EDF7);
            drawButton(left + 364, y, 59, 28, StreamChatMod.CONFIG.enabled(platform) ? 0xFF235C46 : 0xFF343D4B);
            renderer.drawWithShadow(StreamChatMod.CONFIG.enabled(platform) ? "Да" : "Нет",
                    left + 382, y + 9, 0xFFFFFFFF);
            drawButton(left + 430, y, 105, 28, 0xFF334563);
            renderer.drawWithShadow(StreamChatMod.CHAT.isConnected(platform) ? "Отключить" : "Подключить",
                    left + 438, y + 9, 0xFFFFFFFF);
            renderer.drawWithShadow(StreamChatMod.CHAT.status(platform), left + 108, y + 31, 0xFFAAB7C8);
        }

        int controlsY = top + 222;
        renderer.drawWithShadow("HUD: " + (StreamChatMod.CONFIG.hudEnabled ? "вкл" : "выкл")
                        + "    Сообщения: " + StreamChatMod.CONFIG.messageLimit
                        + "    Затухание: " + StreamChatMod.CONFIG.fadeSeconds + "с",
                left + 18, controlsY, 0xFFE7EDF5);
        renderer.drawWithShadow("Фон: " + StreamChatMod.CONFIG.colorPresetName()
                        + "    Прозрачность: " + StreamChatMod.CONFIG.backgroundAlpha + "%"
                        + "    Блик: " + StreamChatMod.CONFIG.highlight + "%",
                left + 18, controlsY + 17, 0xFFD1DCE9);
        renderer.drawWithShadow("Масштаб: " + Math.round(StreamChatMod.CONFIG.hudScale * 100)
                        + "%    Клавиша настроек: " + Keyboard.getKeyName(StreamChatMod.CONFIG.openSettingsKey)
                        + (waitingForKey ? " (нажмите клавишу)" : ""),
                left + 18, controlsY + 34, 0xFFD1DCE9);
        renderer.drawWithShadow("Цвет RGB: " + hex(StreamChatMod.CONFIG.customColor),
                left + 18, controlsY + 51, 0xFFD1DCE9);

        drawButton(left + 18, controlsY + 70, 62, 24, 0xFF3A485A);
        renderer.drawWithShadow("HUD", left + 34, controlsY + 78, 0xFFFFFFFF);
        drawButton(left + 84, controlsY + 70, 100, 24, 0xFF3A485A);
        renderer.drawWithShadow("Сообщения +/-", left + 90, controlsY + 78, 0xFFFFFFFF);
        drawButton(left + 188, controlsY + 70, 88, 24, 0xFF3A485A);
        renderer.drawWithShadow("Затухание +/-", left + 194, controlsY + 78, 0xFFFFFFFF);
        drawButton(left + 280, controlsY + 70, 87, 24, 0xFF3A485A);
        renderer.drawWithShadow("Цвет фона", left + 288, controlsY + 78, 0xFFFFFFFF);
        drawSlider(left + 371, controlsY + 70, 85, StreamChatMod.CONFIG.backgroundAlpha);
        drawSlider(left + 460, controlsY + 70, 75, StreamChatMod.CONFIG.highlight);
        renderer.drawWithShadow("Фон", left + 395, controlsY + 61, 0xFFD1DCE9);
        renderer.drawWithShadow("Блик", left + 482, controlsY + 61, 0xFFD1DCE9);

        drawButton(left + 18, controlsY + 99, 80, 24, 0xFF3A485A);
        renderer.drawWithShadow("Размер +/-", left + 24, controlsY + 107, 0xFFFFFFFF);
        drawButton(left + 102, controlsY + 99, 75, 24, 0xFF3A485A);
        renderer.drawWithShadow("I: переназначить", left + 105, controlsY + 107, 0xFFFFFFFF);
        drawButton(left + 181, controlsY + 99, 52, 24, 0xFF743D44);
        renderer.drawWithShadow("R-", left + 198, controlsY + 107, 0xFFFFFFFF);
        drawButton(left + 237, controlsY + 99, 52, 24, 0xFF3A485A);
        renderer.drawWithShadow("R+", left + 254, controlsY + 107, 0xFFFFFFFF);
        drawButton(left + 293, controlsY + 99, 52, 24, 0xFF743D44);
        renderer.drawWithShadow("G-", left + 310, controlsY + 107, 0xFFFFFFFF);
        drawButton(left + 349, controlsY + 99, 52, 24, 0xFF3A485A);
        renderer.drawWithShadow("G+", left + 366, controlsY + 107, 0xFFFFFFFF);
        drawButton(left + 405, controlsY + 99, 52, 24, 0xFF743D44);
        renderer.drawWithShadow("B-", left + 422, controlsY + 107, 0xFFFFFFFF);
        drawButton(left + 461, controlsY + 99, 52, 24, 0xFF3A485A);
        renderer.drawWithShadow("B+", left + 478, controlsY + 107, 0xFFFFFFFF);
        drawButton(width - 95, 12, 82, 24, 0xFF46546A);
        renderer.drawWithShadow("Готово", width - 76, 20, 0xFFFFFFFF);
        renderer.drawWithShadow("Перетащите предпросмотр HUD для перемещения.",
                left + 18, controlsY + 132, 0xFF9EADBF);

        drawHudPreview(left + 18, controlsY + 151);
    }

    private void drawHudPreview(int x, int y) {
        fill(x, y, x + 140, y + 35, 0xB0080B12);
        textRenderer.drawWithShadow("StreamChat [TT] Пример",
                x + 7, y + 7, 0xFFFFFFFF);
        textRenderer.drawWithShadow("Перетащить HUD",
                x + 7, y + 19, 0xFF9EADBF);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) {
            return;
        }
        int left = Math.max(15, width / 2 - 270);
        int top = Math.max(12, height / 2 - 225);
        int controlsY = top + 222;
        focusedInput = -1;
        for (ChatPlatform platform : ChatPlatform.values()) {
            int y = top + 60 + platform.ordinal() * 48;
            if (inside(mouseX, mouseY, left + 108, y, 245, 28)) {
                focusedInput = platform.ordinal();
                return;
            }
            if (inside(mouseX, mouseY, left + 364, y, 59, 28)) {
                StreamChatMod.CONFIG.setEnabled(platform, !StreamChatMod.CONFIG.enabled(platform));
                StreamChatMod.CONFIG.save();
                return;
            }
            if (inside(mouseX, mouseY, left + 430, y, 105, 28)) {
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
        if (inside(mouseX, mouseY, width - 95, 12, 82, 24)) {
            saveInputs();
            Minecraft.getInstance().openScreen(null);
            return;
        }
        if (inside(mouseX, mouseY, left + 18, controlsY + 70, 62, 24)) {
            StreamChatMod.CONFIG.hudEnabled = !StreamChatMod.CONFIG.hudEnabled;
        } else if (inside(mouseX, mouseY, left + 84, controlsY + 70, 100, 24)) {
            StreamChatMod.CONFIG.messageLimit = StreamChatMod.CONFIG.messageLimit >= 15 ? 3 : StreamChatMod.CONFIG.messageLimit + 1;
        } else if (inside(mouseX, mouseY, left + 188, controlsY + 70, 88, 24)) {
            StreamChatMod.CONFIG.fadeSeconds = StreamChatMod.CONFIG.fadeSeconds >= 120 ? 5 : StreamChatMod.CONFIG.fadeSeconds + 5;
        } else if (inside(mouseX, mouseY, left + 280, controlsY + 70, 87, 24)) {
            StreamChatMod.CONFIG.colorPreset = (StreamChatMod.CONFIG.colorPreset + 1) % 4;
        } else if (inside(mouseX, mouseY, left + 371, controlsY + 70, 85, 24)) {
            draggingAlpha = true;
            activeSliderLeft = left + 371;
            activeSliderWidth = 85;
            setSlider(mouseX, activeSliderLeft, activeSliderWidth, true);
        } else if (inside(mouseX, mouseY, left + 460, controlsY + 70, 75, 24)) {
            draggingHighlight = true;
            activeSliderLeft = left + 460;
            activeSliderWidth = 75;
            setSlider(mouseX, activeSliderLeft, activeSliderWidth, false);
        } else if (inside(mouseX, mouseY, left + 18, controlsY + 99, 80, 24)) {
            StreamChatMod.CONFIG.hudScale = StreamChatMod.CONFIG.hudScale >= 1.8F ? 0.6F : StreamChatMod.CONFIG.hudScale + 0.1F;
        } else if (inside(mouseX, mouseY, left + 102, controlsY + 99, 75, 24)) {
            waitingForKey = true;
        } else if (inside(mouseX, mouseY, left + 181, controlsY + 99, 52, 24)) {
            adjustColor(16, -1);
        } else if (inside(mouseX, mouseY, left + 237, controlsY + 99, 52, 24)) {
            adjustColor(16, 1);
        } else if (inside(mouseX, mouseY, left + 293, controlsY + 99, 52, 24)) {
            adjustColor(8, -1);
        } else if (inside(mouseX, mouseY, left + 349, controlsY + 99, 52, 24)) {
            adjustColor(8, 1);
        } else if (inside(mouseX, mouseY, left + 405, controlsY + 99, 52, 24)) {
            adjustColor(0, -1);
        } else if (inside(mouseX, mouseY, left + 461, controlsY + 99, 52, 24)) {
            adjustColor(0, 1);
        } else if (inside(mouseX, mouseY, left + 18, controlsY + 151, 140, 35)) {
            dragging = true;
            dragOffsetX = mouseX - StreamChatMod.CONFIG.hudX;
            dragOffsetY = mouseY - StreamChatMod.CONFIG.hudY;
        }
        StreamChatMod.CONFIG.save();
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

    private void adjustColor(int shift, int direction) {
        int color = StreamChatMod.CONFIG.customColor;
        int value = (color >>> shift) & 0xFF;
        value = Math.max(0, Math.min(255, value + direction * 16));
        int mask = 0xFF << shift;
        StreamChatMod.CONFIG.customColor = (color & ~mask) | (value << shift) | 0xFF000000;
        StreamChatMod.CONFIG.colorPreset = 3;
    }

    private void drawSlider(int x, int y, int sliderWidth, int value) {
        fill(x, y, x + sliderWidth, y + 24, 0xFF273443);
        fill(x + 3, y + 10, x + 3 + (sliderWidth - 6) * value / 100, y + 14, 0xFF69C7D4);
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

    private static String hex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    private static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x <= left + width && y >= top && y <= top + height;
    }

    private void drawButton(int left, int top, int width, int height, int color) {
        fill(left, top, left + width, top + height, color);
    }
}
