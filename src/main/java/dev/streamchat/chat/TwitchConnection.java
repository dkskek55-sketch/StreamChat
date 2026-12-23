package dev.streamchat.chat;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.security.SecureRandom;

public final class TwitchConnection implements PlatformConnection {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final String channel;
    private final StreamChatManager manager;
    private final Object connectionLock = new Object();
    private volatile WebSocketClient socket;
    private volatile boolean closed;

    public TwitchConnection(String channel, StreamChatManager manager) {
        this.channel = channel;
        this.manager = manager;
    }

    @Override
    public void start() throws Exception {
        final String nick = "justinfan" + (10000 + RANDOM.nextInt(90000));
        WebSocketClient client = new WebSocketClient(new URI("wss://irc-ws.chat.twitch.tv:443")) {
            @Override
            public void onOpen(ServerHandshake handshake) {
                send("CAP REQ :twitch.tv/tags twitch.tv/commands");
                send("PASS SCHMOOPIIE");
                send("NICK " + nick);
                send("JOIN #" + channel);
                manager.setStatus(ChatPlatform.TWITCH, "Подключено");
            }

            @Override
            public void onMessage(String line) {
                if (line.startsWith("PING")) {
                    send("PONG" + line.substring(4));
                    return;
                }
                int command = line.indexOf(" PRIVMSG #");
                if (command < 0) {
                    return;
                }
                int prefixStart = line.startsWith("@") ? line.indexOf(" :") + 2 : 1;
                int prefixEnd = line.indexOf('!', prefixStart);
                int messageStart = line.indexOf(" :", command);
                if (prefixEnd > prefixStart && messageStart >= 0) {
                    manager.addMessage(ChatPlatform.TWITCH, line.substring(prefixStart, prefixEnd),
                            line.substring(messageStart + 2));
                }
            }

            @Override
            public void onClose(int code, String reason, boolean remote) {
                manager.setStatus(ChatPlatform.TWITCH, "Отключено");
            }

            @Override
            public void onError(Exception exception) {
                manager.setStatus(ChatPlatform.TWITCH, "Ошибка соединения");
                dev.streamchat.StreamChatMod.LOGGER.warn("Twitch WebSocket error", exception);
            }
        };
        synchronized (connectionLock) {
            if (closed) {
                return;
            }
            socket = client;
            client.connect();
        }
        while (!closed && !client.isClosed() && !client.isOpen()) {
            Thread.sleep(100L);
        }
    }

    @Override
    public void close() {
        synchronized (connectionLock) {
            closed = true;
            WebSocketClient client = socket;
            if (client != null) {
                client.close();
            }
        }
    }

    @Override
    public String status() {
        WebSocketClient client = socket;
        return client != null && client.isOpen() ? "Подключено" : "Подключение...";
    }
}
