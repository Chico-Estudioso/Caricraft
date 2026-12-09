package com.chicoestudioso.caricraft.client.belt;

import com.chicoestudioso.caricraft.core.belt.BeltRules;
import com.chicoestudioso.caricraft.network.ToolBeltPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Menú radial del cinturón: los huecos en círculo (el 1 arriba y los demás en el sentido de las agujas del reloj) y lo que
 * llevas en la mano en el centro. Manteniendo la tecla, se señala un hueco con el ratón y se suelta la tecla para cambiarlo
 * por lo de la mano; también vale hacer clic en él o pulsar su número. Si se toca la tecla sin mantenerla, el menú se queda
 * abierto hasta elegir, pulsar Esc o volver a pulsar la tecla.
 */
public class ToolBeltRadialScreen extends Screen {
    /** Pulsaciones más cortas que esto dejan el menú abierto en vez de elegir al soltar. */
    private static final long TAP_MILLIS = 250;
    private static final int CELL = 22;
    private static final int DEAD_ZONE = 18;

    private final KeyMapping key;
    private final long openedAt = System.currentTimeMillis();
    private boolean sticky;
    private List<ItemStack> items = List.of();
    private int hovered = -1;

    public ToolBeltRadialScreen(KeyMapping key) {
        super(Component.translatable("caricraft.tool_belt.radial.title"));
        this.key = key;
    }

    @Override
    protected void init() {
        refresh();
    }

    private void refresh() {
        Minecraft mc = Minecraft.getInstance();
        items = mc.player == null ? List.of() : ToolBeltClient.beltContents(mc.player);
    }

    private int radius() {
        return 34 + items.size() * 5;
    }

    @Override
    public void tick() {
        refresh();
        if (items.isEmpty()) {
            onClose();
            return;
        }
        if (sticky || keyDown()) {
            return;
        }
        if (hovered >= 0) {
            choose(hovered);
        } else if (System.currentTimeMillis() - openedAt < TAP_MILLIS) {
            sticky = true;
        } else {
            onClose();
        }
    }

    /** Si la tecla del cinturón sigue pulsada (con teclado o ratón). */
    private boolean keyDown() {
        InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(key);
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (bound.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, bound.getValue()) == GLFW.GLFW_PRESS;
        }
        return bound.getValue() != InputConstants.UNKNOWN.getValue() && InputConstants.isKeyDown(window, bound.getValue());
    }

    private void choose(int slot) {
        if (slot >= 0 && slot < items.size() && ClientPlayNetworking.canSend(ToolBeltPayload.TYPE)) {
            ClientPlayNetworking.send(new ToolBeltPayload(ToolBeltPayload.SWAP, slot));
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2;
        int cy = height / 2;
        int n = items.size();
        hovered = BeltRules.sectorAt(mouseX - cx, mouseY - cy, n, DEAD_ZONE);
        int r = radius();
        // Anillo de fondo.
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            int px = cx + (int) Math.round(Math.sin(a) * r);
            int py = cy - (int) Math.round(Math.cos(a) * r);
            g.fill(px - 1, py - 1, px + 2, py + 2, 0x60FFFFFF);
        }
        for (int i = 0; i < n; i++) {
            double a = BeltRules.sectorAngle(i, n);
            int x = cx + (int) Math.round(Math.sin(a) * r) - CELL / 2;
            int y = cy - (int) Math.round(Math.cos(a) * r) - CELL / 2;
            boolean selected = i == hovered;
            g.fill(x - 1, y - 1, x + CELL + 1, y + CELL + 1, selected ? 0xFFFFD866 : 0xFF202020);
            g.fill(x, y, x + CELL, y + CELL, selected ? 0xF0705A20 : 0xD0303030);
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                g.renderItem(stack, x + 3, y + 3);
                g.renderItemDecorations(font, stack, x + 3, y + 3);
            }
            g.drawString(font, String.valueOf(i + 1), x + 1, y + 1, selected ? 0xFFFFFF : 0xA0A0A0, true);
        }
        // Centro: lo que llevas en la mano.
        Minecraft mc = Minecraft.getInstance();
        ItemStack hand = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
        g.fill(cx - 13, cy - 13, cx + 13, cy + 13, 0xC0101010);
        if (!hand.isEmpty()) {
            g.renderItem(hand, cx - 8, cy - 8);
        }
        Component label;
        if (hovered >= 0 && !items.get(hovered).isEmpty()) {
            label = items.get(hovered).getHoverName();
        } else if (hovered >= 0) {
            label = Component.translatable(hand.isEmpty() ? "caricraft.tool_belt.radial.empty" : "caricraft.tool_belt.radial.store");
        } else {
            label = Component.translatable(sticky ? "caricraft.tool_belt.radial.help_click" : "caricraft.tool_belt.radial.help_release",
                    key.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY);
        }
        g.drawCenteredString(font, label, cx, cy + r + CELL / 2 + 6, 0xFFFFFF);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // Sin desenfoque: se sigue viendo el mundo, solo un poco oscurecido.
        g.fill(0, 0, width, height, 0x50000000);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int sector = BeltRules.sectorAt(mouseX - width / 2.0, mouseY - height / 2.0, items.size(), DEAD_ZONE);
        if (sector >= 0) {
            choose(sector);
        } else {
            onClose();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
            int slot = keyCode - GLFW.GLFW_KEY_1;
            if (slot < items.size()) {
                choose(slot);
            }
            return true;
        }
        if (sticky && key.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
