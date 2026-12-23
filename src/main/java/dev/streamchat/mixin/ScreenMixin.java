package dev.streamchat.mixin;

import dev.streamchat.StreamChatMod;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "sendChatMessage(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void streamchat$onChat(String message, CallbackInfo callbackInfo) {
        if (StreamChatMod.handleChatCommandFromMixin(message)) {
            callbackInfo.cancel();
        }
    }
}
