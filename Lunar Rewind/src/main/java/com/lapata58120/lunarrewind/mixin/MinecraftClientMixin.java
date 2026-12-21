package com.lapata58120.lunarrewind.mixin;

import com.lapata58120.lunarrewind.LunarRewindClient;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void lunarrewind$captureFrame(boolean tick, CallbackInfo ci) {
        if (LunarRewindClient.recorder() != null) {
            LunarRewindClient.recorder().onFrameRendered((MinecraftClient) (Object) this);
        }
    }
}
