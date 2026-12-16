package it.mrdonteo.memento.mixin;

import it.mrdonteo.memento.MementoClient;
import it.mrdonteo.memento.Scatti;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Mixin(ClientAdvancements.class)
public abstract class ProgressiMixin {
    @Shadow @Final private Map<AdvancementHolder, AdvancementProgress> progress;
    @Unique private final Set<Identifier> memento$giaFatti = new HashSet<>();

    @Inject(method = "update", at = @At("HEAD"))
    private void memento$prima(ClientboundUpdateAdvancementsPacket pacchetto, CallbackInfo ci) {
        if (!Minecraft.getInstance().isSameThread()) return;
        memento$giaFatti.clear();
        for (Map.Entry<AdvancementHolder, AdvancementProgress> e : progress.entrySet()) {
            if (e.getValue().isDone()) memento$giaFatti.add(e.getKey().id());
        }
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void memento$dopo(ClientboundUpdateAdvancementsPacket pacchetto, CallbackInfo ci) {
        // il primo pacchetto dopo l'ingresso (reset) porta i progressi vecchi: non sono ricordi nuovi
        if (pacchetto.shouldReset() || !MementoClient.config.progressi) return;
        for (Map.Entry<AdvancementHolder, AdvancementProgress> e : progress.entrySet()) {
            AdvancementHolder h = e.getKey();
            if (pacchetto.progress().containsKey(h.id()) && e.getValue().isDone() && !memento$giaFatti.contains(h.id())
                    && h.value().display().map(d -> d.showToast()).orElse(false)) {
                Scatti.prenota("progresso", 15);
                return;
            }
        }
    }
}
