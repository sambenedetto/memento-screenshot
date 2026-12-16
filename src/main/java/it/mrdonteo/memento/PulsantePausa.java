package it.mrdonteo.memento;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** L'icona nel menu di pausa (Esc) che apre la galleria. */
final class PulsantePausa {
    private static final Identifier ICONA = Identifier.fromNamespaceAndPath("memento", "textures/gui/galleria.png");

    private PulsantePausa() {}

    static void registra() {
        ScreenEvents.AFTER_INIT.register((mc, schermata, larghezza, altezza) -> {
            if (!(schermata instanceof PauseScreen pausa) || !pausa.showsPauseMenu()) return;
            // a sinistra del primo pulsante grande del menu, alla sua altezza
            int x = larghezza / 2 - 128, y = altezza / 4 + 8;
            AbstractWidget primo = null;
            for (AbstractWidget w : Screens.getWidgets(schermata)) {
                if (!w.visible || w.getWidth() < 90 || !(w instanceof Button)) continue;
                if (primo == null || w.getY() < primo.getY()) primo = w;
            }
            if (primo != null) {
                x = Math.max(2, primo.getX() - 24);
                y = primo.getY();
            }
            Button b = Button.builder(Component.empty(), premuto -> mc.gui.setScreen(new Galleria(schermata)))
                    .bounds(x, y, 20, 20)
                    .tooltip(Tooltip.create(Component.literal("Memento: i tuoi screenshot")))
                    .build();
            Screens.getWidgets(schermata).add(b);
            ScreenEvents.afterExtract(schermata).register((s, g, mx, my, delta) -> {
                if (b.visible) g.blit(ICONA, b.getX() + 2, b.getY() + 2, b.getX() + 18, b.getY() + 18, 0f, 1f, 0f, 1f);
            });
        });
    }
}
