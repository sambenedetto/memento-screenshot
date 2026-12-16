package it.mrdonteo.memento;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

/** Il pulsante delle impostazioni in Mod Menu. La schermata serve Cloth Config: senza, il pulsante non compare. */
public final class ModMenuIntegrazione implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (!FabricLoader.getInstance().isModLoaded("cloth-config")) return parent -> null;
        return SchermataConfig::crea;
    }
}
