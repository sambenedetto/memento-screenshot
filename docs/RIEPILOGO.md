# Riepilogo Memento

## Da dove ripartire
Mod Fabric solo client per Minecraft 26.3, autore MrDonTeo. Si compila con `.\compila.ps1`, jar in `build/libs/`, si prova mettendola nella cartella `mods`.

## Test
9 test JUnit (orologio e AFK, archivio, ricerca di un anno fa, impostazioni), lanciati da `compila.ps1`.

## Lavoro fatto
- **2026-12-16** – Prima versione (1.0.0): scatti a tempo, su morte, achievement e Drago/Wither, «Un anno fa eri qui», impostazioni con Mod Menu + Cloth Config.

- **2026-12-16** – 1.0.1: l'utente ha provato la 1.0.0 (morte e achievement scattano, il timer no). Il timer non si azzera più a ogni cambio di server o rientro e conta anche con chat e inventario aperti; riga «Timer: ...» nel log ogni 30 secondi. Correzione da riprovare nel gioco.

## Cose aperte
- Provati dall'utente: morte e achievement. Da provare: timer (1.0.1), scatti senza HUD, ricordo di un anno fa.
- L'utente gioca con Lunar Client: da provare lì (Fabric dentro Lunar, possibili conflitti con le sue mod).
- Boss dei dungeon di projectx: per il client sono mob normali, servirebbe un segnale da PokeMorph.
- Dopo: galleria, timelapse, scarto dei doppioni, Modrinth.

## Mappa del codice
- `Scatti` decide e scatta, `Orologio` conta il tempo di gioco, `Archivio` gestisce file e cartelle.
- `UnAnnoFa` disegna il ricordo, `SchermataConfig` le impostazioni, `mixin/` gli agganci a fotogramma e achievement.
