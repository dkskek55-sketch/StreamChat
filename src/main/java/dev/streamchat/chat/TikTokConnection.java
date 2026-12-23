package dev.streamchat.chat;

import io.github.jwdeveloper.tiktok.api.data.events.TikTokCommentEvent;
import io.github.jwdeveloper.tiktok.api.live.LiveClient;
import io.github.jwdeveloper.tiktok.client.TikTokLive;

public final class TikTokConnection implements PlatformConnection {
    private final String channel;
    private final StreamChatManager manager;
    private final Object connectionLock = new Object();
    private volatile LiveClient client;
    private volatile boolean closed;

    public TikTokConnection(String channel, StreamChatManager manager) {
        this.channel = channel;
        this.manager = manager;
    }

    @Override
    public void start() {
        LiveClient built = TikTokLive.newClient(channel)
                .configure(settings -> settings.setRetryOnConnectionFailure(true))
                .onComment((liveClient, event) -> onComment(event))
                .onConnected((liveClient, event) -> manager.setStatus(ChatPlatform.TIKTOK, "Подключено"))
                .onDisconnected((liveClient, event) -> manager.setStatus(ChatPlatform.TIKTOK, "Отключено"))
                .onError((liveClient, event) -> manager.setStatus(ChatPlatform.TIKTOK, "Ошибка TikTok"))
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
            LiveClient liveClient = client;
            if (liveClient != null) {
                liveClient.disconnect();
            }
        }
    }

    @Override
    public String status() {
        return "Подключено";
    }
}
