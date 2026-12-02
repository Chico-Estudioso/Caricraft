package com.chicoestudioso.caricraft.client.caritech;

import com.chicoestudioso.caricraft.item.BatteryPackItem;
import com.chicoestudioso.caricraft.item.EnergyText;
import com.chicoestudioso.caricraft.menu.BatteryPackMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Portabaterías: cuatro huecos para baterías, la energía total y el interruptor de «cargar el inventario». */
public class BatteryPackScreen extends AbstractContainerScreen<BatteryPackMenu> {
    private Button toggle;

    public BatteryPackScreen(BatteryPackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = BatteryPackMenu.WIDTH;
        imageHeight = BatteryPackMenu.HEIGHT;
        inventoryLabelX = BatteryPackMenu.INV_X;
        inventoryLabelY = BatteryPackMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        toggle = addRenderableWidget(Button.builder(label(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            }
        }).bounds(leftPos + imageWidth - 70, topPos + 4, 64, 14).build());
    }

    private Component label() {
        return Component.translatable(BatteryPackItem.charging(menu.packStack()) ? "caricraft.battery_pack.button_on"
                : "caricraft.battery_pack.button_off");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (toggle != null) {
            toggle.setMessage(label());
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        CaritechGui.panel(g, leftPos, topPos, imageWidth, imageHeight);
        CaritechGui.slots(g, menu, leftPos, topPos);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, CaritechGui.TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, CaritechGui.TEXT_DIM, false);
        ItemStack pack = menu.packStack();
        String energy = EnergyText.format(BatteryPackItem.stored(pack)) + " / " + EnergyText.format(BatteryPackItem.capacity(pack)) + " E";
        g.drawCenteredString(font, energy, imageWidth / 2, BatteryPackMenu.SLOTS_Y + 21, CaritechGui.TEAL);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}
