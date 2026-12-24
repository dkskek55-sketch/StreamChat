package dev.streamchat;

import dev.streamchat.chat.ChatCommand;
import dev.streamchat.chat.StreamChatManager;
import dev.streamchat.config.StreamChatConfig;
import dev.streamchat.gui.StreamChatScreen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.text.LiteralText;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;

public final class StreamChatMod implements ClientModInitializer {
    public static final Logger LOGGER = LogManager.getLogger("StreamChat");
    public static StreamChatMod INSTANCE;
    public static StreamChatConfig CONFIG;
    public static StreamChatManager CHAT;

    private boolean keyWasDown;

    @Override
    public void onInitializeClient() {
        INSTANCE = this;
        CONFIG = StreamChatConfig.load();
        CHAT = new StreamChatManager();
        LOGGER.info("StreamChat initialized");
    }

    public void onClientTick(Minecraft client) {
        if (client == null || CONFIG == null) {
            return;
        }
        int key = CONFIG.openSettingsKey;
        boolean keyDown = key > 0 && Keyboard.isKeyDown(key);
        if (keyDown && !keyWasDown && client.screen == null) {
            client.openScreen(new StreamChatScreen());
        }
        keyWasDown = keyDown;
    }

    public boolean handleChatCommand(String message) {
        if (CHAT == null || CONFIG == null) {
            return false;
        }
        return ChatCommand.execute(message, CHAT, CONFIG, Minecraft.getInstance());
    }

    public static boolean handleChatCommandFromMixin(String message) {
        if (INSTANCE == null || CHAT == null || CONFIG == null) {
            return false;
        }
        return INSTANCE.handleChatCommand(message);
    }

    public static void sendGameMessage(String formattedMessage) {
        Minecraft client = Minecraft.getInstance();
        client.executeTask(() -> {
            if (client.player != null) {
                client.player.sendMessage(new LiteralText(formattedMessage));
            }
        });
    }

    public void shutdown() {
        if (CHAT != null) {
            CHAT.close();
        }
    }
}
