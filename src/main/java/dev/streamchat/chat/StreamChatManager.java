package dev.streamchat.chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.Locale;

public final class StreamChatManager implements AutoCloseable {
    private static final int MAX_MESSAGES = 300;
    private final Deque<ChatMessage> messages = new ConcurrentLinkedDeque<ChatMessage>();
    private volatile ChatMessage pinnedMessage;
    private final ExecutorService workers = Executors.newCachedThreadPool(new ThreadFactory() {
        private int threadNumber;

        @Override
        public synchronized Thread newThread(Runnable task) {
            Thread thread = new Thread(task, "StreamChat-Network-" + (++threadNumber));
            thread.setDaemon(true);
            return thread;
        }
    });
    private final Map<ChatPlatform, PlatformConnection> connections =
            Collections.synchronizedMap(new EnumMap<ChatPlatform, PlatformConnection>(ChatPlatform.class));
    private final Map<ChatPlatform, String> statuses =
            Collections.synchronizedMap(new EnumMap<ChatPlatform, String>(ChatPlatform.class));

    public StreamChatManager() {
        for (ChatPlatform platform : ChatPlatform.values()) {
            statuses.put(platform, "Отключено");
        }
    }

    public synchronized void connect(ChatPlatform platform, String input) {
        disconnect(platform);
        String channel = ChannelParser.parse(platform, input);
        if (channel.isEmpty()) {
            setStatus(platform, "Неверный адрес канала");
            return;
        }
        setStatus(platform, "Подключение...");
        PlatformConnection connection;
        switch (platform) {
            case TIKTOK:
                connection = new TikTokConnection(channel, this);
                break;
            case TWITCH:
                connection = new TwitchConnection(channel, this);
                break;
            case YOUTUBE:
                connection = new YouTubeConnection(channel, this);
                break;
            default:
                throw new IllegalArgumentException("Unsupported platform: " + platform);
        }
        connections.put(platform, connection);
        workers.execute(new Runnable() {
            @Override
            public void run() {
                if (connections.get(platform) != connection) {
                    return;
                }
                try {
                    connection.start();
                    if (connections.get(platform) == connection && connection.status() != null) {
                        setStatus(platform, connection, connection.status());
                    }
                } catch (Exception exception) {
                    if (connections.get(platform) == connection) {
                        String detail = exception.getClass().getSimpleName() + ": " + shortMessage(exception);
                        setStatus(platform, connection, "Ошибка: " + shortMessage(exception));
                        dev.streamchat.StreamChatMod.LOGGER.warn("Unable to connect to {}", platform, exception);
                        dev.streamchat.StreamChatMod.sendGameMessage(
                                "\u00a7c[StreamChat] " + platform.name() + ": " + detail);
                    }
                }
            }
        });
    }

    public synchronized void disconnect(ChatPlatform platform) {
        PlatformConnection connection = connections.remove(platform);
        if (connection != null) {
            connection.close();
        }
        setStatus(platform, "Отключено");
    }

    public boolean isConnected(ChatPlatform platform) {
        PlatformConnection connection = connections.get(platform);
        String status = statuses.get(platform);
        return connection != null && status != null && !status.equals("Отключено")
                && !status.startsWith("Ошибка:");
    }

    public String status(ChatPlatform platform) {
        String status = statuses.get(platform);
        return status == null ? "Отключено" : status;
    }

    public void setStatus(ChatPlatform platform, String status) {
        statuses.put(platform, status);
    }

    public void setStatus(ChatPlatform platform, PlatformConnection connection, String status) {
        if (connections.get(platform) == connection) {
            setStatus(platform, status);
        }
    }

    public boolean isCurrent(ChatPlatform platform, PlatformConnection connection) {
        return connections.get(platform) == connection;
    }

    public synchronized void addMessage(ChatPlatform platform, String username, String text) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        ChatMessage incoming = new ChatMessage(platform, username, text);
        if (incoming.text.trim().isEmpty()) {
            return;
        }
        ChatMessage last = messages.peekLast();
        if (last != null && dev.streamchat.StreamChatMod.CONFIG != null
                && dev.streamchat.StreamChatMod.CONFIG.mergeRepeatedMessages
                && normalize(last.text).equals(normalize(incoming.text))) {
            last.repeat();
            return;
        }
        messages.addLast(incoming);
        while (messages.size() > MAX_MESSAGES) {
            messages.pollFirst();
        }
    }

    private static String normalize(String text) {
        return text.replaceAll("(?U)\\s+", "").toLowerCase(Locale.ROOT);
    }

    public synchronized List<ChatMessage> messages() {
        return new ArrayList<ChatMessage>(messages);
    }

    public ChatMessage pinnedMessage() {
        return pinnedMessage;
    }

    public synchronized boolean togglePinned(ChatMessage message) {
        if (message == null || (message != pinnedMessage && !messages.contains(message))) {
            return false;
        }
        pinnedMessage = pinnedMessage == message ? null : message;
        return true;
    }

    public synchronized boolean containsMessage(ChatMessage message) {
        return message != null && (message == pinnedMessage || messages.contains(message));
    }

    public synchronized void clearMessages() {
        messages.clear();
        pinnedMessage = null;
    }

    public ExecutorService workers() {
        return workers;
    }

    private static String shortMessage(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return exception.getClass().getSimpleName();
        }
        return message.length() > 70 ? message.substring(0, 70) : message;
    }

    @Override
    public void close() {
        for (ChatPlatform platform : ChatPlatform.values()) {
            disconnect(platform);
        }
        workers.shutdown();
    }
}
