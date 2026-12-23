package dev.streamchat.chat;

public interface PlatformConnection {
    void start() throws Exception;
    void close();
    String status();
}
