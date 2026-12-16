package it.mrdonteo.memento;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class MementoClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("Memento");
    public static Config config = new Config();
    public static Archivio archivio;

    public static Path fileConfig() {
        return FabricLoader.getInstance().getConfigDir().resolve("memento.json");
    }

    @Override
    public void onInitializeClient() {
        config = Config.leggi(fileConfig());
        Path gioco = FabricLoader.getInstance().getGameDir();
        archivio = new Archivio(gioco.resolve("screenshots").resolve(Archivio.CARTELLA));
        archivio.importa(gioco.resolve("ricordi"));
        archivio.importa(gioco.resolve("screenshots").resolve("ricordi"));
        ClientTickEvents.END_CLIENT_TICK.register(Scatti::tick);
        PulsantePausa.registra();
        KeyMapping galleria = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.memento.galleria", InputConstants.UNKNOWN.getValue(),
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("memento", "memento"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (galleria.consumeClick()) {
                if (mc.gui.screen() == null) mc.gui.setScreen(new Galleria(null));
            }
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> mc.execute(() -> {
            Scatti.nuovoMondo();
            UnAnnoFa.cerca(mc);
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> {
            Scatti.nuovoMondo();
            UnAnnoFa.chiudi();
        }));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("memento", "un_anno_fa"), new UnAnnoFa());
    }
}
