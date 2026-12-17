# Riepilogo Memento

## Da dove ripartire
Mod Fabric solo client per Minecraft 26.3, autore MrDonTeo. Si compila con `.\compila.ps1`, jar in `build/libs/`, si prova mettendola nella cartella `mods`.

## Test
17 test JUnit (orologio e AFK, archivio, ricerca di un anno fa, impostazioni), lanciati da `compila.ps1`.

## Lavoro fatto
- **2026-12-16** – Prima versione (1.0.0): scatti a tempo, su morte, achievement e Drago/Wither, «Un anno fa eri qui», impostazioni con Mod Menu + Cloth Config.

- **2026-12-16** – 1.0.1: l'utente ha provato la 1.0.0 (morte e achievement scattano, il timer no). Il timer non si azzera più a ogni cambio di server o rientro e conta anche con chat e inventario aperti; riga «Timer: ...» nel log ogni 30 secondi. Correzione da riprovare nel gioco.

- **2026-12-16** – 1.0.2 (il timer della 1.0.1 è provato dall'utente): il tempo scorre anche da fermi e da AFK lo scatto aspetta il ritorno (0 minuti = scatta sempre); foto tutte in `screenshots/ricordi/`, senza divisione per server o mese, quelle vecchie vengono spostate all'avvio. «Un anno fa» cerca tra tutte le foto. Da provare nel gioco.

- **2026-12-16** – 1.0.3: in alt-tab il timer continua e scatta, anche col menu di pausa aperto dalla perdita del focus. Da provare nel gioco.

- **2026-12-16** – 1.1.0: foto con gli amici (`Amicizie`, nickname in Mod Menu, vicino + inquadrato per 5 secondi, una ogni 30 minuti per amico) e galleria in gioco col tasto G (`Galleria`, miniature in `memento-miniature/`, filtri). Compila e i test passano, **mai provate nel gioco**.

- **2026-12-16** – 1.2.0 (galleria della 1.1.0 provata dall'utente): icona nel menu Esc che apre la galleria, tasto non assegnato di serie, icona della mod. Da provare nel gioco.

- **2026-12-16** – 1.3.0: galleria che si apre su «Scattate da me» (solo nomi da F2), interfaccia in italiano o inglese secondo la lingua di Minecraft, foto della mod in `screenshots/Memento/` (la vecchia `ricordi` viene spostata all'avvio). Da provare nel gioco.

- **2026-12-16** – 1.3.1: barra di scorrimento nella galleria (si trascina o si clicca). Da provare nel gioco.

- **2026-12-16** – 1.3.2: la barra della galleria non si trascinava (nella 26.3 il tasto sinistro è 1, non 0: usare `InputConstants.MOUSE_BUTTON_LEFT`). Da provare nel gioco.
- **2026-12-17** – 1.3.3: nuovo nome «Memento Screenshot» (id della mod invariato), repository pubblico `memento-screenshot` con le release.

## Cose aperte
- Provati dall'utente: morte e achievement. Da provare: timer (1.0.1), scatti senza HUD, ricordo di un anno fa.
- L'utente gioca con Lunar Client: da provare lì (Fabric dentro Lunar, possibili conflitti con le sue mod).
- Boss dei dungeon di projectx: per il client sono mob normali, servirebbe un segnale da PokeMorph.
- Dopo: galleria, timelapse, scarto dei doppioni, Modrinth.

## Mappa del codice
- `Scatti` decide e scatta, `Orologio` conta il tempo di gioco, `Archivio` gestisce file e cartelle.
- `UnAnnoFa` disegna il ricordo, `SchermataConfig` le impostazioni, `mixin/` gli agganci a fotogramma e achievement.
