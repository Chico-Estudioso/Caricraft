package com.chicoestudioso.caricraft.client.caritech;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/** Dibujo común de las pantallas de Caritech (paneles de metal oscuro con borde turquesa), sin texturas de otros mods. */
final class CaritechGui {
    static final int TEAL = 0xFF2EC4B6;
    static final int TEAL_DARK = 0xFF1B7F76;
    static final int PANEL = 0xFF1E262E;
    static final int PANEL_LIGHT = 0xFF2A3540;
    static final int SLOT = 0xFF11171C;
    static final int TEXT = 0xFFE8F1F2;
    static final int TEXT_DIM = 0xFF9FB3BA;
    static final int GOOD = 0xFF7BE07B;
    static final int BAD = 0xFFFF6B6B;

    private CaritechGui() {
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, TEAL_DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, PANEL_LIGHT);
    }

    static void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    static void slot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF3A4752);
        g.fill(x, y, x + 16, y + 16, SLOT);
    }

    static void slots(GuiGraphics g, AbstractContainerMenu menu, int left, int top) {
        for (Slot s : menu.slots) {
            slot(g, left + s.x, top + s.y);
        }
    }

    /** Barra de energía vertical. */
    static void energyBar(GuiGraphics g, int x, int y, int w, int h, long amount, long capacity) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF3A4752);
        g.fill(x, y, x + w, y + h, SLOT);
        int filled = capacity <= 0 ? 0 : (int) Math.round((double) h * Math.min(amount, capacity) / capacity);
        if (filled > 0) {
            g.fillGradient(x, y + h - filled, x + w, y + h, 0xFF6FF3E6, TEAL_DARK);
        }
    }
}
