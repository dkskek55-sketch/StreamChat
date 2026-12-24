package dev.streamchat.config;

import dev.streamchat.chat.ChatPlatform;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Properties;

public final class StreamChatConfig {
    private static final String[] PRESETS = {
            "Черный неон", "Темно-синий", "Киберпанк-фиолетовый", "Рубиновый красный",
            "Изумрудный", "Прозрачное стекло", "Свой"
    };
    private static final int[] COLORS = {
            0xFF080B12, 0xFF071A35, 0xFF170B29, 0xFF3A080D, 0xFF06251D, 0xFF14232D
    };
    private static final int[] ACCENTS = {
            0xFF00F2EA, 0xFF628CFF, 0xFFCE55FF, 0xFFFF3B55, 0xFF35E6A1, 0xFF8DEBFF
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
    public int colorPreset;
    public float hudScale = 1.0F;
    public int hudWidth = 270;
    public int lineSpacing = 0;
    public int cornerRadius = 10;
    public int fontScalePercent = 100;
    public boolean customFont;
    public boolean usernameBold;
    public boolean messageBold;
    public boolean chromaNeon;
    public boolean mergeRepeatedMessages = true;
    public int backgroundColorCustom = 0xFF080B12;
    public int neonColor = 0xFF00F2EA;

    private final File file;

    private StreamChatConfig(File file) {
        this.file = file;
    }

    public static StreamChatConfig load() {
        File directory = new File(Minecraft.getInstance().gameDir, "config");
        if (!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory()) {
            dev.streamchat.StreamChatMod.LOGGER.error("Unable to create StreamChat config directory: {}", directory);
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
        } catch (IOException | IllegalArgumentException exception) {
            dev.streamchat.StreamChatMod.LOGGER.error(
                    "Unable to read StreamChat config {}; restoring defaults", file, exception);
            File backup = new File(file.getParentFile(), file.getName() + ".corrupt-" + System.currentTimeMillis());
            try {
                Files.move(file.toPath(), backup.toPath());
            } catch (IOException backupException) {
                dev.streamchat.StreamChatMod.LOGGER.warn(
                        "Could not preserve corrupt StreamChat config at {}", backup, backupException);
            }
            save();
            return;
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
        int storedPreset = integer(properties, "hud.colorPreset", colorPreset, 0, 3);
        boolean hasCustomBackground = properties.containsKey("hud.backgroundColor");
        boolean hasCustomNeon = properties.containsKey("hud.neonColor");
        if (!hasCustomBackground && !hasCustomNeon) {
            colorPreset = storedPreset == 2 ? 3 : storedPreset == 3 ? 6 : storedPreset;
        } else {
            colorPreset = integer(properties, "hud.colorPreset", colorPreset, 0, PRESETS.length - 1);
        }
        hudWidth = integer(properties, "hud.width", hudWidth, 150, 600);
        lineSpacing = integer(properties, "hud.lineSpacing", lineSpacing, 0, 10);
        cornerRadius = integer(properties, "hud.cornerRadius", cornerRadius, 0, 20);
        fontScalePercent = integer(properties, "hud.fontScalePercent", fontScalePercent, 50, 250);
        customFont = bool(properties, "hud.customFont", customFont);
        usernameBold = bool(properties, "hud.usernameBold", usernameBold);
        messageBold = bool(properties, "hud.messageBold", messageBold);
        chromaNeon = bool(properties, "hud.chromaNeon", chromaNeon);
        mergeRepeatedMessages = bool(properties, "hud.mergeRepeatedMessages", mergeRepeatedMessages);
        int legacyColor = storedPreset < 2 ? COLORS[storedPreset] :
                storedPreset == 2 ? COLORS[3] : customColor;
        int legacyAccent = storedPreset < 2 ? ACCENTS[storedPreset] :
                storedPreset == 2 ? ACCENTS[3] : customColor;
        backgroundColorCustom = parseInteger(properties, "hud.backgroundColor", legacyColor);
        neonColor = parseInteger(properties, "hud.neonColor", legacyAccent);
        try {
            float loadedScale = Float.parseFloat(properties.getProperty("hud.scale", Float.toString(hudScale)));
            hudScale = Float.isNaN(loadedScale) || Float.isInfinite(loadedScale)
                    ? 1.0F : Math.max(0.6F, Math.min(1.8F, loadedScale));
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
        properties.setProperty("hud.width", Integer.toString(hudWidth));
        properties.setProperty("hud.lineSpacing", Integer.toString(lineSpacing));
        properties.setProperty("hud.cornerRadius", Integer.toString(cornerRadius));
        properties.setProperty("hud.fontScalePercent", Integer.toString(fontScalePercent));
        properties.setProperty("hud.customFont", Boolean.toString(customFont));
        properties.setProperty("hud.usernameBold", Boolean.toString(usernameBold));
        properties.setProperty("hud.messageBold", Boolean.toString(messageBold));
        properties.setProperty("hud.chromaNeon", Boolean.toString(chromaNeon));
        properties.setProperty("hud.mergeRepeatedMessages", Boolean.toString(mergeRepeatedMessages));
        properties.setProperty("hud.backgroundColor", Integer.toString(backgroundColorCustom));
        properties.setProperty("hud.neonColor", Integer.toString(neonColor));
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            properties.store(writer, "StreamChat settings");
        } catch (IOException exception) {
            dev.streamchat.StreamChatMod.LOGGER.error("Unable to save StreamChat config {}", file, exception);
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
        String safeChannel = channel == null ? "" : channel;
        switch (platform) {
            case TIKTOK: tiktokChannel = safeChannel; break;
            case TWITCH: twitchChannel = safeChannel; break;
            case YOUTUBE: youtubeChannel = safeChannel; break;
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
        return backgroundColorCustom;
    }

    public int accentColor() {
        return neonColor;
    }

    public String colorPresetName() {
        return PRESETS[colorPreset];
    }

    private static boolean bool(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        return fallback;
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
