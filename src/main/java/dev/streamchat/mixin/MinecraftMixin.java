package dev.streamchat.mixin;

import dev.streamchat.StreamChatMod;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void streamchat$onTick(CallbackInfo callbackInfo) {
        if (StreamChatMod.INSTANCE != null) {
            StreamChatMod.INSTANCE.onClientTick((Minecraft) (Object) this);
        }
    }
}
