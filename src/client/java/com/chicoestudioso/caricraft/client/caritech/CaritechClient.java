package com.chicoestudioso.caricraft.client.caritech;

import com.chicoestudioso.caricraft.item.GadgetItem;
import com.chicoestudioso.caricraft.menu.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;

/** Parte del cliente de Caritech 4: pantallas del Gigaconstructor, del portabaterías y de ajustes, y la vista previa. */
public final class CaritechClient {
    private CaritechClient() {
    }

    public static void register() {
        MenuScreens.register(ModMenus.GIGACONSTRUCTOR, GigaconstructorScreen::new);
        MenuScreens.register(ModMenus.BATTERY_PACK, BatteryPackScreen::new);
        MenuScreens.register(ModMenus.CARITECH_FURNACE, CaritechFurnaceScreen::new);
        GadgetItem.openSettings = hand -> Minecraft.getInstance().setScreen(new GadgetScreen(hand));
        GadgetPreview.register();
    }
}
