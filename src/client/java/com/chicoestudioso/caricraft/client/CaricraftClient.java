package com.chicoestudioso.caricraft.client;

import com.chicoestudioso.caricraft.client.phone.PhoneScreen;
import com.chicoestudioso.caricraft.item.CariPhoneItem;
import com.chicoestudioso.caricraft.item.PhoneBinding;
import com.chicoestudioso.caricraft.network.PhoneNotifyPayload;
import com.chicoestudioso.caricraft.network.PhoneSnapshotPayload;
import com.chicoestudioso.caricraft.network.PhotoDataPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Inicializador del cliente: tecla, receptores de red y apertura del CariPhone. */
public final class CaricraftClient implements ClientModInitializer {
    public static final String KEY_CATEGORY = "key.categories.caricraft";
    private static KeyMapping openPhoneKey;

    @Override
    public void onInitializeClient() {
        CariPhoneItem.setClientOpener(CaricraftClient::openPhone);
        CariPhoneItem.setWorkshopOpener(tab -> {
            com.chicoestudioso.caricraft.client.phone.PhoneScreen screen = new com.chicoestudioso.caricraft.client.phone.PhoneScreen();
            screen.openWorkshop(tab);
            Minecraft.getInstance().setScreen(screen);
        });

        openPhoneKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.caricraft.open_phone", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, KEY_CATEGORY));

        com.chicoestudioso.caricraft.block.CommunalChestBlock.setClientOpener(pos ->
                com.chicoestudioso.caricraft.client.company.CommunalChestScreen.open());
        ClientTrash.register();
        com.chicoestudioso.caricraft.client.phone.MechTooltip.register();
        ClientSort.register();
        com.chicoestudioso.caricraft.client.belt.ToolBeltClient.register();
        com.chicoestudioso.caricraft.client.elevator.ElevatorClient.register();
        com.chicoestudioso.caricraft.client.apricorn.ApricornPickerPreview.register();
        com.chicoestudioso.caricraft.client.company.TownPlanClient.register();
        com.chicoestudioso.caricraft.client.phone.CobbleRanchPages.register();
        com.chicoestudioso.caricraft.client.caritech.CaritechClient.register();
        com.chicoestudioso.caricraft.client.block.CompressedBlocksClient.register();
        net.minecraft.client.gui.screens.MenuScreens.register(com.chicoestudioso.caricraft.menu.ModMenus.BALL_BAG,
                com.chicoestudioso.caricraft.client.ballbag.BallBagScreen::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.chicoestudioso.caricraft.entity.ModEntities.COMPANION,
                com.chicoestudioso.caricraft.client.company.CompanionRenderer::new);
        // Clic derecho sobre un compañero: su pantalla de interacción (al estilo de Minecraft Comes Alive).
        com.chicoestudioso.caricraft.entity.CompanionEntity.setClientOpener(com.chicoestudioso.caricraft.client.company.CompanionScreen::open);
        ClientTickEvents.END_CLIENT_TICK.register(ClientPhotos::tick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPhoneKey.consumeClick()) {
                if (client.player != null && client.screen == null
                        && client.player.getInventory().contains(stack -> PhoneBinding.usableBy(stack, client.player.getUUID()))) {
                    openPhone();
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(PhoneSnapshotPayload.TYPE,
                (payload, context) -> ClientPhoneState.acceptSnapshot(payload.json()));
        ClientPlayNetworking.registerGlobalReceiver(PhoneNotifyPayload.TYPE,
                (payload, context) -> ClientPhoneState.acceptNotification(payload));
        ClientPlayNetworking.registerGlobalReceiver(PhotoDataPayload.TYPE,
                (payload, context) -> ClientPhotos.accept(payload.photoId(), payload.png()));
        // Pide los datos al entrar: sin ellos la papelera del inventario no aparece hasta abrir el móvil.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ClientTrash.requestSnapshot());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientPhoneState.clear();
            NotificationHud.clear();
            com.chicoestudioso.caricraft.client.hud.BlockHud.clear();
            ClientPhotos.clear();
            com.chicoestudioso.caricraft.client.company.CompanionSkins.clear();
        });
        HudRenderCallback.EVENT.register(NotificationHud::render);
        // HUD de bloques (nombre, mod, cultivos y energía de lo que se mira); se apaga en Ajustes.
        com.chicoestudioso.caricraft.client.hud.BlockHud.register();
    }

    public static KeyMapping openPhoneKey() {
        return openPhoneKey;
    }

    public static void openPhone() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new PhoneScreen());
    }
}
