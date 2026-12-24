package dev.streamchat.chat;

import dev.streamchat.StreamChatMod;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

public final class TwitchConnection implements PlatformConnection {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final String channel;
    private final StreamChatManager manager;
    private final Object connectionLock = new Object();
    private volatile Socket socket;
    private volatile Thread workerThread;
    private volatile boolean closed;
    private volatile String status = "Подключение...";

    public TwitchConnection(String channel, StreamChatManager manager) {
        this.channel = channel;
        this.manager = manager;
    }

    @Override
    public void start() throws Exception {
        if (closed) {
            return;
        }
        workerThread = Thread.currentThread();
        Socket activeSocket = new Socket();
        synchronized (connectionLock) {
            if (closed) {
                return;
            }
            socket = activeSocket;
        }
        try {
            activeSocket.connect(new InetSocketAddress("irc.chat.twitch.tv", 6667), 10000);
            activeSocket.setKeepAlive(true);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(activeSocket.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(activeSocket.getOutputStream(), StandardCharsets.UTF_8));
            String nick = "justinfan" + (100000 + RANDOM.nextInt(900000));
            send(writer, "CAP REQ :twitch.tv/tags twitch.tv/commands");
            send(writer, "PASS SCHMOOPIIE");
            send(writer, "NICK " + nick);
            send(writer, "JOIN #" + channel);
            manager.setStatus(ChatPlatform.TWITCH, this, "Подключено");
            status = "Подключено";

            String line;
            while (!closed && (line = reader.readLine()) != null) {
                if (line.startsWith("PING")) {
                    send(writer, "PONG" + line.substring(4));
                    continue;
                }
                addMessage(line);
            }
        } finally {
            status = "Отключено";
            manager.setStatus(ChatPlatform.TWITCH, this, status);
            try {
                activeSocket.close();
            } finally {
                synchronized (connectionLock) {
                    if (socket == activeSocket) {
                        socket = null;
                    }
                }
            }
        }
    }

    private static void send(BufferedWriter writer, String line) throws IOException {
        writer.write(line);
        writer.write("\r\n");
        writer.flush();
    }

    private void addMessage(String line) {
        if (closed || !manager.isCurrent(ChatPlatform.TWITCH, this)) {
            return;
        }
        int command = line.indexOf(" PRIVMSG #");
        if (command < 0) {
            return;
        }
        int prefixStart = line.startsWith("@") ? line.indexOf(" :") + 2 : 1;
        int prefixEnd = line.indexOf('!', prefixStart);
        int messageStart = line.indexOf(" :", command);
        if (prefixStart > 0 && prefixEnd > prefixStart && messageStart >= 0) {
            manager.addMessage(ChatPlatform.TWITCH, line.substring(prefixStart, prefixEnd),
                    line.substring(messageStart + 2));
        }
    }

    @Override
    public void close() {
        closed = true;
        status = "Отключено";
        Socket activeSocket = socket;
        if (activeSocket != null) {
            try {
                activeSocket.close();
            } catch (IOException exception) {
                StreamChatMod.LOGGER.debug("Unable to close Twitch socket", exception);
            }
        }
        Thread activeWorker = workerThread;
        if (activeWorker != null) {
            activeWorker.interrupt();
        }
    }

    @Override
    public String status() {
        return status;
    }
}
