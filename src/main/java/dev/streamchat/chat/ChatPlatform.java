package dev.streamchat.chat;

public enum ChatPlatform {
    TIKTOK("tt", "[TT]", 0xFFFF4FA3),
    TWITCH("tw", "[TW]", 0xFFB58BFF),
    YOUTUBE("yt", "[YT]", 0xFFFF5555);

    public final String command;
    public final String badge;
    public final int color;

    ChatPlatform(String command, String badge, int color) {
        this.command = command;
        this.badge = badge;
        this.color = color;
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
