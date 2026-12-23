package dev.streamchat.mixin;

import dev.streamchat.hud.StreamChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.GameGui")
public abstract class InGameHudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void streamchat$render(float tickDelta, CallbackInfo callbackInfo) {
        StreamChatHud.render();
    }
}
