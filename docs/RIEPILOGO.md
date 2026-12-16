# Riepilogo Memento

## Da dove ripartire
Mod Fabric solo client per Minecraft 26.3, autore MrDonTeo. Si compila con `.\compila.ps1`, jar in `build/libs/`, si prova mettendola nella cartella `mods`.

## Test
8 test JUnit (orologio e AFK, archivio, ricerca di un anno fa, impostazioni), lanciati da `compila.ps1`.

## Lavoro fatto
- **2026-12-16** – Prima versione (1.0.0): scatti a tempo, su morte, achievement e Drago/Wither, «Un anno fa eri qui», impostazioni con Mod Menu + Cloth Config.

## Cose aperte
- Mai avviata nel gioco: provare scatti con e senza HUD, momenti speciali, schermata delle impostazioni, ricordo di un anno fa.
- L'utente gioca con Lunar Client: da provare lì (Fabric dentro Lunar, possibili conflitti con le sue mod).
- Boss dei dungeon di projectx: per il client sono mob normali, servirebbe un segnale da PokeMorph.
- Dopo: galleria, timelapse, scarto dei doppioni, Modrinth.

## Mappa del codice
- `Scatti` decide e scatta, `Orologio` conta il tempo di gioco, `Archivio` gestisce file e cartelle.
- `UnAnnoFa` disegna il ricordo, `SchermataConfig` le impostazioni, `mixin/` gli agganci a fotogramma e achievement.
