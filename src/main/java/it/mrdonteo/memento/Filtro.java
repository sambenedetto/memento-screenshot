package it.mrdonteo.memento;

/** I filtri della galleria, in base al nome del file e alla cartella. */
public enum Filtro {
    TUTTE("Tutte"), RICORDI("Ricordi"), MORTI("Morti"), ACHIEVEMENT("Achievement"), AMICI("Con amici");

    public final String etichetta;

    Filtro(String etichetta) {
        this.etichetta = etichetta;
    }

    public boolean accetta(boolean traIRicordi, String nomeFile) {
        String motivo = traIRicordi && nomeFile.length() > 20 ? nomeFile.substring(19) : "";
        return switch (this) {
            case TUTTE -> true;
            case RICORDI -> traIRicordi;
            case MORTI -> motivo.startsWith("_morte");
            case ACHIEVEMENT -> motivo.startsWith("_progresso");
            case AMICI -> motivo.startsWith("_con_");
        };
    }
}
