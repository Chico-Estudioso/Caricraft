package com.chicoestudioso.caricraft.client;

import com.chicoestudioso.caricraft.client.mixin.AbstractContainerScreenAccessor;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ordenar inventario: un botón pequeño encima de cada inventario ordenable (el del jugador y el del cofre, barril,
 * caja de shulker…), el clic central sobre un hueco y una tecla configurable. Lo ordena el servidor. En las pantallas
 * de Sophisticated Backpacks y Storage no se dibuja nada: ya traen su propio botón y su clic central.
 */
public final class ClientSort {
    private static final int SIZE = 9;
    private static KeyMapping sortKey;

    private ClientSort() {
    }

    /** Un inventario ordenable de la pantalla: un hueco suyo (para el servidor) y dónde va el botón. */
    private record Section(Slot sample, int x, int y) {
    }

    public static void register() {
        sortKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caricraft.sort", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE, CaricraftClient.KEY_CATEGORY));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container) || screen instanceof CreativeModeInventoryScreen
                    || ownSorting(screen)) {
                return;
            }
            ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> onClick(container, mouseX, mouseY, button));
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) -> onKey(container, key, scancode));
            ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> render(container, graphics, mouseX, mouseY));
        });
    }

    /** Pantallas que ya ordenan solas (Sophisticated Backpacks y Sophisticated Storage). */
    private static boolean ownSorting(Object screen) {
        return screen.getClass().getName().startsWith("net.p3pp3rf1y.sophisticated");
    }

    private static boolean creative() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.isCreative();
    }

    private static void sort(AbstractContainerScreen<?> screen, Slot slot) {
        ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.SORT_INVENTORY, screen.getMenu().containerId + ":" + slot.index, ""));
    }

    private static boolean onClick(AbstractContainerScreen<?> screen, double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (Section section : sections(screen)) {
                if (over(section, mouseX, mouseY)) {
                    sort(screen, section.sample());
                    return false;
                }
            }
            return true;
        }
        // En creativo el clic central copia objetos: no se toca.
        if (sortKey.matchesMouse(button) && !creative()) {
            Slot hovered = ((AbstractContainerScreenAccessor) screen).caricraft$hoveredSlot();
            if (hovered != null && sortable(screen, hovered)) {
                sort(screen, hovered);
                return false;
            }
        }
        return true;
    }

    private static boolean onKey(AbstractContainerScreen<?> screen, int key, int scancode) {
        if (!sortKey.matches(key, scancode) || screen.getFocused() instanceof EditBox box && box.isFocused()) {
            return true;
        }
        Slot hovered = ((AbstractContainerScreenAccessor) screen).caricraft$hoveredSlot();
        if (hovered != null && sortable(screen, hovered)) {
            sort(screen, hovered);
            return false;
        }
        return true;
    }

    private static boolean over(Section section, double mouseX, double mouseY) {
        return mouseX >= section.x() && mouseX < section.x() + SIZE && mouseY >= section.y() && mouseY < section.y() + SIZE;
    }

    /** Huecos normales del mismo inventario que {@code slot} (del jugador, solo la mochila de 27). */
    private static List<Slot> group(AbstractContainerScreen<?> screen, Slot target) {
        List<Slot> group = new ArrayList<>();
        boolean player = target.container instanceof Inventory;
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container != target.container) {
                continue;
            }
            if (player && (slot.getContainerSlot() < Inventory.getSelectionSize() || slot.getContainerSlot() >= Inventory.INVENTORY_SIZE)) {
                continue;
            }
            group.add(slot);
        }
        return group;
    }

    private static boolean plain(Slot slot) {
        return slot.getClass() == Slot.class || slot.getClass() == ShulkerBoxSlot.class;
    }

    private static boolean sortable(AbstractContainerScreen<?> screen, Slot slot) {
        List<Slot> group = group(screen, slot);
        return group.size() >= 5 && group.contains(slot) && group.stream().allMatch(Slot::isActive) && group.stream().allMatch(ClientSort::plain);
    }

    /** Un botón por inventario ordenable, arriba a la derecha de sus huecos. */
    private static List<Section> sections(AbstractContainerScreen<?> screen) {
        Map<Object, Slot> first = new IdentityHashMap<>();
        for (Slot slot : screen.getMenu().slots) {
            first.putIfAbsent(slot.container, slot);
        }
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) screen;
        List<Section> sections = new ArrayList<>();
        for (Slot sample : first.values()) {
            List<Slot> group = group(screen, sample);
            if (group.isEmpty()) {
                continue;
            }
            Slot representative = group.get(0);
            if (!sortable(screen, representative)) {
                continue;
            }
            int maxX = Integer.MIN_VALUE;
            int minY = Integer.MAX_VALUE;
            for (Slot slot : group) {
                maxX = Math.max(maxX, slot.x);
                minY = Math.min(minY, slot.y);
            }
            sections.add(new Section(representative, a.caricraft$leftPos() + maxX + 16 - SIZE, a.caricraft$topPos() + minY - SIZE - 2));
        }
        return sections;
    }

    private static void render(AbstractContainerScreen<?> screen, GuiGraphics g, int mouseX, int mouseY) {
        for (Section section : sections(screen)) {
            int x = section.x();
            int y = section.y();
            boolean hover = over(section, mouseX, mouseY);
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.fill(x, y, x + SIZE, y + SIZE, hover ? 0xFF6F8FCF : 0xFF8B8B8B);
            g.fill(x, y, x + SIZE, y + 1, 0xFFFFFFFF);
            g.fill(x, y, x + 1, y + SIZE, 0xFFFFFFFF);
            g.fill(x, y + SIZE - 1, x + SIZE, y + SIZE, 0xFF373737);
            g.fill(x + SIZE - 1, y, x + SIZE, y + SIZE, 0xFF373737);
            // Icono: tres rayas de largo creciente (ordenar).
            g.fill(x + 2, y + 2, x + 4, y + 3, 0xFF202020);
            g.fill(x + 2, y + 4, x + 5, y + 5, 0xFF202020);
            g.fill(x + 2, y + 6, x + 7, y + 7, 0xFF202020);
            g.pose().popPose();
            if (hover) {
                g.renderComponentTooltip(Minecraft.getInstance().font, List.of(
                        Component.translatable("caricraft.sort.title").withStyle(ChatFormatting.GOLD),
                        Component.translatable("caricraft.sort.help", sortKey.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY)),
                        mouseX, mouseY);
            }
        }
    }
}
