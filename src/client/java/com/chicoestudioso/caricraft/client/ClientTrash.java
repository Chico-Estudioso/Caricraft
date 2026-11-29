package com.chicoestudioso.caricraft.client;

import com.chicoestudioso.caricraft.client.mixin.AbstractContainerScreenAccessor;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Papelera en el cliente: un hueco junto al inventario (clic con un objeto para tirarlo, clic sin nada para recuperar
 * lo último) y teclas que funcionan en cualquier contenedor, también en las mochilas de Sophisticated Backpacks:
 * Supr tira el montón señalado y Mayús+Supr todos los de ese tipo. El servidor lo comprueba todo.
 */
public final class ClientTrash {
    private static final int SIZE = 18;
    private static final long RESULT_MILLIS = 3500;
    private static KeyMapping trashKey;
    private static KeyMapping undoKey;
    private static long lastRequest;

    private ClientTrash() {
    }

    public static void register() {
        trashKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caricraft.trash", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_DELETE, CaricraftClient.KEY_CATEGORY));
        undoKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caricraft.trash_undo", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CaricraftClient.KEY_CATEGORY));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container) || screen instanceof CreativeModeInventoryScreen) {
                return;
            }
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) -> onKey(container, key, scancode));
            ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> renderResult(container, graphics));
            if (screen instanceof InventoryScreen) {
                if (ClientPhoneState.snapshot() == null) {
                    requestSnapshot();
                }
                ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> onClick(container, mouseX, mouseY));
                ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> render(container, graphics, mouseX, mouseY));
            }
        });
    }

    /** Pide al servidor los datos del móvil (como mucho cada 5 s) si aún no han llegado. */
    static void requestSnapshot() {
        long now = System.currentTimeMillis();
        if (now - lastRequest < 5_000 || !ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
            return;
        }
        lastRequest = now;
        ClientPlayNetworking.send(PhoneActionPayload.of(PhoneAction.REQUEST_SNAPSHOT));
    }

    /** Lo cobrado (o por qué no se ha podido tirar) encima del inventario durante unos segundos. */
    private static void renderResult(AbstractContainerScreen<?> screen, GuiGraphics g) {
        ClientPhoneState.Notification result = ClientPhoneState.lastTrashResult();
        if (result == null) {
            return;
        }
        long age = System.currentTimeMillis() - result.createdAt();
        if (age > RESULT_MILLIS) {
            return;
        }
        float fade = age < RESULT_MILLIS - 800 ? 1f : (RESULT_MILLIS - age) / 800f;
        int alpha = Math.max(16, (int) (255 * fade));
        Font font = Minecraft.getInstance().font;
        Component text = com.chicoestudioso.caricraft.client.phone.PhoneText.format(ClientPhoneState.snapshot(), result.key(), result.args())
                .withStyle(!result.success() ? ChatFormatting.RED
                        : result.key().endsWith("_cap") || result.key().endsWith("_last") || result.key().endsWith("_exhausted")
                        ? ChatFormatting.GOLD : ChatFormatting.GREEN);
        List<FormattedCharSequence> lines = font.split(text, Math.max(100, screen.width - 24));
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) screen;
        int height = lines.size() * 10;
        int y = a.caricraft$topPos() - height - 6;
        if (y < 2) {
            y = Math.min(screen.height - height - 2, a.caricraft$topPos() + a.caricraft$imageHeight() + 4);
        }
        int width = 0;
        for (FormattedCharSequence line : lines) {
            width = Math.max(width, font.width(line));
        }
        int left = screen.width / 2 - width / 2;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(left - 4, y - 3, left + width + 4, y + height + 1, (int) (alpha * 0.8f) << 24);
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            g.drawString(font, line, screen.width / 2 - font.width(line) / 2, y + i * 10, 0xFFFFFF | alpha << 24);
        }
        g.pose().popPose();
    }

    private static PhoneSnapshot.TrashView view() {
        PhoneSnapshot snapshot = ClientPhoneState.snapshot();
        return snapshot == null ? null : snapshot.trash();
    }

    private static boolean enabled() {
        PhoneSnapshot.TrashView view = view();
        return view != null && view.enabled();
    }

    private static void send(PhoneAction action, String arg1, String arg2) {
        ClientPlayNetworking.send(new PhoneActionPayload(action, arg1, arg2));
    }

    /** Devuelve falso para que la pantalla no reciba la tecla (ya la ha usado la papelera). */
    private static boolean onKey(AbstractContainerScreen<?> screen, int key, int scancode) {
        if (!enabled() || typing(screen)) {
            return true;
        }
        if (trashKey.matches(key, scancode)) {
            Slot slot = ((AbstractContainerScreenAccessor) screen).caricraft$hoveredSlot();
            if (slot == null || !slot.hasItem()) {
                return true;
            }
            send(PhoneAction.TRASH_SLOT, screen.getMenu().containerId + ":" + slot.index, Screen.hasShiftDown() ? "all" : "one");
            return false;
        }
        if (undoKey.matches(key, scancode)) {
            send(PhoneAction.TRASH_UNDO, "", "");
            return false;
        }
        return true;
    }

    /** Escribiendo en un cuadro de texto, Supr borra texto: no se toca. */
    private static boolean typing(Screen screen) {
        return screen.getFocused() instanceof EditBox box && box.isFocused();
    }

    private static int x(AbstractContainerScreen<?> screen) {
        return ((AbstractContainerScreenAccessor) screen).caricraft$leftPos() - SIZE - 6;
    }

    private static int y(AbstractContainerScreen<?> screen) {
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) screen;
        return a.caricraft$topPos() + a.caricraft$imageHeight() - SIZE - 6;
    }

    private static boolean over(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        int x = x(screen);
        int y = y(screen);
        return mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
    }

    private static boolean onClick(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        if (!enabled() || !over(screen, mouseX, mouseY)) {
            return true;
        }
        if (!screen.getMenu().getCarried().isEmpty()) {
            send(PhoneAction.TRASH_CURSOR, String.valueOf(screen.getMenu().containerId), "");
        } else {
            send(PhoneAction.TRASH_UNDO, "", "");
        }
        return false;
    }

    private static void render(AbstractContainerScreen<?> screen, GuiGraphics g, int mouseX, int mouseY) {
        PhoneSnapshot.TrashView view = view();
        if (view == null || !view.enabled()) {
            return;
        }
        int x = x(screen);
        int y = y(screen);
        boolean hover = over(screen, mouseX, mouseY);
        // Hueco con el estilo de los del inventario.
        g.fill(x - 1, y - 1, x + SIZE, y + SIZE, 0xFF373737);         // sombra arriba a la izquierda
        g.fill(x, y, x + SIZE + 1, y + SIZE + 1, 0xFFFFFFFF);          // brillo abajo a la derecha
        g.fill(x, y, x + SIZE, y + SIZE, hover ? 0xFFA8A8A8 : 0xFF8B8B8B);
        ItemStack last = lastStack(view);
        if (!last.isEmpty()) {
            g.renderItem(last, x + 1, y + 1);
            g.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, 0x60300000); // velo rojizo: está en la basura
        } else {
            // Cubo de basura dibujado: tapa, asa y cuerpo con rayas.
            int c = 0xFF505050;
            g.fill(x + 6, y + 2, x + 12, y + 3, c);
            g.fill(x + 3, y + 3, x + 15, y + 5, c);
            g.fill(x + 4, y + 6, x + 14, y + 16, c);
            g.fill(x + 6, y + 7, x + 7, y + 15, 0xFF8B8B8B);
            g.fill(x + 8, y + 7, x + 10, y + 15, 0xFF8B8B8B);
            g.fill(x + 11, y + 7, x + 12, y + 15, 0xFF8B8B8B);
        }
        if (hover) {
            g.renderComponentTooltip(Minecraft.getInstance().font, tooltip(view, last), mouseX, mouseY);
        }
    }

    private static ItemStack lastStack(PhoneSnapshot.TrashView view) {
        if (view.lastItem() == null || view.lastItem().isEmpty()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(view.lastItem());
        return id == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(id));
    }

    private static List<Component> tooltip(PhoneSnapshot.TrashView view, ItemStack last) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("caricraft.trash.title").withStyle(ChatFormatting.GOLD));
        Component key = trashKey.getTranslatedKeyMessage();
        lines.add(Component.translatable("caricraft.trash.help_key", key).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("caricraft.trash.help_all", key).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("caricraft.trash.help_drop").withStyle(ChatFormatting.GRAY));
        if (!last.isEmpty()) {
            lines.add(Component.translatable("caricraft.trash.help_undo", com.chicoestudioso.caricraft.client.phone.PhoneText.number(view.lastCount()),
                    last.getHoverName()).withStyle(ChatFormatting.YELLOW));
        }
        if (!"none".equals(view.currency())) {
            Component currency = Component.translatable("caricraft.trash.currency." + view.currency());
            lines.add(Component.translatable("caricraft.trash.help_money", currency).withStyle(ChatFormatting.DARK_GRAY));
            if (view.remaining() >= 0) {
                lines.add(Component.translatable("caricraft.trash.help_remaining",
                        com.chicoestudioso.caricraft.client.phone.PhoneText.number(view.remaining()),
                        com.chicoestudioso.caricraft.client.phone.PhoneText.number(view.cap()), currency).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        return lines;
    }
}
