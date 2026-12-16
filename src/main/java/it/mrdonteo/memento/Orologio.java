package it.mrdonteo.memento;

/** Conta il tempo di gioco vero e dice quando è ora di uno scatto. Un tick = 1/20 di secondo. */
public final class Orologio {
    private long giocati;
    private long fermo;

    /**
     * @param inGioco   nel mondo, non in pausa, con la finestra in primo piano (chat e inventario contano)
     * @param siMuove   il giocatore si è mosso o ha girato la visuale in questo tick
     * @return true se in questo tick va fatto lo scatto a tempo
     */
    public boolean tick(boolean inGioco, boolean siMuove, int minuti, int minutiAfk) {
        if (siMuove) fermo = 0;
        else fermo++;
        if (!inGioco || fermo >= minutiAfk * 1200L) return false;
        if (++giocati < minuti * 1200L) return false;
        giocati = 0;
        return true;
    }

    /** Cambio di mondo o di server: il tempo già giocato resta, si azzera solo il conteggio AFK. */
    public void nuovoMondo() {
        fermo = 0;
    }

    public long secondiGiocati() {
        return giocati / 20;
    }
}
