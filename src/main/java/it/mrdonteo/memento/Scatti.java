package it.mrdonteo.memento;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Decide quando scattare e fa lo scatto, in silenzio. Tutto sul thread del client, salvo la scrittura del PNG. */
public final class Scatti {
    private static final ExecutorService SCRITTURA = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Memento-scrittura");
        t.setPriority(Thread.MIN_PRIORITY);
        t.setDaemon(true);
        return t;
    });

    private static final Orologio orologio = new Orologio();
    private static final Amicizie amicizie = new Amicizie();
    private static final Set<UUID> bossVisti = new HashSet<>();
    private static String motivo;
    private static int attesa;
    private static boolean eraMorto;
    private static double x, y, z;
    private static float giro, alzo;
    private static volatile boolean pieno;
    private static boolean avvisato;
    private static int controlloSpazio;
    private static int diario;

    private Scatti() {}

    /** Prenota uno scatto fra qualche tick (così la scena fa in tempo a comparire). */
    public static void prenota(String perche, int fraTick) {
        if (!MementoClient.config.attiva || pieno) return;
        if (motivo != null && !motivo.equals("tempo")) return; // c'è già un momento speciale in attesa
        motivo = perche;
        attesa = fraTick;
    }

    public static void nuovoMondo() {
        orologio.nuovoMondo();
        amicizie.nuovoMondo();
        bossVisti.clear();
        motivo = null;
        eraMorto = false;
        controlloSpazio = 0;
    }

    public static void tick(Minecraft mc) {
        Config c = MementoClient.config;
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !c.attiva) return;

        if (controlloSpazio-- <= 0) {
            controlloSpazio = 1200;
            long limite = c.spazioMassimoGb * 1024L * 1024 * 1024;
            SCRITTURA.execute(() -> pieno = MementoClient.archivio.occupati() >= limite);
        }
        if (pieno && !avvisato) {
            avvisato = true;
            SystemToast.add(mc.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                    Component.literal("Memento"), Component.literal("Spazio per i ricordi finito: alza il limite o sposta le foto."));
        }
        if (!pieno) avvisato = false;

        boolean morto = p.isDeadOrDying();
        if (morto && !eraMorto && c.morte) prenota("morte", 25);
        eraMorto = morto;

        if (c.boss) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if ((e instanceof EnderDragon || e instanceof WitherBoss)
                        && ((net.minecraft.world.entity.LivingEntity) e).isDeadOrDying()
                        && bossVisti.add(e.getUUID())) {
                    prenota("boss", 30);
                }
            }
        }

        if (c.fotoAmici && !c.amici.isEmpty()) {
            boolean libero = motivo == null && mc.gui.screen() == null && mc.isWindowActive() && !morto && !pieno;
            long adesso = System.currentTimeMillis();
            amicizie.tick(libero ? inquadrati(mc, p, c) : java.util.List.of(), adesso, c.secondiAmici, c.minutiTraFotoAmico)
                    .ifPresent(nome -> {
                        prenota("con_" + nome.replaceAll("[^A-Za-z0-9_]", ""), 0);
                        amicizie.fotografato(nome, adesso);
                    });
        }

        boolean siMuove = p.getX() != x || p.getY() != y || p.getZ() != z || p.getYRot() != giro || p.getXRot() != alzo;
        x = p.getX(); y = p.getY(); z = p.getZ(); giro = p.getYRot(); alzo = p.getXRot();
        // in alt-tab si continua a contare e a scattare, anche se Minecraft ha aperto da solo il menu di pausa
        boolean fuori = !mc.isWindowActive();
        boolean fotografabile = (mc.gui.screen() == null || fuori) && !morto && motivo == null;
        if (c.scattiATempo && orologio.tick(!mc.isPaused() || fuori, fotografabile, siMuove, c.minuti, c.minutiAfk)) {
            prenota("tempo", 0);
        }
        if (++diario >= 600) { // ogni 30 secondi, solo nel log: serve a capire se il timer conta
            diario = 0;
            MementoClient.LOG.info("Timer: {}s su {}s (finestra attiva: {}, pausa: {}, schermata aperta: {}, spazio pieno: {})",
                    orologio.secondiGiocati(), c.minuti * 60, mc.isWindowActive(), mc.isPaused(), mc.gui.screen() != null, pieno);
        }
        if (motivo != null && attesa > 0) attesa--;
    }

    /** Gli amici vicini, dentro l'inquadratura e non coperti da un muro. */
    private static java.util.List<String> inquadrati(Minecraft mc, LocalPlayer p, Config c) {
        java.util.List<String> nomi = new java.util.ArrayList<>();
        double max = (double) c.distanzaAmici * c.distanzaAmici;
        for (var altro : mc.level.players()) {
            if (altro == p || altro.isInvisible() || altro.isSpectator() || altro.isDeadOrDying()) continue;
            if (p.distanceToSqr(altro) > max) continue;
            String nome = altro.getGameProfile().name();
            if (nome == null || !c.eAmico(nome)) continue;
            var verso = altro.getBoundingBox().getCenter().subtract(p.getEyePosition());
            if (verso.lengthSqr() > 0.01 && verso.normalize().dot(p.getLookAngle()) < 0.82) continue; // circa 35 gradi
            if (!p.hasLineOfSight(altro)) continue;
            nomi.add(nome);
        }
        return nomi;
    }

    /** Chiamato dai mixin a fine disegno: con HUD a fine fotogramma, senza HUD subito dopo il mondo. */
    public static void fotogramma(boolean conHud) {
        if (motivo == null || attesa > 0 || MementoClient.config.conHud != conHud) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        String perche = motivo;
        motivo = null;
        LocalDateTime quando = LocalDateTime.now();
        try {
            Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), immagine -> SCRITTURA.execute(() -> {
                try (immagine) {
                    Path file = MementoClient.archivio.nuovoFile(perche, quando);
                    immagine.writeToFile(file);
                } catch (IOException | RuntimeException e) {
                    MementoClient.LOG.warn("Scatto non salvato: {}", e.toString());
                }
            }));
        } catch (RuntimeException e) {
            MementoClient.LOG.warn("Scatto non riuscito: {}", e.toString());
        }
    }

    static void inSottofondo(Runnable r) {
        SCRITTURA.execute(r);
    }
}
