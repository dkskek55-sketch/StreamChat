package dev.streamchat.chat;

public final class ChatMessage {
    public final ChatPlatform platform;
    public final String username;
    public final String text;
    public final long receivedAt;
    public final long spawnTime;
    public volatile long lastReceivedAt;
    public volatile int repeats = 1;

    public ChatMessage(ChatPlatform platform, String username, String text) {
        if (platform == null) {
            throw new IllegalArgumentException("Chat platform cannot be null");
        }
        this.platform = platform;
        this.username = clean(username, 32, false);
        this.text = clean(text, 300, true);
        this.receivedAt = System.currentTimeMillis();
        this.spawnTime = receivedAt;
        this.lastReceivedAt = receivedAt;
    }

    public void repeat() {
        repeats++;
        lastReceivedAt = System.currentTimeMillis();
    }

    private static String clean(String value, int maxLength, boolean preserveNewlines) {
        if (value == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(Math.min(value.length(), maxLength));
        for (int i = 0; i < value.length() && result.length() < maxLength; i++) {
            char character = value.charAt(i);
            if (Character.isHighSurrogate(character)) {
                if (i + 1 < value.length() && Character.isLowSurrogate(value.charAt(i + 1))
                        && result.length() + 2 <= maxLength) {
                    result.append(character).append(value.charAt(++i));
                }
            } else if (Character.isLowSurrogate(character) || character == '\u00a7') {
                continue;
            } else if (character == '\n' && preserveNewlines) {
                result.append(character);
            } else if (character == '\t') {
                result.append(' ');
            } else if (character >= 0x20 && character != 0x7F && character != '\r') {
                result.append(character);
            }
        }
        return result.toString();
    }
}
