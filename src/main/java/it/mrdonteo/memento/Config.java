package it.mrdonteo.memento;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Impostazioni della mod, salvate in config/memento.json. */
public final class Config {
    public boolean attiva = true;
    public boolean scattiATempo = true;
    public int minuti = 5;
    public int minutiAfk = 3;
    public boolean morte = true;
    public boolean progressi = true;
    public boolean boss = true;
    public boolean conHud = true;
    public boolean unAnnoFa = true;
    public int spazioMassimoGb = 10;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Config leggi(Path file) {
        Config c = null;
        if (Files.exists(file)) {
            try {
                c = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Config.class);
            } catch (IOException | RuntimeException e) {
                c = null; // file illeggibile: si riparte dai valori di serie
            }
        }
        if (c == null) c = new Config();
        c.minuti = Math.clamp(c.minuti, 1, 120);
        c.minutiAfk = Math.clamp(c.minutiAfk, 1, 120);
        c.spazioMassimoGb = Math.clamp(c.spazioMassimoGb, 1, 500);
        return c;
    }

    public void salva(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            MementoClient.LOG.warn("Impostazioni non salvate: {}", e.toString());
        }
    }
}
