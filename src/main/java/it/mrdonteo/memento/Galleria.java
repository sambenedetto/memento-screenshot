package it.mrdonteo.memento;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * La galleria degli screenshot. Resta fluida perché disegna solo miniature (create una volta in background e salvate
 * su disco), carica solo quelle sullo schermo e apre la foto intera soltanto al clic. Non cancella e non modifica le foto.
 */
public final class Galleria extends Screen {
    private record Foto(Path file, boolean ricordo, long data, long peso) {}
    private record Miniatura(Identifier id, int w, int h) {}
    private record Pronta(Path file, NativeImage immagine, boolean intera) {}

    private static final int LATO = 320;          // larghezza delle miniature in pixel
    private static final int CELLA_W = 112, CELLA_H = 63, SPAZIO = 6, ALTO = 34, BASSO = 18;
    private static final int MAX_IN_MEMORIA = 160, CARICHI_PER_FOTOGRAMMA = 6;

    private final Path cartella = FabricLoader.getInstance().getGameDir().resolve("screenshots");
    private final Path cache = FabricLoader.getInstance().getGameDir().resolve("memento-miniature");

    private ExecutorService lavoro;
    private volatile boolean aperta;
    private volatile List<Foto> tutte;
    private volatile Set<Path> visibili = Set.of();
    private List<Foto> mostrate = List.of();
    private List<Foto> ultimeTutte;
    private Filtro filtro = Filtro.MIE;
    private double scorrimento;
    private boolean trascino;   // la barra di scorrimento è presa col mouse
    private double presa;       // distanza tra il mouse e il bordo alto del cursore

    private final Queue pronte = new Queue();
    private final Set<Path> richieste = new HashSet<>();
    private final Set<Path> rotte = new HashSet<>();
    private final Map<Path, Miniatura> miniature = new LinkedHashMap<>(64, 0.75f, true);
    private int contatore;

    private int aperto = -1;       // indice della foto a schermo intero, -1 = griglia
    private Path interaDi;
    private Miniatura intera;
    private boolean interaRichiesta;

    private static final class Queue extends ConcurrentLinkedQueue<Pronta> {}

    private final Screen dietro; // la schermata a cui tornare (il menu di pausa), o null

    public Galleria(Screen dietro) {
        super(Component.literal("Memento"));
        this.dietro = dietro;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(dietro);
    }

    @Override
    protected void init() {
        if (lavoro == null) {
            aperta = true;
            lavoro = Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "Memento-galleria");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            });
            lavoro.execute(() -> tutte = elenca());
        }
        int n = Filtro.values().length;
        int w = Math.min(96, (width - 16) / n - 3);
        int x = (width - n * (w + 3)) / 2;
        for (Filtro f : Filtro.values()) {
            addRenderableWidget(Button.builder(Component.translatable(f.chiave()), b -> {
                filtro = f;
                scorrimento = 0;
                chiudiIntera();
                ultimeTutte = null;
            }).bounds(x, 7, w, 20).build());
            x += w + 3;
        }
    }

    private List<Foto> elenca() {
        List<Foto> out = new ArrayList<>();
        aggiungi(out, cartella, false);
        aggiungi(out, cartella.resolve(Archivio.CARTELLA), true);
        out.sort(Comparator.comparingLong(Foto::data).reversed());
        return out;
    }

    private static void aggiungi(List<Foto> out, Path dir, boolean ricordo) {
        if (!Files.isDirectory(dir)) return;
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png")).forEach(p -> {
                var f = p.toFile();
                if (f.isFile()) out.add(new Foto(p, ricordo, f.lastModified(), f.length()));
            });
        } catch (IOException | RuntimeException e) {
            MementoClient.LOG.warn("Cartella {} non letta: {}", dir, e.toString());
        }
    }

    private void chiediMiniatura(Foto f) {
        if (rotte.contains(f.file) || !richieste.add(f.file)) return;
        lavoro.execute(() -> {
            NativeImage img = null;
            if (aperta && visibili.contains(f.file)) {
                try {
                    img = miniatura(f);
                } catch (IOException | RuntimeException e) {
                    MementoClient.LOG.warn("Miniatura di {} non creata: {}", f.file.getFileName(), e.toString());
                    Minecraft.getInstance().execute(() -> rotte.add(f.file));
                }
            }
            consegna(new Pronta(f.file, img, false));
        });
    }

    /** Passa un'immagine al thread di gioco; se nel frattempo la galleria è stata chiusa, la libera. */
    private void consegna(Pronta p) {
        pronte.add(p);
        if (!aperta) svuotaPronte();
    }

    private void svuotaPronte() {
        Pronta q;
        while ((q = pronte.poll()) != null) if (q.immagine != null) q.immagine.close();
    }

    private NativeImage miniatura(Foto f) throws IOException {
        Path salvata = cache.resolve(Integer.toHexString(f.file.toString().hashCode()) + "_" + f.data + "_" + f.peso + ".png");
        if (Files.exists(salvata)) {
            try (InputStream in = Files.newInputStream(salvata)) {
                return NativeImage.read(in);
            } catch (IOException | RuntimeException e) {
                // miniatura rovinata: si rifà
            }
        }
        try (InputStream in = Files.newInputStream(f.file); NativeImage grande = NativeImage.read(in)) {
            int w = Math.min(LATO, grande.getWidth());
            int h = Math.max(1, grande.getHeight() * w / grande.getWidth());
            NativeImage piccola = new NativeImage(w, h, false);
            grande.resizeSubRectTo(0, 0, grande.getWidth(), grande.getHeight(), piccola);
            try {
                Files.createDirectories(cache);
                Path tmp = Files.createTempFile(cache, "nuova", ".tmp");
                piccola.writeToFile(tmp);
                Files.move(tmp, salvata, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                MementoClient.LOG.warn("Miniatura non salvata: {}", e.toString());
            }
            return piccola;
        }
    }

    private Miniatura registra(NativeImage img) {
        Identifier id = Identifier.fromNamespaceAndPath("memento", "galleria/" + (contatore++));
        int w = img.getWidth(), h = img.getHeight();
        minecraft.getTextureManager().register(id, new DynamicTexture(() -> "memento galleria", img));
        return new Miniatura(id, w, h);
    }

    private void raccogli() {
        for (int i = 0; i < CARICHI_PER_FOTOGRAMMA; i++) {
            Pronta p = pronte.poll();
            if (p == null) break;
            if (p.intera) {
                if (p.immagine == null) continue;
                if (aperto >= 0 && p.file.equals(interaDi) && intera == null) intera = registra(p.immagine);
                else p.immagine.close();
            } else {
                richieste.remove(p.file);
                if (p.immagine == null) continue;
                Miniatura vecchia = miniature.put(p.file, registra(p.immagine));
                if (vecchia != null) minecraft.getTextureManager().release(vecchia.id);
            }
        }
        Iterator<Map.Entry<Path, Miniatura>> it = miniature.entrySet().iterator();
        while (miniature.size() > MAX_IN_MEMORIA && it.hasNext()) {
            var e = it.next();
            if (visibili.contains(e.getKey())) continue;
            minecraft.getTextureManager().release(e.getValue().id);
            it.remove();
        }
    }

    private int colonne() {
        return Math.max(1, (width - SPAZIO - 16) / (CELLA_W + SPAZIO)); // 16: posto per la barra
    }

    private int margine() {
        return (width - colonne() * (CELLA_W + SPAZIO) + SPAZIO) / 2;
    }

    private double scorrimentoMassimo() {
        int righe = (mostrate.size() + colonne() - 1) / colonne();
        return Math.max(0, righe * (CELLA_H + SPAZIO) - (height - ALTO - BASSO));
    }

    private int altezzaCursore() {
        int binario = height - ALTO - BASSO;
        return Math.min(binario, Math.max(20, (int) (binario * (binario / (binario + scorrimentoMassimo())))));
    }

    private int yCursore() {
        double max = scorrimentoMassimo();
        return ALTO + (max <= 0 ? 0 : (int) ((height - ALTO - BASSO - altezzaCursore()) * scorrimento / max));
    }

    private void scorriCon(double mouseY) {
        int corsa = height - ALTO - BASSO - altezzaCursore();
        if (corsa > 0) scorrimento = Math.clamp((mouseY - presa - ALTO) / corsa, 0, 1) * scorrimentoMassimo();
    }

    private void disegnaBarra(GuiGraphicsExtractor g, int mx) {
        if (scorrimentoMassimo() <= 0) return;
        int x = width - 7, y = yCursore();
        g.fill(x, ALTO, x + 5, height - BASSO, 0x60000000);
        g.fill(x, y, x + 5, y + altezzaCursore(), trascino || mx >= width - 10 ? 0xFFFFD75E : 0xFFA0A0A0);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (trascino) {
            scorriCon(e.y());
            return true;
        }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (trascino) {
            trascino = false;
            return true;
        }
        return super.mouseReleased(e);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        raccogli();
        List<Foto> t = tutte;
        if (t != null && t != ultimeTutte) {
            ultimeTutte = t;
            mostrate = t.stream().filter(f -> filtro.accetta(f.ricordo, f.file.getFileName().toString())).toList();
        }
        if (aperto >= 0 && aperto < mostrate.size()) {
            disegnaIntera(g);
            return;
        }
        super.extractRenderState(g, mx, my, delta);
        if (t == null) {
            g.centeredText(font, Component.translatable("memento.galleria.cerco"), width / 2, height / 2, 0xFFB0B0B0);
            return;
        }
        if (mostrate.isEmpty()) {
            g.centeredText(font, Component.translatable("memento.galleria.vuota"), width / 2, height / 2, 0xFFB0B0B0);
            return;
        }
        scorrimento = Math.clamp(scorrimento, 0, scorrimentoMassimo());
        int col = colonne(), passo = CELLA_H + SPAZIO;
        int prima = (int) (scorrimento / passo) * col;
        int ultima = Math.min(mostrate.size(), prima + ((height - ALTO - BASSO) / passo + 2) * col);
        Set<Path> ora = new HashSet<>();
        for (int i = prima; i < ultima; i++) ora.add(mostrate.get(i).file);
        visibili = ora;

        g.enableScissor(0, ALTO, width, height - BASSO);
        for (int i = prima; i < ultima; i++) {
            Foto f = mostrate.get(i);
            int x = margine() + (i % col) * (CELLA_W + SPAZIO);
            int y = ALTO + (int) ((i / col) * passo - scorrimento);
            boolean sopra = mx >= x && mx < x + CELLA_W && my >= y && my < y + CELLA_H && my >= ALTO && my < height - BASSO;
            if (sopra) g.fill(x - 2, y - 2, x + CELLA_W + 2, y + CELLA_H + 2, 0xFFFFD75E);
            g.fill(x, y, x + CELLA_W, y + CELLA_H, 0xFF181818);
            Miniatura m = miniature.get(f.file);
            if (m == null) chiediMiniatura(f);
            else dentro(g, m, x, y, CELLA_W, CELLA_H);
        }
        g.disableScissor();
        disegnaBarra(g, mx);
        g.centeredText(font, Component.translatable("memento.galleria.quante", mostrate.size()), width / 2, height - 13, 0xFF909090);
    }

    private static void dentro(GuiGraphicsExtractor g, Miniatura m, int x, int y, int w, int h) {
        double scala = Math.min((double) w / m.w, (double) h / m.h);
        int dw = Math.max(1, (int) (m.w * scala)), dh = Math.max(1, (int) (m.h * scala));
        int x0 = x + (w - dw) / 2, y0 = y + (h - dh) / 2;
        g.blit(m.id, x0, y0, x0 + dw, y0 + dh, 0f, 1f, 0f, 1f);
    }

    private void disegnaIntera(GuiGraphicsExtractor g) {
        Foto f = mostrate.get(aperto);
        if (!f.file.equals(interaDi)) {
            lasciaTexture();
            interaDi = f.file;
            interaRichiesta = false;
        }
        if (intera == null && !interaRichiesta) {
            interaRichiesta = true;
            lavoro.execute(() -> {
                if (!aperta) return;
                NativeImage img = null;
                try (InputStream in = Files.newInputStream(f.file)) {
                    img = NativeImage.read(in);
                } catch (IOException | RuntimeException e) {
                    MementoClient.LOG.warn("Foto {} non aperta: {}", f.file.getFileName(), e.toString());
                }
                consegna(new Pronta(f.file, img, true));
            });
        }
        g.fill(0, 0, width, height, 0xF0000000);
        Miniatura m = intera != null ? intera : miniature.get(f.file);
        if (m != null) dentro(g, m, 8, 8, width - 16, height - 30);
        g.centeredText(font, Component.translatable("memento.galleria.intera", f.file.getFileName().toString(), aperto + 1, mostrate.size()),
                width / 2, height - 14, 0xFFB0B0B0);
    }

    private void lasciaTexture() {
        if (intera != null) minecraft.getTextureManager().release(intera.id);
        intera = null;
        interaDi = null;
    }

    private void chiudiIntera() {
        aperto = -1;
        lasciaTexture();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doppio) {
        if (aperto >= 0) {
            chiudiIntera();
            return true;
        }
        if (super.mouseClicked(e, doppio)) return true;
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT && e.x() >= width - 10 && e.y() >= ALTO && e.y() < height - BASSO && scorrimentoMassimo() > 0) {
            int y0 = yCursore(), h = altezzaCursore();
            presa = e.y() >= y0 && e.y() < y0 + h ? e.y() - y0 : h / 2.0; // fuori dal cursore: salta lì
            trascino = true;
            scorriCon(e.y());
            return true;
        }
        double x = e.x() - margine(), y = e.y() - ALTO + scorrimento;
        if (e.y() < ALTO || e.y() >= height - BASSO || x < 0 || y < 0) return false;
        int c = (int) (x / (CELLA_W + SPAZIO)), r = (int) (y / (CELLA_H + SPAZIO));
        if (c >= colonne() || x % (CELLA_W + SPAZIO) > CELLA_W || y % (CELLA_H + SPAZIO) > CELLA_H) return false;
        int i = r * colonne() + c;
        if (i >= mostrate.size()) return false;
        aperto = i;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double orizzontale, double verticale) {
        if (aperto >= 0) {
            sposta(verticale > 0 ? -1 : 1);
        } else {
            scorrimento = Math.clamp(scorrimento - verticale * 28, 0, scorrimentoMassimo());
        }
        return true;
    }

    private void sposta(int di) {
        if (!mostrate.isEmpty()) aperto = Math.clamp(aperto + di, 0, mostrate.size() - 1);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (aperto >= 0) {
            if (e.key() == InputConstants.KEY_ESCAPE) { chiudiIntera(); return true; }
            if (e.key() == InputConstants.KEY_LEFT) { sposta(-1); return true; }
            if (e.key() == InputConstants.KEY_RIGHT) { sposta(1); return true; }
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public boolean isPauseScreen() {
        return dietro != null;
    }

    @Override
    public void removed() {
        aperta = false;
        if (lavoro != null) lavoro.shutdownNow();
        lavoro = null;
        svuotaPronte();
        for (Miniatura m : miniature.values()) minecraft.getTextureManager().release(m.id);
        miniature.clear();
        richieste.clear();
        chiudiIntera();
        super.removed();
    }
}
