package dev.streamchat.chat;

import dev.streamchat.config.StreamChatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.text.LiteralText;

public final class ChatCommand {
    private ChatCommand() {
    }

    public static boolean execute(String message, StreamChatManager manager,
                                  StreamChatConfig config, Minecraft client) {
        if (message == null || (!message.equals("/streamchat") && !message.startsWith("/streamchat "))
                || manager == null || config == null) {
            return false;
        }
        String[] arguments = message.trim().split("\\s+", 3);
        if (arguments.length == 2 && arguments[1].equalsIgnoreCase("toggle")) {
            config.hudEnabled = !config.hudEnabled;
            config.save();
            send(client, "HUD " + (config.hudEnabled ? "включен" : "выключен"));
            return true;
        }
        if (arguments.length == 3) {
            ChatPlatform platform = ChatPlatform.fromCommand(arguments[1]);
            if (platform != null) {
                config.setChannel(platform, arguments[2]);
                config.setEnabled(platform, true);
                config.save();
                manager.connect(platform, arguments[2]);
                send(client, "Подключение " + platform.name() + ": " + arguments[2]);
                return true;
            }
        }
        send(client, "Использование: /streamchat tt|tw|yt <канал или ссылка> | /streamchat toggle");
        return true;
    }

    private static void send(Minecraft client, String message) {
        if (client != null && client.player != null) {
            client.player.sendMessage(new LiteralText("\u00a7b[StreamChat] \u00a7f" + message));
        }
    }
}
