package com.chicoestudioso.caricraft.client.belt;

import com.chicoestudioso.caricraft.menu.ToolBeltMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Ventana del cinturón: la de un cofre de una fila de Minecraft (su propia textura, no se copia) con solo los huecos que
 * tiene el cinturón, centrados, y el inventario debajo.
 */
public class ToolBeltScreen extends AbstractContainerScreen<ToolBeltMenu> {
    /** La textura del cofre de Minecraft (la del propio juego). */
    private static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int BACKGROUND = 0xFFC6C6C6;

    public ToolBeltScreen(ToolBeltMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = ToolBeltMenu.WIDTH;
        imageHeight = ToolBeltMenu.HEIGHT;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float delta, int mouseX, int mouseY) {
        // Cabecera y una fila del cofre, y la parte del inventario.
        g.blit(CHEST, leftPos, topPos, 0, 0, imageWidth, 35);
        g.blit(CHEST, leftPos, topPos + 35, 0, 126, imageWidth, 96);
        // La fila se vacía y se dibujan solo los huecos del cinturón, centrados.
        g.fill(leftPos + 7, topPos + 17, leftPos + 169, topPos + 35, BACKGROUND);
        int slots = menu.beltSlots();
        for (int i = 0; i < slots; i++) {
            int x = leftPos + ToolBeltMenu.slotX(i, slots) - 1;
            g.blit(CHEST, x, topPos + ToolBeltMenu.BELT_Y - 1, 7, 17, 18, 18);
        }
    }
}
