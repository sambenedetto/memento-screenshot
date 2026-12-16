package it.mrdonteo.memento;

/** Le schede della galleria, in base al nome del file e alla cartella. La prima è quella che si apre. */
public enum Filtro {
    MIE, TUTTE, RICORDI, MORTI, ACHIEVEMENT, AMICI;

    public String chiave() {
        return "memento.filtro." + name().toLowerCase(java.util.Locale.ROOT);
    }

    public boolean accetta(boolean traIRicordi, String nomeFile) {
        String motivo = traIRicordi && nomeFile.length() > 20 ? nomeFile.substring(19) : "";
        return switch (this) {
            // gli screenshot fatti a mano hanno il nome che gli dà Minecraft con F2
            case MIE -> !traIRicordi && nomeFile.matches("\\d{4}-\\d{2}-\\d{2}_\\d{2}\\.\\d{2}\\.\\d{2}(_\\d+)?\\.png");
            case TUTTE -> true;
            case RICORDI -> traIRicordi;
            case MORTI -> motivo.startsWith("_morte");
            case ACHIEVEMENT -> motivo.startsWith("_progresso");
            case AMICI -> motivo.startsWith("_con_");
        };
    }
}
