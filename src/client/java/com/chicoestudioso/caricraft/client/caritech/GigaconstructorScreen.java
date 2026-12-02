package com.chicoestudioso.caricraft.client.caritech;

import com.chicoestudioso.caricraft.core.gadget.GadgetRules;
import com.chicoestudioso.caricraft.core.gadget.GigaRecipes;
import com.chicoestudioso.caricraft.item.EnergyText;
import com.chicoestudioso.caricraft.menu.GigaconstructorMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pantalla del Gigaconstructor: a la izquierda, la energía guardada y los huecos de descargar y cargar; a la derecha, lo que
 * se puede fabricar con lo que llevas (en rojo lo que falta). Fabricar lo hace el servidor.
 */
public class GigaconstructorScreen extends AbstractContainerScreen<GigaconstructorMenu> {
    private static final int ROWS_X = 76;
    private static final int ROWS_Y = 18;
    private static final int ROW_H = 21;
    private final List<Button> craft = new ArrayList<>();

    public GigaconstructorScreen(GigaconstructorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = GigaconstructorMenu.WIDTH;
        imageHeight = GigaconstructorMenu.HEIGHT;
        inventoryLabelX = GigaconstructorMenu.INV_X;
        inventoryLabelY = GigaconstructorMenu.INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        craft.clear();
        for (int i = 0; i < GigaRecipes.ALL.size(); i++) {
            int index = i;
            Button b = Button.builder(Component.translatable("caricraft.gigaconstructor.craft"), btn -> {
                if (minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
                }
            }).bounds(leftPos + imageWidth - 58, topPos + ROWS_Y + i * ROW_H + 1, 52, 16).build();
            craft.add(addRenderableWidget(b));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (int i = 0; i < craft.size(); i++) {
            craft.get(i).active = canCraft(GigaRecipes.ALL.get(i));
        }
    }

    private int have(String item) {
        return minecraft == null || minecraft.player == null ? 0 : minecraft.player.getInventory().countItem(GigaconstructorMenu.item(item));
    }

    private boolean canCraft(GigaRecipes.Recipe recipe) {
        if (minecraft != null && minecraft.player != null && minecraft.player.isCreative()) {
            return true;
        }
        for (Map.Entry<String, Integer> e : recipe.ingredients().entrySet()) {
            if (have(e.getKey()) < e.getValue()) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        CaritechGui.panel(g, x, y, imageWidth, imageHeight);
        CaritechGui.slots(g, menu, x, y);
        CaritechGui.energyBar(g, x + 9, y + 20, 10, 92, menu.energy(), GadgetRules.GIGA_BUFFER);
        // Flechas: lo de descargar entra a la barra y lo de la barra sale al de cargar
        g.drawString(font, "◀", x + 21, y + GigaconstructorMenu.DISCHARGE_Y + 4, CaritechGui.TEAL, false);
        g.drawString(font, "▶", x + 21, y + GigaconstructorMenu.CHARGE_Y + 4, CaritechGui.TEAL, false);
        for (int i = 0; i < GigaRecipes.ALL.size(); i++) {
            GigaRecipes.Recipe r = GigaRecipes.ALL.get(i);
            int ry = y + ROWS_Y + i * ROW_H;
            CaritechGui.box(g, x + ROWS_X - 2, ry, x + imageWidth - 4 - (x + ROWS_X - 2), ROW_H - 2, CaritechGui.PANEL_LIGHT);
            g.renderItem(new ItemStack(GigaconstructorMenu.item(r.result())), x + ROWS_X, ry + 1);
            int ix = x + ROWS_X + 22;
            for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) {
                g.renderItem(new ItemStack(GigaconstructorMenu.item(e.getKey())), ix, ry + 1);
                ix += 19;
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, CaritechGui.TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, CaritechGui.TEXT_DIM, false);
        g.drawString(font, Component.translatable("caricraft.gigaconstructor.discharge"), 22, GigaconstructorMenu.DISCHARGE_Y - 10,
                CaritechGui.TEXT_DIM, false);
        g.drawString(font, Component.translatable("caricraft.gigaconstructor.charge"), 22, GigaconstructorMenu.CHARGE_Y - 10,
                CaritechGui.TEXT_DIM, false);
        // Cantidades de cada ingrediente, en verde si hay y en rojo si falta
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        boolean creative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();
        for (int i = 0; i < GigaRecipes.ALL.size(); i++) {
            GigaRecipes.Recipe r = GigaRecipes.ALL.get(i);
            int ry = ROWS_Y + i * ROW_H;
            int ix = ROWS_X + 22;
            for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) {
                String n = String.valueOf(e.getValue());
                int color = creative || have(e.getKey()) >= e.getValue() ? CaritechGui.GOOD : CaritechGui.BAD;
                g.drawString(font, n, ix + 17 - font.width(n), ry + 10, color, true);
                ix += 19;
            }
        }
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        int x = leftPos;
        int y = topPos;
        if (mouseX >= x + 8 && mouseX < x + 20 && mouseY >= y + 19 && mouseY < y + 113) {
            g.renderComponentTooltip(font, List.of(Component.translatable("caricraft.gigaconstructor.energy"),
                    Component.literal(EnergyText.format(menu.energy()) + " / " + EnergyText.format(GadgetRules.GIGA_BUFFER) + " E")
                            .withStyle(ChatFormatting.AQUA)), mouseX, mouseY);
            return;
        }
        for (int i = 0; i < GigaRecipes.ALL.size(); i++) {
            GigaRecipes.Recipe r = GigaRecipes.ALL.get(i);
            int ry = y + ROWS_Y + i * ROW_H + 1;
            if (mouseY < ry || mouseY >= ry + 16) {
                continue;
            }
            if (mouseX >= x + ROWS_X && mouseX < x + ROWS_X + 16) {
                g.renderTooltip(font, new ItemStack(GigaconstructorMenu.item(r.result())), mouseX, mouseY);
                return;
            }
            int ix = x + ROWS_X + 22;
            for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) {
                if (mouseX >= ix && mouseX < ix + 16) {
                    ItemStack stack = new ItemStack(GigaconstructorMenu.item(e.getKey()));
                    g.renderComponentTooltip(font, List.of(stack.getHoverName(),
                            Component.translatable("caricraft.gigaconstructor.have", have(e.getKey()), e.getValue())
                                    .withStyle(have(e.getKey()) >= e.getValue() ? ChatFormatting.GREEN : ChatFormatting.RED)), mouseX, mouseY);
                    return;
                }
                ix += 19;
            }
        }
    }
}
