package it.mrdonteo.memento;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

final class SchermataConfig {
    private SchermataConfig() {}

    static Screen crea(Screen parent) {
        Config c = MementoClient.config;
        Config serie = new Config();
        ConfigBuilder b = ConfigBuilder.create().setParentScreen(parent).setTitle(t("Memento"));
        b.setSavingRunnable(() -> c.salva(MementoClient.fileConfig()));
        ConfigEntryBuilder e = b.entryBuilder();

        ConfigCategory quando = b.getOrCreateCategory(t("Quando scattare"));
        si(quando, e, "Mod attiva", c.attiva, serie.attiva, v -> c.attiva = v);
        si(quando, e, "Scatti a tempo", c.scattiATempo, serie.scattiATempo, v -> c.scattiATempo = v);
        numero(quando, e, "Ogni quanti minuti", c.minuti, serie.minuti, 1, 120, v -> c.minuti = v);
        numero(quando, e, "Non scattare se sono AFK da (minuti, 0 = scatta sempre)", c.minutiAfk, serie.minutiAfk, 0, 120, v -> c.minutiAfk = v);
        si(quando, e, "Quando muoio", c.morte, serie.morte, v -> c.morte = v);
        si(quando, e, "Quando prendo un achievement", c.progressi, serie.progressi, v -> c.progressi = v);
        si(quando, e, "Quando batto Drago o Wither", c.boss, serie.boss, v -> c.boss = v);

        ConfigCategory come = b.getOrCreateCategory(t("Foto e ricordi"));
        si(come, e, "Con HUD e chat", c.conHud, serie.conHud, v -> c.conHud = v);
        si(come, e, "Mostra «Un anno fa eri qui»", c.unAnnoFa, serie.unAnnoFa, v -> c.unAnnoFa = v);
        numero(come, e, "Spazio massimo (GB)", c.spazioMassimoGb, serie.spazioMassimoGb, 1, 500, v -> c.spazioMassimoGb = v);

        ConfigCategory amici = b.getOrCreateCategory(t("Amici"));
        si(amici, e, "Foto con gli amici", c.fotoAmici, serie.fotoAmici, v -> c.fotoAmici = v);
        amici.addEntry(e.startStrList(t("Nickname degli amici"), c.amici).setDefaultValue(serie.amici)
                .setExpanded(true).setSaveConsumer(v -> c.amici = new java.util.ArrayList<>(v)).build());
        numero(amici, e, "Distanza massima (blocchi)", c.distanzaAmici, serie.distanzaAmici, 2, 64, v -> c.distanzaAmici = v);
        numero(amici, e, "Per quanti secondi devi guardarlo", c.secondiAmici, serie.secondiAmici, 1, 60, v -> c.secondiAmici = v);
        numero(amici, e, "Minuti tra due foto con lo stesso amico", c.minutiTraFotoAmico, serie.minutiTraFotoAmico, 1, 1440, v -> c.minutiTraFotoAmico = v);
        return b.build();
    }

    private static Component t(String s) {
        return Component.literal(s);
    }

    private static void si(ConfigCategory cat, ConfigEntryBuilder e, String nome, boolean ora, boolean serie, Consumer<Boolean> salva) {
        cat.addEntry(e.startBooleanToggle(t(nome), ora).setDefaultValue(serie).setSaveConsumer(salva).build());
    }

    private static void numero(ConfigCategory cat, ConfigEntryBuilder e, String nome, int ora, int serie, int min, int max, Consumer<Integer> salva) {
        cat.addEntry(e.startIntField(t(nome), ora).setMin(min).setMax(max).setDefaultValue(serie).setSaveConsumer(salva).build());
    }
}
