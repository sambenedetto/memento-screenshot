package it.mrdonteo.memento;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MementoTest {
    @TempDir Path dir;

    private int scatti(Orologio o, int tick, boolean corre, boolean fotografabile, boolean siMuove) {
        int n = 0;
        for (int i = 0; i < tick; i++) if (o.tick(corre, fotografabile, siMuove, 5, 3)) n++;
        return n;
    }

    @Test void scattaOgniCinqueMinuti() {
        Orologio o = new Orologio();
        assertEquals(0, scatti(o, 5999, true, true, true));
        assertEquals(1, scatti(o, 1, true, true, true));
        assertEquals(2, scatti(o, 12000, true, true, true));
    }

    @Test void ilTempoScorreAncheDaFermi() {
        Orologio o = new Orologio();
        assertEquals(0, scatti(o, 3000, true, true, false));
        assertEquals(0, scatti(o, 2999, true, true, true));
        assertEquals(1, scatti(o, 1, true, true, true));
    }

    @Test void daAfkAspettaCheTorni() {
        Orologio o = new Orologio();
        assertEquals(0, scatti(o, 20000, true, true, false));
        assertEquals(1, scatti(o, 1, true, true, true));
    }

    @Test void afkAZeroScattaSempre() {
        Orologio o = new Orologio();
        int n = 0;
        for (int i = 0; i < 12000; i++) if (o.tick(true, true, false, 5, 0)) n++;
        assertEquals(2, n);
    }

    @Test void conUnMenuApertoAspetta() {
        Orologio o = new Orologio();
        assertEquals(0, scatti(o, 8000, true, false, true));
        assertEquals(1, scatti(o, 1, true, true, true));
    }

    @Test void inPausaIlTempoNonScorre() {
        assertEquals(0, scatti(new Orologio(), 20000, false, true, true));
    }

    @Test void ilCambioDiServerNonAzzeraIlTempo() {
        Orologio o = new Orologio();
        assertEquals(0, scatti(o, 4000, true, true, true));
        o.nuovoMondo();
        assertEquals(1, scatti(o, 2000, true, true, true));
    }

    @Test void nomeFileEDoppioni() throws Exception {
        Archivio a = new Archivio(dir);
        LocalDateTime t = LocalDateTime.of(2026, 12, 16, 18, 30, 5);
        Path f = a.nuovoFile("morte", t);
        assertEquals(dir.resolve("2026-12-16_18-30-05_morte.png"), f);
        Files.createFile(f);
        assertTrue(a.nuovoFile("morte", t).toString().endsWith("_morte_2.png"));
    }

    @Test void spostaLeFotoVecchieSenzaSovrascrivere() throws Exception {
        Path vecchia = Files.createDirectories(dir.resolve("vecchia/server/2026-12"));
        Files.writeString(vecchia.resolve("a.png"), "vecchia");
        Path nuova = Files.createDirectories(dir.resolve("nuova"));
        Files.writeString(nuova.resolve("a.png"), "nuova");
        assertEquals(1, new Archivio(nuova).importa(dir.resolve("vecchia")));
        assertEquals("nuova", Files.readString(nuova.resolve("a.png")));
        assertEquals("vecchia", Files.readString(nuova.resolve("a_2.png")));
    }

    @Test void trovaLaFotoDiUnAnnoFa() throws Exception {
        Archivio a = new Archivio(dir);
        Path lontana = Files.createFile(a.nuovoFile("tempo", LocalDateTime.of(2025, 6, 1, 10, 0)));
        assertTrue(a.unAnnoFa(LocalDate.of(2026, 12, 16)).isEmpty());
        Path giusta = Files.createFile(a.nuovoFile("boss", LocalDateTime.of(2025, 12, 15, 10, 0)));
        assertEquals(giusta, a.unAnnoFa(LocalDate.of(2026, 12, 16)).orElseThrow());
        assertEquals(lontana, a.unAnnoFa(LocalDate.of(2026, 6, 1)).orElseThrow());
    }

    private String amico(Amicizie a, int tick, long ms, String... nomi) {
        String ultimo = null;
        for (int i = 0; i < tick; i++) ultimo = a.tick(java.util.List.of(nomi), ms, 5, 30).orElse(null);
        return ultimo;
    }

    @Test void fotoSoloDopoCinqueSecondiInsieme() {
        Amicizie a = new Amicizie();
        assertNull(amico(a, 99, 0, "Alex"));
        assertEquals("Alex", amico(a, 1, 0, "Alex"));
    }

    @Test void chiPassaEBastaNonVieneFotografato() {
        Amicizie a = new Amicizie();
        assertNull(amico(a, 80, 0, "Alex"));
        assertNull(amico(a, Amicizie.TOLLERANZA_TICK + 1, 0));
        assertNull(amico(a, 80, 0, "Alex"));
    }

    @Test void unaFotoOgniMezzoraPerAmico() {
        Amicizie a = new Amicizie();
        assertEquals("Alex", amico(a, 100, 0, "Alex"));
        a.fotografato("Alex", 0);
        assertNull(amico(a, 400, 29 * 60_000L, "Alex"));
        assertEquals("Alex", amico(a, 1, 30 * 60_000L, "Alex"));
        assertEquals("Luca", amico(a, 100, 1000, "Luca"));
    }

    @Test void nicknameSenzaBadareAlleMaiuscole() {
        Config c = new Config();
        c.amici.add(" KidYugi ");
        assertTrue(c.eAmico("kidyugi"));
        assertFalse(c.eAmico("altro"));
    }

    @Test void filtriDellaGalleria() {
        assertSame(Filtro.MIE, Filtro.values()[0]);
        assertTrue(Filtro.MIE.accetta(false, "2025-07-18_14.31.18.png"));
        assertTrue(Filtro.MIE.accetta(false, "2025-07-18_14.31.18_2.png"));
        assertFalse(Filtro.MIE.accetta(false, "death_2025-08-02_02.27.39.png"));
        assertFalse(Filtro.MIE.accetta(true, "2026-12-16_18-30-05_tempo.png"));
        assertTrue(Filtro.TUTTE.accetta(false, "qualunque.png"));
        assertFalse(Filtro.RICORDI.accetta(false, "qualunque.png"));
        assertTrue(Filtro.MORTI.accetta(true, "2026-12-16_18-30-05_morte_2.png"));
        assertTrue(Filtro.ACHIEVEMENT.accetta(true, "2026-12-16_18-30-05_progresso.png"));
        assertTrue(Filtro.AMICI.accetta(true, "2026-12-16_18-30-05_con_Alex.png"));
        assertFalse(Filtro.MORTI.accetta(true, "2026-12-16_18-30-05_con_morte.png"));
        assertFalse(Filtro.AMICI.accetta(false, "2026-12-16_18-30-05_con_Alex.png"));
    }

    @Test void configSalvataELetta() {
        Path f = dir.resolve("memento.json");
        assertEquals(5, Config.leggi(f).minuti);
        Config c = new Config();
        c.minuti = 12; c.morte = false;
        c.salva(f);
        assertEquals(12, Config.leggi(f).minuti);
        assertFalse(Config.leggi(f).morte);
    }

    @Test void configRottaTornaAiValoriDiSerie() throws Exception {
        Path f = Files.writeString(dir.resolve("rotta.json"), "{ non json");
        assertEquals(5, Config.leggi(f).minuti);
    }
}
