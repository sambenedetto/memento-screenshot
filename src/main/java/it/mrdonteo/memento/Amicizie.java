package it.mrdonteo.memento;

import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Decide quando fare la foto con un amico: deve restare vicino e inquadrato per un po', e non più di una foto ogni tot minuti. */
public final class Amicizie {
    static final int TOLLERANZA_TICK = 10;

    private static final class Stato {
        int insieme;
        int persi;
    }

    private final Map<String, Stato> inCorso = new HashMap<>();
    private final Map<String, Long> ultimaFoto = new HashMap<>();

    /**
     * @param inquadrati nomi degli amici vicini e guardati in questo tick
     * @return il nome dell'amico con cui scattare adesso, se c'è
     */
    public Optional<String> tick(Collection<String> inquadrati, long adessoMs, int secondi, int minutiPausa) {
        inCorso.entrySet().removeIf(e -> !inquadrati.contains(e.getKey()) && ++e.getValue().persi > TOLLERANZA_TICK);
        for (String nome : inquadrati) {
            Stato s = inCorso.computeIfAbsent(nome, k -> new Stato());
            s.persi = 0;
            s.insieme++;
        }
        for (String nome : inquadrati) {
            if (inCorso.get(nome).insieme < secondi * 20) continue;
            Long prima = ultimaFoto.get(chiave(nome));
            if (prima != null && adessoMs - prima < minutiPausa * 60_000L) continue;
            return Optional.of(nome);
        }
        return Optional.empty();
    }

    /** Da chiamare quando la foto è stata davvero prenotata. */
    public void fotografato(String nome, long adessoMs) {
        ultimaFoto.put(chiave(nome), adessoMs);
        inCorso.remove(nome);
    }

    public void nuovoMondo() {
        inCorso.clear();
    }

    private static String chiave(String nome) {
        return nome.toLowerCase(Locale.ROOT);
    }
}
