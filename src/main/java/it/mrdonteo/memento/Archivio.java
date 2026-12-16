package it.mrdonteo.memento;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Dove finiscono le foto: screenshots/Memento/<data_ora_motivo>.png, tutte insieme. Non cancella mai niente. */
public final class Archivio {
    private static final DateTimeFormatter ORA = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    /** Il nome della cartella delle foto della mod, dentro screenshots. */
    static final String CARTELLA = "Memento";

    private final Path radice;

    public Archivio(Path radice) {
        this.radice = radice;
    }

    public Path nuovoFile(String motivo, LocalDateTime quando) throws IOException {
        Files.createDirectories(radice);
        return libero(ORA.format(quando) + "_" + motivo);
    }

    private Path libero(String base) {
        Path f = radice.resolve(base + ".png");
        for (int i = 2; Files.exists(f); i++) f = radice.resolve(base + "_" + i + ".png");
        return f;
    }

    /** Porta nella cartella unica le foto delle versioni vecchie (divise per server e mese). Sposta soltanto, senza sovrascrivere. */
    public int importa(Path vecchia) {
        if (!Files.isDirectory(vecchia)) return 0;
        int spostate = 0;
        try (Stream<Path> s = Files.walk(vecchia)) {
            List<Path> foto = s.filter(Files::isRegularFile).filter(p -> p.getFileName().toString().endsWith(".png")).toList();
            Files.createDirectories(radice);
            for (Path p : foto) {
                String n = p.getFileName().toString();
                Files.move(p, libero(n.substring(0, n.length() - 4)));
                spostate++;
            }
            eliminaSeVuote(vecchia);
        } catch (IOException | UncheckedIOException e) {
            MementoClient.LOG.warn("Foto vecchie non spostate del tutto: {}", e.toString());
        }
        return spostate;
    }

    /** Toglie le cartelle vecchie solo se sono rimaste completamente vuote. */
    private static void eliminaSeVuote(Path dir) throws IOException {
        List<Path> cartelle;
        try (Stream<Path> s = Files.walk(dir)) {
            cartelle = s.filter(Files::isDirectory).sorted(Comparator.reverseOrder()).toList();
        }
        for (Path c : cartelle) {
            try (Stream<Path> dentro = Files.list(c)) {
                if (dentro.findAny().isPresent()) continue;
            }
            Files.delete(c);
        }
    }

    public long occupati() {
        if (!Files.isDirectory(radice)) return 0;
        try (Stream<Path> s = Files.walk(radice)) {
            return s.filter(Files::isRegularFile).mapToLong(p -> p.toFile().length()).sum();
        } catch (IOException | UncheckedIOException e) {
            return 0;
        }
    }

    /** La foto più vicina a un anno fa (al massimo 3 giorni di differenza). */
    public Optional<Path> unAnnoFa(LocalDate oggi) {
        if (!Files.isDirectory(radice)) return Optional.empty();
        LocalDate bersaglio = oggi.minusYears(1);
        try (Stream<Path> s = Files.list(radice)) {
            return s.filter(p -> p.getFileName().toString().endsWith(".png"))
                    .filter(p -> distanza(p, bersaglio) <= 3)
                    .min(Comparator.comparingLong((Path p) -> distanza(p, bersaglio)).thenComparing(Path::toString));
        } catch (IOException | UncheckedIOException e) {
            return Optional.empty();
        }
    }

    private static long distanza(Path file, LocalDate bersaglio) {
        String n = file.getFileName().toString();
        if (n.length() < 10) return Long.MAX_VALUE;
        try {
            return Math.abs(ChronoUnit.DAYS.between(LocalDate.parse(n.substring(0, 10)), bersaglio));
        } catch (DateTimeParseException e) {
            return Long.MAX_VALUE;
        }
    }
}
