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
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/** Dove finiscono le foto: ricordi/<mondo o server>/<anno-mese>/<data_ora_motivo>.png. Non cancella mai niente. */
public final class Archivio {
    private static final DateTimeFormatter MESE = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter ORA = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private final Path radice;

    public Archivio(Path radice) {
        this.radice = radice;
    }

    static String pulisci(String nome) {
        if (nome == null) return "sconosciuto";
        String s = nome.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}._-]+", "_").replaceAll("^[._]+|[._]+$", "");
        if (s.isEmpty()) return "sconosciuto";
        if (s.matches("(con|prn|aux|nul|com\\d|lpt\\d)(\\..*)?")) s = "x_" + s;
        return s.length() > 60 ? s.substring(0, 60) : s;
    }

    public Path nuovoFile(String luogo, String motivo, LocalDateTime quando) throws IOException {
        Path cartella = radice.resolve(pulisci(luogo)).resolve(MESE.format(quando));
        Files.createDirectories(cartella);
        String base = ORA.format(quando) + "_" + motivo;
        Path f = cartella.resolve(base + ".png");
        for (int i = 2; Files.exists(f); i++) f = cartella.resolve(base + "_" + i + ".png");
        return f;
    }

    public long occupati() {
        if (!Files.isDirectory(radice)) return 0;
        try (Stream<Path> s = Files.walk(radice)) {
            return s.filter(Files::isRegularFile).mapToLong(p -> p.toFile().length()).sum();
        } catch (IOException | UncheckedIOException e) {
            return 0;
        }
    }

    /** La foto di quel mondo o server più vicina a un anno fa (al massimo 3 giorni di differenza). */
    public Optional<Path> unAnnoFa(String luogo, LocalDate oggi) {
        Path cartella = radice.resolve(pulisci(luogo));
        if (!Files.isDirectory(cartella)) return Optional.empty();
        LocalDate bersaglio = oggi.minusYears(1);
        try (Stream<Path> s = Files.walk(cartella, 2)) {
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
