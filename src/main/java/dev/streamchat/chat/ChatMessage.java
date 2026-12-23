package dev.streamchat.chat;

public final class ChatMessage {
    public final ChatPlatform platform;
    public final String username;
    public final String text;
    public final long receivedAt;

    public ChatMessage(ChatPlatform platform, String username, String text) {
        this.platform = platform;
        this.username = clean(username, 32);
        this.text = clean(text, 300);
        this.receivedAt = System.currentTimeMillis();
    }

    private static String clean(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(Math.min(value.length(), maxLength));
        for (int i = 0; i < value.length() && result.length() < maxLength; i++) {
            char character = value.charAt(i);
            if (character >= 0x20 && character != 0x7F && character != '\u00a7') {
                result.append(character);
            }
        }
        return result.toString();
    }
}
