package dev.streamchat.chat;

import io.github.jwdeveloper.tiktok.api.data.events.TikTokCommentEvent;
import io.github.jwdeveloper.tiktok.api.live.LiveClient;
import io.github.jwdeveloper.tiktok.client.TikTokLive;
import dev.streamchat.StreamChatMod;

public final class TikTokConnection implements PlatformConnection {
    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private final String channel;
    private final StreamChatManager manager;
    private final Object connectionLock = new Object();
    private volatile LiveClient client;
    private volatile boolean closed;
    private volatile String status = "Подключение...";

    public TikTokConnection(String channel, StreamChatManager manager) {
        this.channel = channel;
        this.manager = manager;
    }

    @Override
    public void start() {
        System.setProperty("java.net.useSystemProxies", "true");
        LiveClient built = TikTokLive.newClient(channel)
                .configure(settings -> {
                    settings.setRetryOnConnectionFailure(true);
                    settings.setPrintToConsole(true);
                    settings.getHttpSettings().getHeaders().put("User-Agent", USER_AGENT);
                })
                .onComment((liveClient, event) -> onComment(event))
                .onConnected((liveClient, event) -> {
                    if (!closed && manager.isCurrent(ChatPlatform.TIKTOK, this)) {
                        status = "Подключено";
                        manager.setStatus(ChatPlatform.TIKTOK, this, status);
                        StreamChatMod.sendGameMessage("\u00a7a[StreamChat] TikTok подключён!");
                    }
                })
                .onDisconnected((liveClient, event) -> {
                    status = "Отключено";
                    manager.setStatus(ChatPlatform.TIKTOK, this, status);
                    if (!closed && manager.isCurrent(ChatPlatform.TIKTOK, this)) {
                        StreamChatMod.sendGameMessage("\u00a7e[StreamChat] TikTok отключён.");
                    }
                })
                .onError((liveClient, event) -> {
                    Throwable exception = event.getException();
                    String detail = exception == null ? "Unknown error"
                            : exception.getClass().getSimpleName() + ": " + exception.getMessage();
                    status = "Ошибка: " + detail;
                    manager.setStatus(ChatPlatform.TIKTOK, this, status);
                    if (manager.isCurrent(ChatPlatform.TIKTOK, this)) {
                        StreamChatMod.sendGameMessage("\u00a7c[StreamChat] TikTok: " + detail);
                    }
                })
                .build();
        synchronized (connectionLock) {
            if (closed) {
                return;
            }
            client = built;
            built.connect();
        }
    }

    private void onComment(TikTokCommentEvent event) {
        if (closed || !manager.isCurrent(ChatPlatform.TIKTOK, this)) {
            return;
        }
        String username = event.getUser() == null ? "viewer" : event.getUser().getProfileName();
        if (username == null || username.isEmpty()) {
            username = event.getUser() == null ? "viewer" : event.getUser().getName();
        }
        manager.addMessage(ChatPlatform.TIKTOK, username, event.getText());
    }

    @Override
    public void close() {
        synchronized (connectionLock) {
            closed = true;
            status = "Отключено";
            LiveClient liveClient = client;
            if (liveClient != null) {
                liveClient.disconnect();
            }
        }
    }

    @Override
    public String status() {
        return status;
    }
}
