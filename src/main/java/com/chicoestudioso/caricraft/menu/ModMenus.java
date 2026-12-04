package com.chicoestudioso.caricraft.menu;

import com.chicoestudioso.caricraft.CaricraftConstants;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

/**
 * Menús con huecos de Caricraft (los que no son el CariPhone): el Gigaconstructor, el portabaterías, los hornos de Caritech y
 * la mochila de Poké Balls.
 */
public final class ModMenus {
    public static final MenuType<GigaconstructorMenu> GIGACONSTRUCTOR = new MenuType<>(GigaconstructorMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<BatteryPackMenu> BATTERY_PACK = new MenuType<>(BatteryPackMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<CaritechFurnaceMenu> CARITECH_FURNACE = new MenuType<>(CaritechFurnaceMenu::new, FeatureFlags.VANILLA_SET);
    public static final MenuType<BallBagMenu> BALL_BAG = new MenuType<>(BallBagMenu::new, FeatureFlags.VANILLA_SET);

    private ModMenus() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.MENU, CaricraftConstants.id("gigaconstructor"), GIGACONSTRUCTOR);
        Registry.register(BuiltInRegistries.MENU, CaricraftConstants.id("battery_pack"), BATTERY_PACK);
        Registry.register(BuiltInRegistries.MENU, CaricraftConstants.id("caritech_furnace"), CARITECH_FURNACE);
        Registry.register(BuiltInRegistries.MENU, CaricraftConstants.id("ball_bag"), BALL_BAG);
    }
}
