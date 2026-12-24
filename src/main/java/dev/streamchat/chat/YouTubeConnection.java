package dev.streamchat.chat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class YouTubeConnection implements PlatformConnection {
    private static final Pattern API_KEY = Pattern.compile("\"INNERTUBE_API_KEY\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern CLIENT_VERSION = Pattern.compile("\"INNERTUBE_CLIENT_VERSION\"\\s*:\\s*\"([^\"]+)\"");
    private final String videoId;
    private final StreamChatManager manager;
    private volatile boolean running;
    private volatile boolean closed;
    private volatile String status = "Подключение...";
    private volatile Thread workerThread;
    private volatile HttpURLConnection activeRequest;

    public YouTubeConnection(String videoId, StreamChatManager manager) {
        this.videoId = videoId;
        this.manager = manager;
    }

    @Override
    public void start() throws Exception {
        running = !closed;
        workerThread = Thread.currentThread();
        try {
            String html = requestText("https://www.youtube.com/watch?v=" + videoId, null);
            String apiKey = match(API_KEY, html);
            String version = match(CLIENT_VERSION, html);
            JsonObject page = parseInitialData(html);
            String continuation = findInitialContinuation(page);
            if (!running) {
                return;
            }
            if (apiKey.isEmpty() || continuation.isEmpty()) {
                throw new IllegalStateException("Стрим оффлайн или live chat отключён");
            }
            if (version.isEmpty()) {
                version = "2.20250101.00.00";
            }
            status = "Подключено";
            manager.setStatus(ChatPlatform.YOUTUBE, this, status);

            while (running && continuation.length() > 0) {
                JsonObject body = new JsonObject();
                JsonObject context = new JsonObject();
                JsonObject client = new JsonObject();
                client.addProperty("clientName", "WEB");
                client.addProperty("clientVersion", version);
                context.add("client", client);
                body.add("context", context);
                body.addProperty("continuation", continuation);
                JsonObject response = new JsonParser().parse(requestText(
                        "https://www.youtube.com/youtubei/v1/live_chat/get_live_chat?key=" + apiKey,
                        body.toString())).getAsJsonObject();
                extractMessages(response);
                continuation = findNextContinuation(response);
                if (continuation.isEmpty()) {
                    throw new IllegalStateException("YouTube не вернул следующий токен чата");
                }
                Thread.sleep(findPollDelay(response));
            }
        } finally {
            if (workerThread == Thread.currentThread()) {
                workerThread = null;
            }
        }
    }

    private void extractMessages(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            if (element != null && element.isJsonArray()) {
                for (JsonElement item : element.getAsJsonArray()) {
                    extractMessages(item);
                }
            }
            return;
        }
        JsonObject object = element.getAsJsonObject();
        if (object.has("liveChatTextMessageRenderer")) {
            addRenderedMessage(object.getAsJsonObject("liveChatTextMessageRenderer"));
        }
        for (String key : object.keySet()) {
            extractMessages(object.get(key));
        }
    }

    private void addRenderedMessage(JsonObject renderer) {
        if (!running || !manager.isCurrent(ChatPlatform.YOUTUBE, this)) {
            return;
        }
        String author = simpleText(renderer.get("authorName"));
        String message = text(renderer.get("message"));
        if (!message.isEmpty()) {
            manager.addMessage(ChatPlatform.YOUTUBE, author.isEmpty() ? "viewer" : author, message);
        }
    }

    private String findInitialContinuation(JsonObject data) {
        JsonElement renderer = findValue(data, "liveChatRenderer");
        return renderer == null ? "" : findContinuationInRenderer(renderer);
    }

    private String findContinuationInRenderer(JsonElement renderer) {
        JsonElement continuations = findValue(renderer, "continuations");
        if (continuations == null || !continuations.isJsonArray()) {
            return "";
        }
        for (JsonElement item : continuations.getAsJsonArray()) {
            JsonElement token = findValue(item, "continuation");
            if (token != null && token.isJsonPrimitive()) {
                return token.getAsString();
            }
        }
        return "";
    }

    private String findNextContinuation(JsonObject response) {
        JsonElement continuation = findValue(response, "continuation");
        return continuation == null || !continuation.isJsonPrimitive() ? "" : continuation.getAsString();
    }

    private long findPollDelay(JsonObject response) {
        JsonElement timeout = findValue(response, "timeoutMs");
        if (timeout == null || !timeout.isJsonPrimitive()) {
            return 3000L;
        }
        return Math.max(1000L, Math.min(15000L, timeout.getAsLong()));
    }

    private static JsonElement findValue(JsonElement root, String key) {
        if (root == null) {
            return null;
        }
        if (root.isJsonObject()) {
            JsonObject object = root.getAsJsonObject();
            if (object.has(key)) {
                return object.get(key);
            }
            for (String child : object.keySet()) {
                JsonElement found = findValue(object.get(child), key);
                if (found != null) {
                    return found;
                }
            }
        } else if (root.isJsonArray()) {
            for (JsonElement child : root.getAsJsonArray()) {
                JsonElement found = findValue(child, key);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static String simpleText(JsonElement element) {
        JsonElement text = findValue(element, "simpleText");
        return text != null && text.isJsonPrimitive() ? text.getAsString() : "";
    }

    private static String text(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return "";
        }
        JsonObject object = element.getAsJsonObject();
        if (object.has("simpleText")) {
            return object.get("simpleText").getAsString();
        }
        StringBuilder result = new StringBuilder();
        JsonArray runs = object.has("runs") ? object.getAsJsonArray("runs") : new JsonArray();
        for (JsonElement run : runs) {
            JsonObject item = run.getAsJsonObject();
            if (item.has("text")) {
                result.append(item.get("text").getAsString());
            } else if (item.has("emoji")) {
                JsonElement shortcut = findValue(item.get("emoji"), "shortcuts");
                if (shortcut != null && shortcut.isJsonArray() && shortcut.getAsJsonArray().size() > 0) {
                    result.append(shortcut.getAsJsonArray().get(0).getAsString());
                }
            }
        }
        return result.toString();
    }

    private static JsonObject parseInitialData(String html) {
        String marker = "ytInitialData";
        int markerIndex = html.indexOf(marker);
        if (markerIndex < 0) {
            throw new IllegalStateException("YouTube returned no initial data");
        }
        int start = html.indexOf('{', markerIndex);
        if (start < 0) {
            throw new IllegalStateException("Invalid YouTube page data");
        }
        boolean quoted = false;
        boolean escaped = false;
        int depth = 0;
        for (int i = start; i < html.length(); i++) {
            char character = html.charAt(i);
            if (quoted) {
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == '"') {
                    quoted = false;
                }
            } else if (character == '"') {
                quoted = true;
            } else if (character == '{') {
                depth++;
            } else if (character == '}' && --depth == 0) {
                return new JsonParser().parse(html.substring(start, i + 1)).getAsJsonObject();
            }
        }
        throw new IllegalStateException("Incomplete YouTube page data");
    }

    private static String match(Pattern pattern, String input) {
        Matcher matcher = pattern.matcher(input);
        return matcher.find() ? matcher.group(1) : "";
    }

    private String requestText(String address, String body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        activeRequest = connection;
        try {
            if (!running) {
                throw new InterruptedException("YouTube connection was closed");
            }
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131 Safari/537.36");
            connection.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
            if (body != null) {
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setRequestProperty("Origin", "https://www.youtube.com");
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(bytes);
                }
            }
            InputStream responseStream = connection.getResponseCode() >= 400
                    ? connection.getErrorStream() : connection.getInputStream();
            if (responseStream == null) {
                throw new IllegalStateException("YouTube request failed with HTTP " + connection.getResponseCode());
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            try (InputStream input = responseStream) {
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
            if (activeRequest == connection) {
                activeRequest = null;
            }
        }
    }

    @Override
    public void close() {
        closed = true;
        running = false;
        status = "Отключено";
        manager.setStatus(ChatPlatform.YOUTUBE, this, status);
        HttpURLConnection request = activeRequest;
        if (request != null) {
            request.disconnect();
        }
        Thread thread = workerThread;
        if (thread != null) {
            thread.interrupt();
        }
    }

    @Override
    public String status() {
        return status;
    }
}
