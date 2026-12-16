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

        ConfigCategory quando = b.getOrCreateCategory(t("memento.config.quando"));
        si(quando, e, "memento.config.attiva", c.attiva, serie.attiva, v -> c.attiva = v);
        si(quando, e, "memento.config.tempo", c.scattiATempo, serie.scattiATempo, v -> c.scattiATempo = v);
        numero(quando, e, "memento.config.minuti", c.minuti, serie.minuti, 1, 120, v -> c.minuti = v);
        numero(quando, e, "memento.config.afk", c.minutiAfk, serie.minutiAfk, 0, 120, v -> c.minutiAfk = v);
        si(quando, e, "memento.config.morte", c.morte, serie.morte, v -> c.morte = v);
        si(quando, e, "memento.config.progressi", c.progressi, serie.progressi, v -> c.progressi = v);
        si(quando, e, "memento.config.boss", c.boss, serie.boss, v -> c.boss = v);

        ConfigCategory come = b.getOrCreateCategory(t("memento.config.foto"));
        si(come, e, "memento.config.hud", c.conHud, serie.conHud, v -> c.conHud = v);
        si(come, e, "memento.config.annofa", c.unAnnoFa, serie.unAnnoFa, v -> c.unAnnoFa = v);
        numero(come, e, "memento.config.spazio", c.spazioMassimoGb, serie.spazioMassimoGb, 1, 500, v -> c.spazioMassimoGb = v);

        ConfigCategory amici = b.getOrCreateCategory(t("memento.config.amici"));
        si(amici, e, "memento.config.fotoamici", c.fotoAmici, serie.fotoAmici, v -> c.fotoAmici = v);
        amici.addEntry(e.startStrList(t("memento.config.nickname"), c.amici).setDefaultValue(serie.amici)
                .setExpanded(true).setSaveConsumer(v -> c.amici = new java.util.ArrayList<>(v)).build());
        numero(amici, e, "memento.config.distanza", c.distanzaAmici, serie.distanzaAmici, 2, 64, v -> c.distanzaAmici = v);
        numero(amici, e, "memento.config.secondi", c.secondiAmici, serie.secondiAmici, 1, 60, v -> c.secondiAmici = v);
        numero(amici, e, "memento.config.pausa", c.minutiTraFotoAmico, serie.minutiTraFotoAmico, 1, 1440, v -> c.minutiTraFotoAmico = v);
        return b.build();
    }

    private static Component t(String chiave) {
        return Component.translatable(chiave);
    }

    private static void si(ConfigCategory cat, ConfigEntryBuilder e, String nome, boolean ora, boolean serie, Consumer<Boolean> salva) {
        cat.addEntry(e.startBooleanToggle(t(nome), ora).setDefaultValue(serie).setSaveConsumer(salva).build());
    }

    private static void numero(ConfigCategory cat, ConfigEntryBuilder e, String nome, int ora, int serie, int min, int max, Consumer<Integer> salva) {
        cat.addEntry(e.startIntField(t(nome), ora).setMin(min).setMax(max).setDefaultValue(serie).setSaveConsumer(salva).build());
    }
}
