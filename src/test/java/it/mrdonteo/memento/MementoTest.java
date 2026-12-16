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

    private int scatti(Orologio o, int tick, boolean inGioco, boolean siMuove) {
        int n = 0;
        for (int i = 0; i < tick; i++) if (o.tick(inGioco, siMuove, 5, 3)) n++;
        return n;
    }

    @Test void scattaOgniCinqueMinuti() {
        Orologio o = new Orologio();
        assertEquals(0, scatti(o, 5999, true, true));
        assertEquals(1, scatti(o, 1, true, true));
        assertEquals(2, scatti(o, 12000, true, true));
    }

    @Test void ilCambioDiServerNonAzzeraIlTempo() {
        Orologio o = new Orologio();
        assertEquals(0, scatti(o, 4000, true, true));
        o.nuovoMondo();
        assertEquals(1, scatti(o, 2000, true, true));
    }

    @Test void nonContaInPausa() {
        assertEquals(0, scatti(new Orologio(), 20000, false, true));
    }

    @Test void nonScattaDaAfk() {
        assertEquals(0, scatti(new Orologio(), 20000, true, false));
    }

    @Test void nomeFileEDoppioni() throws Exception {
        Archivio a = new Archivio(dir);
        LocalDateTime t = LocalDateTime.of(2026, 12, 16, 18, 30, 5);
        Path f = a.nuovoFile("play.esempio.it:25565", "morte", t);
        assertEquals(dir.resolve("play.esempio.it_25565/2026-12/2026-12-16_18-30-05_morte.png"), f);
        Files.createFile(f);
        assertTrue(a.nuovoFile("play.esempio.it:25565", "morte", t).toString().endsWith("_morte_2.png"));
    }

    @Test void nomiPericolosi() {
        assertFalse(Archivio.pulisci("../../fuori").contains("/"));
        assertFalse(Archivio.pulisci("..").contains(".."));
        assertEquals("x_con", Archivio.pulisci("CON"));
        assertEquals("sconosciuto", Archivio.pulisci(null));
    }

    @Test void trovaLaFotoDiUnAnnoFa() throws Exception {
        Archivio a = new Archivio(dir);
        Path lontana = Files.createFile(a.nuovoFile("mondo", "tempo", LocalDateTime.of(2025, 6, 1, 10, 0)));
        assertTrue(a.unAnnoFa("mondo", LocalDate.of(2026, 12, 16)).isEmpty());
        Path giusta = Files.createFile(a.nuovoFile("mondo", "boss", LocalDateTime.of(2025, 12, 15, 10, 0)));
        assertEquals(giusta, a.unAnnoFa("mondo", LocalDate.of(2026, 12, 16)).orElseThrow());
        assertTrue(a.unAnnoFa("altro", LocalDate.of(2026, 12, 16)).isEmpty());
        assertEquals(lontana, a.unAnnoFa("mondo", LocalDate.of(2026, 6, 1)).orElseThrow());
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
