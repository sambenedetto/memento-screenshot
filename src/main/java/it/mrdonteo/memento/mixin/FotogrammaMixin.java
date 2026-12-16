package it.mrdonteo.memento.mixin;

import it.mrdonteo.memento.Scatti;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class FotogrammaMixin {
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void memento$senzaHud(CallbackInfo ci) {
        Scatti.fotogramma(false);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void memento$conHud(CallbackInfo ci) {
        Scatti.fotogramma(true);
    }
}
