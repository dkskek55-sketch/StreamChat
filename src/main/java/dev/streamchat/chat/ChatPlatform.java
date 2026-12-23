package dev.streamchat.chat;

public enum ChatPlatform {
    TIKTOK("tt", "[TT]", 0xFF00F2EA, 0xFFFF0050),
    TWITCH("tw", "[TW]", 0xFF9146FF, 0xFF9146FF),
    YOUTUBE("yt", "[YT]", 0xFFFF0033, 0xFFFF0033);

    public final String command;
    public final String badge;
    public final int color;
    public final int secondaryColor;

    ChatPlatform(String command, String badge, int color, int secondaryColor) {
        this.command = command;
        this.badge = badge;
        this.color = color;
        this.secondaryColor = secondaryColor;
    }

    public static ChatPlatform fromCommand(String command) {
        for (ChatPlatform platform : values()) {
            if (platform.command.equalsIgnoreCase(command)) {
                return platform;
            }
        }
        return null;
    }
}
