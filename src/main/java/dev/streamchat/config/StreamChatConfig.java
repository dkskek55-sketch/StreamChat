package dev.streamchat.config;

import dev.streamchat.chat.ChatPlatform;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public final class StreamChatConfig {
    private static final String[] PRESETS = {
            "Черный неон", "Темно-синий", "Киберпанк", "Рубиновый", "Изумрудный", "Стекло"
    };
    private static final int[] BACKGROUNDS = {
            0xFF080B12, 0xFF071A35, 0xFF180A2A, 0xFF26080F, 0xFF071E18, 0xFF101A28
    };
    private static final int[] ACCENTS = {
            0xFF00F2EA, 0xFF628CFF, 0xFFC850FF, 0xFFFF3158, 0xFF37F0A3, 0xFF00F2EA
    };

    public String tiktokChannel = "";
    public String twitchChannel = "";
    public String youtubeChannel = "";
    public boolean tiktokEnabled;
    public boolean twitchEnabled;
    public boolean youtubeEnabled;
    public boolean hudEnabled = true;
    public int openSettingsKey = 23;
    public int hudX = 12;
    public int hudY = 40;
    public int messageLimit = 8;
    public int fadeSeconds = 30;
    public int backgroundAlpha = 68;
    public int highlight = 45;
    public int customColor = 0xFF080B12;
    public int neonColor = 0xFF00F2EA;
    public int colorPreset;
    public float hudScale = 1.0F;
    public int hudWidth = 270;
    public int lineSpacing;
    public int cornerRadius = 10;
    public boolean customFont;
    public boolean usernameBold;
    public boolean messageBold;

    private final File file;

    private StreamChatConfig(File file) {
        this.file = file;
    }

    public static StreamChatConfig load() {
        File directory = new File(Minecraft.getInstance().gameDir, "config");
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IllegalStateException("Unable to create StreamChat config directory: " + directory);
        }
        StreamChatConfig config = new StreamChatConfig(new File(directory, "streamchat.properties"));
        config.read();
        return config;
    }

    private void read() {
        if (!file.isFile()) {
            save();
            return;
        }
        Properties properties = new Properties();
        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to read " + file, exception);
        }
        tiktokChannel = properties.getProperty("tiktok.channel", tiktokChannel);
        twitchChannel = properties.getProperty("twitch.channel", twitchChannel);
        youtubeChannel = properties.getProperty("youtube.channel", youtubeChannel);
        tiktokEnabled = bool(properties, "tiktok.enabled", tiktokEnabled);
        twitchEnabled = bool(properties, "twitch.enabled", twitchEnabled);
        youtubeEnabled = bool(properties, "youtube.enabled", youtubeEnabled);
        hudEnabled = bool(properties, "hud.enabled", hudEnabled);
        openSettingsKey = integer(properties, "key.settings", openSettingsKey, 1, 255);
        hudX = integer(properties, "hud.x", hudX, 0, 10000);
        hudY = integer(properties, "hud.y", hudY, 0, 10000);
        messageLimit = integer(properties, "hud.messages", messageLimit, 3, 25);
        fadeSeconds = integer(properties, "hud.fadeSeconds", fadeSeconds, 3, 300);
        backgroundAlpha = integer(properties, "hud.alpha", backgroundAlpha, 0, 100);
        highlight = integer(properties, "hud.highlight", highlight, 0, 100);
        customColor = parseInteger(properties, "hud.customColor", customColor);
        neonColor = parseInteger(properties, "hud.neonColor", neonColor);
        colorPreset = integer(properties, "hud.colorPreset", colorPreset, 0, PRESETS.length - 1);
        if (!properties.containsKey("hud.neonColor")) {
            int legacyPreset = parseInteger(properties, "hud.colorPreset", 0);
            if (legacyPreset == 1) {
                customColor = BACKGROUNDS[1];
                neonColor = ACCENTS[1];
            } else if (legacyPreset == 2) {
                customColor = BACKGROUNDS[3];
                neonColor = ACCENTS[3];
            } else if (legacyPreset == 3) {
                neonColor = customColor;
            } else {
                customColor = BACKGROUNDS[0];
                neonColor = ACCENTS[0];
            }
            colorPreset = Math.max(0, Math.min(PRESETS.length - 1, legacyPreset));
        }
        hudWidth = integer(properties, "hud.width", hudWidth, 150, 600);
        lineSpacing = integer(properties, "hud.lineSpacing", lineSpacing, 0, 10);
        cornerRadius = integer(properties, "hud.cornerRadius", cornerRadius, 0, 20);
        customFont = bool(properties, "hud.customFont", customFont);
        usernameBold = bool(properties, "hud.usernameBold", usernameBold);
        messageBold = bool(properties, "hud.messageBold", messageBold);
        try {
            hudScale = Math.max(0.5F, Math.min(2.5F,
                    Float.parseFloat(properties.getProperty("hud.scale", Float.toString(hudScale)))));
        } catch (NumberFormatException exception) {
            hudScale = 1.0F;
        }
    }

    public synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("tiktok.channel", tiktokChannel);
        properties.setProperty("twitch.channel", twitchChannel);
        properties.setProperty("youtube.channel", youtubeChannel);
        properties.setProperty("tiktok.enabled", Boolean.toString(tiktokEnabled));
        properties.setProperty("twitch.enabled", Boolean.toString(twitchEnabled));
        properties.setProperty("youtube.enabled", Boolean.toString(youtubeEnabled));
        properties.setProperty("hud.enabled", Boolean.toString(hudEnabled));
        properties.setProperty("key.settings", Integer.toString(openSettingsKey));
        properties.setProperty("hud.x", Integer.toString(hudX));
        properties.setProperty("hud.y", Integer.toString(hudY));
        properties.setProperty("hud.messages", Integer.toString(messageLimit));
        properties.setProperty("hud.fadeSeconds", Integer.toString(fadeSeconds));
        properties.setProperty("hud.alpha", Integer.toString(backgroundAlpha));
        properties.setProperty("hud.highlight", Integer.toString(highlight));
        properties.setProperty("hud.customColor", Integer.toString(customColor));
        properties.setProperty("hud.neonColor", Integer.toString(neonColor));
        properties.setProperty("hud.colorPreset", Integer.toString(colorPreset));
        properties.setProperty("hud.scale", Float.toString(hudScale));
        properties.setProperty("hud.width", Integer.toString(hudWidth));
        properties.setProperty("hud.lineSpacing", Integer.toString(lineSpacing));
        properties.setProperty("hud.cornerRadius", Integer.toString(cornerRadius));
        properties.setProperty("hud.customFont", Boolean.toString(customFont));
        properties.setProperty("hud.usernameBold", Boolean.toString(usernameBold));
        properties.setProperty("hud.messageBold", Boolean.toString(messageBold));
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            properties.store(writer, "StreamChat settings");
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to save " + file, exception);
        }
    }

    public String channel(ChatPlatform platform) {
        switch (platform) {
            case TIKTOK: return tiktokChannel;
            case TWITCH: return twitchChannel;
            case YOUTUBE: return youtubeChannel;
            default: throw new IllegalArgumentException("Unknown platform " + platform);
        }
    }

    public void setChannel(ChatPlatform platform, String channel) {
        switch (platform) {
            case TIKTOK: tiktokChannel = channel; break;
            case TWITCH: twitchChannel = channel; break;
            case YOUTUBE: youtubeChannel = channel; break;
            default: throw new IllegalArgumentException("Unknown platform " + platform);
        }
    }

    public boolean enabled(ChatPlatform platform) {
        switch (platform) {
            case TIKTOK: return tiktokEnabled;
            case TWITCH: return twitchEnabled;
            case YOUTUBE: return youtubeEnabled;
            default: throw new IllegalArgumentException("Unknown platform " + platform);
        }
    }

    public void setEnabled(ChatPlatform platform, boolean enabled) {
        switch (platform) {
            case TIKTOK: tiktokEnabled = enabled; break;
            case TWITCH: twitchEnabled = enabled; break;
            case YOUTUBE: youtubeEnabled = enabled; break;
            default: throw new IllegalArgumentException("Unknown platform " + platform);
        }
    }

    public int backgroundColor() {
        return customColor;
    }

    public int accentColor() {
        return neonColor;
    }

    public String colorPresetName() {
        return PRESETS[colorPreset];
    }

    public static int colorPresetCount() {
        return PRESETS.length;
    }

    public static String colorPresetName(int index) {
        return PRESETS[index];
    }

    public static int colorPresetBackground(int index) {
        return BACKGROUNDS[index];
    }

    public static int colorPresetAccent(int index) {
        return ACCENTS[index];
    }

    public void selectColorPreset(int index) {
        int preset = Math.max(0, Math.min(PRESETS.length - 1, index));
        colorPreset = preset;
        customColor = BACKGROUNDS[preset];
        neonColor = ACCENTS[preset];
        if (preset == PRESETS.length - 1) {
            backgroundAlpha = 38;
        }
    }

    public void setCustomBackground(int color) {
        customColor = 0xFF000000 | (color & 0x00FFFFFF);
        colorPreset = 0;
    }

    public void setCustomNeon(int color) {
        neonColor = 0xFF000000 | (color & 0x00FFFFFF);
        colorPreset = 0;
    }

    private static boolean bool(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int parseInteger(Properties properties, String key, int fallback) {
        try {
            return Integer.parseInt(properties.getProperty(key, Integer.toString(fallback)));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static int integer(Properties properties, String key, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(properties.getProperty(key, Integer.toString(fallback)))));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
