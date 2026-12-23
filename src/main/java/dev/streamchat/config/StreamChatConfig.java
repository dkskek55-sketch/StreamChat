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
    private static final String[] PRESETS = {"Черный", "Темно-синий", "Красный", "Свой"};
    private static final int[] COLORS = {0xFF080B12, 0xFF071A35, 0xFF3A080D};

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
    public int colorPreset;
    public float hudScale = 1.0F;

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
        messageLimit = integer(properties, "hud.messages", messageLimit, 3, 15);
        fadeSeconds = integer(properties, "hud.fadeSeconds", fadeSeconds, 3, 300);
        backgroundAlpha = integer(properties, "hud.alpha", backgroundAlpha, 0, 100);
        highlight = integer(properties, "hud.highlight", highlight, 0, 100);
        customColor = parseInteger(properties, "hud.customColor", customColor);
        colorPreset = integer(properties, "hud.colorPreset", colorPreset, 0, PRESETS.length - 1);
        try {
            hudScale = Math.max(0.6F, Math.min(1.8F,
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
        properties.setProperty("hud.colorPreset", Integer.toString(colorPreset));
        properties.setProperty("hud.scale", Float.toString(hudScale));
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
        return colorPreset == PRESETS.length - 1 ? customColor : COLORS[colorPreset];
    }

    public int accentColor() {
        switch (colorPreset) {
            case 1: return 0xFF628CFF;
            case 2: return 0xFFFF3B55;
            case 3: return customColor;
            default: return 0xFF00F2EA;
        }
    }

    public String colorPresetName() {
        return PRESETS[colorPreset];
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
