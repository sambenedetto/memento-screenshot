package it.mrdonteo.memento;

/** Conta il tempo di gioco e dice quando è ora di uno scatto. Un tick = 1/20 di secondo. */
public final class Orologio {
    private long giocati;
    private long fermo;
    private boolean scaduto;

    /**
     * Il tempo scorre anche da fermi. Se allo scadere il giocatore è AFK o non può essere fotografato,
     * lo scatto resta in attesa e parte appena torna.
     *
     * @param corre       nel mondo e non in pausa
     * @param fotografabile finestra in primo piano, nessuna schermata aperta, non morto
     * @param siMuove     il giocatore si è mosso o ha girato la visuale in questo tick
     * @param minutiAfk   dopo quanti minuti da fermo non si scatta più (0 = mai)
     * @return true se in questo tick va fatto lo scatto a tempo
     */
    public boolean tick(boolean corre, boolean fotografabile, boolean siMuove, int minuti, int minutiAfk) {
        if (siMuove) fermo = 0;
        else fermo++;
        if (!corre) return false;
        if (!scaduto && ++giocati >= minuti * 1200L) scaduto = true;
        if (!scaduto || !fotografabile || (minutiAfk > 0 && fermo >= minutiAfk * 1200L)) return false;
        scaduto = false;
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
