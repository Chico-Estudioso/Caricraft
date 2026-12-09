package com.chicoestudioso.caricraft.client.belt;

import com.chicoestudioso.caricraft.client.CaricraftClient;
import com.chicoestudioso.caricraft.client.mixin.AbstractContainerScreenAccessor;
import com.chicoestudioso.caricraft.item.ModItems;
import com.chicoestudioso.caricraft.item.ToolBeltData;
import com.chicoestudioso.caricraft.item.ToolBeltItem;
import com.chicoestudioso.caricraft.menu.ModMenus;
import com.chicoestudioso.caricraft.network.ToolBeltPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Cinturón de herramientas en el cliente: la tecla del menú radial (G de serie; la R de Cobblemon y REI no se pisa), otra
 * (sin asignar de serie) para abrir el cinturón puesto, el hueco del cinturón puesto junto al inventario, su ventana y el
 * dibujo del cinturón en los jugadores. Todo lo que cambia objetos lo hace el servidor.
 */
public final class ToolBeltClient {
    private static final int SIZE = 18;
    private static KeyMapping radialKey;
    private static KeyMapping openKey;

    private ToolBeltClient() {
    }

    public static void register() {
        radialKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caricraft.tool_belt", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CaricraftClient.KEY_CATEGORY));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caricraft.tool_belt_open", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CaricraftClient.KEY_CATEGORY));
        MenuScreens.register(ModMenus.TOOL_BELT, ToolBeltScreen::new);
        ClientTickEvents.END_CLIENT_TICK.register(ToolBeltClient::tick);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof InventoryScreen inventory) {
                ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> onClick(inventory, mouseX, mouseY, button));
                ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> render(inventory, graphics, mouseX, mouseY));
            }
        });
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerRenderer player) {
                helper.register(new ToolBeltLayer(player, context.getItemInHandRenderer()));
            }
        });
    }

    public static KeyMapping radialKey() {
        return radialKey;
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            return;
        }
        while (radialKey.consumeClick()) {
            if (client.screen == null && !player.isSpectator()) {
                openRadial(client, player);
            }
        }
        while (openKey.consumeClick()) {
            if (client.screen == null && ClientPlayNetworking.canSend(ToolBeltPayload.TYPE)) {
                ClientPlayNetworking.send(new ToolBeltPayload(ToolBeltPayload.OPEN_WORN, 0));
            }
        }
    }

    private static void openRadial(Minecraft client, LocalPlayer player) {
        int source = ToolBeltData.findSource(player);
        if (source == ToolBeltData.SOURCE_NONE) {
            player.displayClientMessage(Component.translatable("caricraft.tool_belt.none").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (source == player.getInventory().selected) {
            player.displayClientMessage(Component.translatable("caricraft.tool_belt.in_hand").withStyle(ChatFormatting.RED), true);
            return;
        }
        client.setScreen(new ToolBeltRadialScreen(radialKey));
    }

    /** Lo que lleva el cinturón que se usa con la tecla, para pintarlo (vacío si no hay). */
    static List<ItemStack> beltContents(LocalPlayer player) {
        int source = ToolBeltData.findSource(player);
        return source == ToolBeltData.SOURCE_NONE ? List.of() : ToolBeltData.contents(ToolBeltData.beltAt(player, source));
    }

    // --- Hueco del cinturón puesto, a la izquierda del inventario (encima del de la papelera) ---

    private static int x(AbstractContainerScreen<?> screen) {
        return ((AbstractContainerScreenAccessor) screen).caricraft$leftPos() - SIZE - 6;
    }

    private static int y(AbstractContainerScreen<?> screen) {
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) screen;
        return a.caricraft$topPos() + a.caricraft$imageHeight() - 2 * SIZE - 12;
    }

    private static boolean over(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        int x = x(screen);
        int y = y(screen);
        return mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
    }

    private static boolean onClick(InventoryScreen screen, double mouseX, double mouseY, int button) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !over(screen, mouseX, mouseY) || !ClientPlayNetworking.canSend(ToolBeltPayload.TYPE)) {
            return true;
        }
        ItemStack carried = screen.getMenu().getCarried();
        ItemStack worn = ToolBeltData.worn(mc.player);
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && carried.isEmpty()) {
            if (!worn.isEmpty()) {
                ClientPlayNetworking.send(new ToolBeltPayload(ToolBeltPayload.OPEN_WORN, 0));
            }
            return false;
        }
        if (carried.isEmpty() ? !worn.isEmpty() : carried.getItem() instanceof ToolBeltItem && carried.getCount() == 1) {
            ClientPlayNetworking.send(new ToolBeltPayload(ToolBeltPayload.CURSOR, screen.getMenu().containerId));
        }
        return false;
    }

    private static void render(InventoryScreen screen, GuiGraphics g, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        int x = x(screen);
        int y = y(screen);
        boolean hover = over(screen, mouseX, mouseY);
        g.fill(x - 1, y - 1, x + SIZE, y + SIZE, 0xFF373737);
        g.fill(x, y, x + SIZE + 1, y + SIZE + 1, 0xFFFFFFFF);
        g.fill(x, y, x + SIZE, y + SIZE, hover ? 0xFFA8A8A8 : 0xFF8B8B8B);
        ItemStack worn = ToolBeltData.worn(mc.player);
        if (!worn.isEmpty()) {
            g.renderItem(worn, x + 1, y + 1);
        } else {
            // Silueta: el cinturón en gris para que se vea qué va ahí.
            g.renderItem(new ItemStack(ModItems.TOOL_BELT), x + 1, y + 1);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + SIZE, y + SIZE, 0xA08B8B8B);
            g.pose().popPose();
        }
        if (hover && screen.getMenu().getCarried().isEmpty()) {
            g.renderComponentTooltip(mc.font, tooltip(worn), mouseX, mouseY);
        }
    }

    private static List<Component> tooltip(ItemStack worn) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("caricraft.tool_belt.slot.title").withStyle(ChatFormatting.GOLD));
        if (!worn.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            List<Component> belt = worn.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL);
            lines.addAll(belt);
            lines.add(Component.translatable("caricraft.tool_belt.slot.take").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("caricraft.tool_belt.slot.open").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("caricraft.tool_belt.slot.empty").withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("caricraft.tool_belt.slot.key", radialKey.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }
}
