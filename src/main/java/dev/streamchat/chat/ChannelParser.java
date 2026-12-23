package dev.streamchat.chat;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChannelParser {
    private static final Pattern TIKTOK = Pattern.compile("(?:^|/)@?([A-Za-z0-9._]+)(?:/live)?/?$");
    private static final Pattern TWITCH = Pattern.compile("(?:^|/)([A-Za-z0-9_]{1,25})/?$");
    private static final Pattern YOUTUBE_ID = Pattern.compile("[A-Za-z0-9_-]{11}");

    private ChannelParser() {
    }

    public static String parse(ChatPlatform platform, String input) {
        if (input == null) {
            return "";
        }
        String value = input.trim();
        if (value.isEmpty()) {
            return "";
        }
        try {
            if (!value.contains("://") && value.contains(".")) {
                value = "https://" + value;
            }
            if (value.startsWith("http://") || value.startsWith("https://")) {
                URI uri = URI.create(value);
                String host = uri.getHost();
                if (host == null) {
                    return "";
                }
                String path = uri.getPath() == null ? "" : uri.getPath();
                switch (platform) {
                    case TIKTOK:
                        if (!host.toLowerCase().contains("tiktok.com")) {
                            return "";
                        }
                        return capture(TIKTOK, path);
                    case TWITCH:
                        if (!host.toLowerCase().contains("twitch.tv")) {
                            return "";
                        }
                        return capture(TWITCH, path);
                    case YOUTUBE:
                        if (!host.toLowerCase().contains("youtube.com") && !host.equalsIgnoreCase("youtu.be")) {
                            return "";
                        }
                        if (host.equalsIgnoreCase("youtu.be")) {
                            return validVideoId(path.replace("/", ""));
                        }
                        if (path.equals("/watch")) {
                            String query = uri.getQuery();
                            if (query != null) {
                                for (String pair : query.split("&")) {
                                    String[] parts = pair.split("=", 2);
                                    if (parts.length == 2 && parts[0].equals("v")) {
                                        return validVideoId(parts[1]);
                                    }
                                }
                            }
                        }
                        if (path.startsWith("/live/")) {
                            return validVideoId(path.substring(6).split("/")[0]);
                        }
                        return "";
                    default:
                        return "";
                }
            }
        } catch (IllegalArgumentException ignored) {
            return "";
        }
        if (platform == ChatPlatform.TIKTOK) {
            return capture(TIKTOK, value);
        }
        if (platform == ChatPlatform.TWITCH) {
            return capture(TWITCH, value);
        }
        return validVideoId(value);
    }

    private static String capture(Pattern pattern, String pathOrName) {
        Matcher matcher = pattern.matcher(pathOrName);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String validVideoId(String value) {
        return YOUTUBE_ID.matcher(value).matches() ? value : "";
    }
}
