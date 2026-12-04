package com.chicoestudioso.caricraft.client.caritech;

import com.chicoestudioso.caricraft.core.caritech.FurnaceFunction;
import com.chicoestudioso.caricraft.core.caritech.FurnaceTier;
import com.chicoestudioso.caricraft.item.EnergyText;
import com.chicoestudioso.caricraft.menu.CaritechFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * Horno de Caritech: combustible y llama a la izquierda, las líneas con su flecha de progreso en el centro (las que no
 * funden ahora, oscurecidas), la energía a la derecha y debajo el modo y los módulos. Arte propio dibujado con código.
 */
public class CaritechFurnaceScreen extends AbstractContainerScreen<CaritechFurnaceMenu> {
    private static final int FLAME = 0xFFFF9F1C;
    private static final int FLAME_CORE = 0xFFFFE066;
    private static final int ARROW = 0xFF7BE07B;
    private static final int DIM = 0xB0101418;

    public CaritechFurnaceScreen(CaritechFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = CaritechFurnaceMenu.WIDTH;
        imageHeight = CaritechFurnaceMenu.HEIGHT;
        inventoryLabelX = CaritechFurnaceMenu.INV_X;
        inventoryLabelY = CaritechFurnaceMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("caricraft.furnace.take_modules"), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, CaritechFurnaceMenu.BUTTON_TAKE_MODULES);
            }
        }).bounds(leftPos + imageWidth - 86, topPos + CaritechFurnaceMenu.STATUS_Y - 3, 80, 13)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("caricraft.furnace.take_modules_hint")))
                .build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        CaritechGui.panel(g, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                CaritechGui.slot(g, leftPos + slot.x, topPos + slot.y);
            }
        }
        FurnaceFunction function = menu.function();
        // Llama del combustible (encima del hueco): se gasta de arriba abajo, como en un horno normal.
        if (function != FurnaceFunction.FACTORY) {
            int fx = leftPos + CaritechFurnaceMenu.FUEL_X + 1;
            int fy = topPos + CaritechFurnaceMenu.FUEL_Y - 18;
            g.fill(fx, fy, fx + 14, fy + 14, CaritechGui.SLOT);
            int burn = menu.burn();
            if (burn > 0) {
                int h = Math.max(1, Math.round(14 * burn / 1000f));
                g.fillGradient(fx + 2, fy + 14 - h, fx + 12, fy + 14, FLAME_CORE, FLAME);
            }
        }
        // Líneas: flecha hacia abajo entre la entrada y la salida, que se llena con el progreso.
        int active = menu.activeLanes();
        int lanes = menu.tierLanes();
        for (int lane = 0; lane < lanes; lane++) {
            int x = leftPos + CaritechFurnaceMenu.LANES_X + lane * 18;
            int top = topPos + CaritechFurnaceMenu.INPUT_Y + 18;
            int bottom = topPos + CaritechFurnaceMenu.OUTPUT_Y - 2;
            g.fill(x + 6, top + 1, x + 10, bottom - 4, 0xFF3A4752);
            g.fill(x + 3, bottom - 4, x + 13, bottom - 2, 0xFF3A4752);
            g.fill(x + 5, bottom - 2, x + 11, bottom, 0xFF3A4752);
            int progress = menu.progress(lane);
            if (progress > 0 && lane < active) {
                int span = bottom - 4 - (top + 1);
                int filled = Math.round(span * progress / 1000f);
                g.fill(x + 6, top + 1, x + 10, top + 1 + filled, ARROW);
                if (progress > 900) {
                    g.fill(x + 3, bottom - 4, x + 13, bottom - 2, ARROW);
                    g.fill(x + 5, bottom - 2, x + 11, bottom, ARROW);
                }
            }
        }
        CaritechGui.energyBar(g, leftPos + CaritechFurnaceMenu.ENERGY_X, topPos + CaritechFurnaceMenu.ENERGY_Y, 8,
                CaritechFurnaceMenu.ENERGY_H, menu.energy(), menu.capacity());
    }

    /** Oscurece las líneas que no funden ahora (sin fábrica solo funde la primera; como generador, ninguna). */
    private void dimInactive(GuiGraphics g) {
        int active = menu.activeLanes();
        for (int lane = active; lane < menu.tierLanes(); lane++) {
            int x = CaritechFurnaceMenu.LANES_X + lane * 18;
            g.fill(x - 1, CaritechFurnaceMenu.INPUT_Y - 1, x + 17, CaritechFurnaceMenu.OUTPUT_Y + 17, DIM);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, CaritechGui.TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, CaritechGui.TEXT_DIM, false);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        dimInactive(g);
        g.pose().popPose();
        FurnaceFunction function = menu.function();
        FurnaceTier tier = menu.tier();
        Component mode = switch (function) {
            case FUEL -> Component.translatable("caricraft.furnace.mode.fuel");
            case FACTORY -> Component.translatable("caricraft.furnace.mode.factory", tier.lanes());
            case GENERATOR -> Component.translatable("caricraft.furnace.mode.generator");
        };
        int y = CaritechFurnaceMenu.STATUS_Y;
        g.drawString(font, mode, 8, y, CaritechGui.TEAL, false);
        String rate = EnergyText.format(menu.rate());
        Component power = switch (function) {
            case FUEL -> Component.translatable("caricraft.furnace.power.fuel", menu.rate());
            case FACTORY -> Component.translatable("caricraft.furnace.power.factory", rate);
            case GENERATOR -> Component.translatable("caricraft.furnace.power.generator", rate);
        };
        g.drawString(font, power, 8, y + 10, CaritechGui.TEXT, false);
        g.drawString(font, Component.translatable("caricraft.furnace.modules", menu.speedUpgrades(), menu.efficiencyUpgrades(),
                menu.capacityUpgrades()), 8, y + 20, CaritechGui.TEXT_DIM, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        int ex = leftPos + CaritechFurnaceMenu.ENERGY_X;
        int ey = topPos + CaritechFurnaceMenu.ENERGY_Y;
        if (mouseX >= ex - 1 && mouseX <= ex + 9 && mouseY >= ey - 1 && mouseY <= ey + CaritechFurnaceMenu.ENERGY_H + 1) {
            g.renderComponentTooltip(font, List.of(Component.translatable("caricraft.furnace.energy",
                    EnergyText.format(menu.energy()), EnergyText.format(menu.capacity()))), mouseX, mouseY);
        }
    }
}
