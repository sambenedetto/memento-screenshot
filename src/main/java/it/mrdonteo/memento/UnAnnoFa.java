package it.mrdonteo.memento;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/** «Un anno fa eri qui»: all'ingresso cerca una foto di un anno fa e la mostra per qualche secondo in alto a destra. */
public final class UnAnnoFa implements HudElement {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("memento", "un_anno_fa");
    private static final long DURATA_MS = 10_000;

    private static int larghezza, altezza;
    private static long finoA;
    private static String data = "";

    public static void cerca(Minecraft mc) {
        if (!MementoClient.config.attiva || !MementoClient.config.unAnnoFa) return;
        String luogo = Scatti.luogo(mc);
        Scatti.inSottofondo(() -> {
            Path file = MementoClient.archivio.unAnnoFa(luogo, LocalDate.now()).orElse(null);
            if (file == null) return;
            try (InputStream in = Files.newInputStream(file)) {
                NativeImage immagine = NativeImage.read(in);
                String g = file.getFileName().toString().substring(0, 10);
                mc.execute(() -> mostra(mc, immagine, g));
            } catch (IOException | RuntimeException e) {
                MementoClient.LOG.warn("Ricordo di un anno fa non letto: {}", e.toString());
            }
        });
    }

    private static void mostra(Minecraft mc, NativeImage immagine, String giorno) {
        larghezza = immagine.getWidth();
        altezza = immagine.getHeight();
        String[] p = giorno.split("-");
        data = p[2] + "/" + p[1] + "/" + p[0];
        mc.getTextureManager().register(ID, new DynamicTexture(() -> "memento un anno fa", immagine));
        finoA = -1; // i secondi partono quando si vede il gioco, non durante il caricamento
    }

    public static void chiudi() {
        if (finoA == 0) return;
        finoA = 0;
        Minecraft.getInstance().getTextureManager().release(ID);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker tempo) {
        if (finoA == 0) return;
        if (finoA == -1) {
            if (Minecraft.getInstance().gui.screen() != null) return;
            finoA = System.currentTimeMillis() + DURATA_MS;
        }
        if (System.currentTimeMillis() > finoA) {
            chiudi();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = 150;
        int h = Math.max(1, w * altezza / Math.max(1, larghezza));
        int x0 = g.guiWidth() - w - 10, y0 = 10;
        g.fill(x0 - 4, y0 - 4, x0 + w + 4, y0 + h + 28, 0xE0101010);
        g.blit(ID, x0, y0, x0 + w, y0 + h, 0f, 1f, 0f, 1f);
        g.text(mc.font, "Un anno fa eri qui", x0, y0 + h + 4, 0xFFFFD75E);
        g.text(mc.font, data, x0, y0 + h + 15, 0xFFB0B0B0);
    }
}
