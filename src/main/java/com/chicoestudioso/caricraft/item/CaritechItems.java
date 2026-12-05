package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.core.caritech.FurnaceFunction;
import com.chicoestudioso.caricraft.core.caritech.FurnaceTier;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Objetos de Caritech (piezas, llave inglesa, módulos, kits de cable y de horno) y su pestaña del modo creativo. */
public final class CaritechItems {
    /** Orden de la pestaña Caritech: bloques primero (los añade {@code ModBlocks}) y luego los objetos. */
    public static final List<Item> TAB_ORDER = new ArrayList<>();

    public static final Item WRENCH = new WrenchItem(new Item.Properties().stacksTo(1));
    public static final Item CIRCUIT = new Item(new Item.Properties());
    /** Circuito avanzado (Caritech 6): pieza de los generadores pesados, los cables y las baterías de más nivel. */
    public static final Item ADVANCED_CIRCUIT = new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON));
    public static final Item COPPER_COIL = new Item(new Item.Properties());
    public static final Item MACHINE_CASING = new Item(new Item.Properties());
    public static final Item SPEED_UPGRADE = new UpgradeItem(UpgradeKind.SPEED, new Item.Properties().stacksTo(16));
    public static final Item CAPACITY_UPGRADE = new UpgradeItem(UpgradeKind.CAPACITY, new Item.Properties().stacksTo(16));
    public static final Item EFFICIENCY_UPGRADE = new UpgradeItem(UpgradeKind.EFFICIENCY, new Item.Properties().stacksTo(16));
    public static final Item RANGE_UPGRADE = new UpgradeItem(UpgradeKind.RANGE, new Item.Properties().stacksTo(16));
    /** Módulos de función de los hornos de Caritech (solo cabe uno): fábrica (varias líneas con energía) o generador. */
    public static final Item FACTORY_MODULE = new FurnaceModuleItem(FurnaceFunction.FACTORY, new Item.Properties().stacksTo(16));
    public static final Item GENERATOR_MODULE = new FurnaceModuleItem(FurnaceFunction.GENERATOR, new Item.Properties().stacksTo(16));
    /** Kits para subir un horno al nivel siguiente (el de cobre, sobre un horno normal). */
    public static final Map<FurnaceTier, Item> FURNACE_KITS = new EnumMap<>(FurnaceTier.class);
    public static final Item CABLE_KIT_IRON = new CableKitItem(EnergyTier.IRON, new Item.Properties().stacksTo(16));
    public static final Item CABLE_KIT_GOLD = new CableKitItem(EnergyTier.GOLD, new Item.Properties().stacksTo(16));
    public static final Item CABLE_KIT_DIAMOND = new CableKitItem(EnergyTier.DIAMOND, new Item.Properties().stacksTo(16));
    public static final Item CABLE_KIT_NETHERITE = new CableKitItem(EnergyTier.NETHERITE, new Item.Properties().stacksTo(16).fireResistant());
    public static final Item CABLE_KIT_STELLAR = new CableKitItem(EnergyTier.STELLAR, new Item.Properties().stacksTo(16).fireResistant()
            .rarity(net.minecraft.world.item.Rarity.RARE));
    /** Orbe mecánico: lo que gasta el Infusor mecánico. Se compra con Carins en la app. */
    public static final Item MECHANICAL_ORB = new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON));
    /** Gadgets de construcción de Caritech 4 (de nivel único) y el portabaterías. Se fabrican en el Gigaconstructor. */
    public static final Item BUILDING_GADGET = new GadgetItem(com.chicoestudioso.caricraft.core.gadget.GadgetKind.BUILDING, new Item.Properties());
    public static final Item EXCHANGING_GADGET = new GadgetItem(com.chicoestudioso.caricraft.core.gadget.GadgetKind.EXCHANGING, new Item.Properties());
    public static final Item DESTRUCTION_GADGET = new GadgetItem(com.chicoestudioso.caricraft.core.gadget.GadgetKind.DESTRUCTION, new Item.Properties());
    public static final Item COPY_PASTE_GADGET = new GadgetItem(com.chicoestudioso.caricraft.core.gadget.GadgetKind.COPY_PASTE, new Item.Properties());
    public static final Item BATTERY_PACK = new BatteryPackItem(new Item.Properties());
    /** Concentrados de mena (procesador de menas) y almas de mob (destilador), uno por tipo. */
    public static final java.util.Map<com.chicoestudioso.caricraft.core.caritech.Concentrate, Item> CONCENTRATES =
            new java.util.EnumMap<>(com.chicoestudioso.caricraft.core.caritech.Concentrate.class);
    public static final java.util.Map<com.chicoestudioso.caricraft.core.caritech.SoulType, Item> SOULS =
            new java.util.EnumMap<>(com.chicoestudioso.caricraft.core.caritech.SoulType.class);

    static {
        for (FurnaceTier tier : FurnaceTier.values()) {
            FURNACE_KITS.put(tier, new FurnaceKitItem(tier, new Item.Properties().stacksTo(16)
                    .rarity(tier == FurnaceTier.NETHERITE ? net.minecraft.world.item.Rarity.RARE : net.minecraft.world.item.Rarity.COMMON)));
        }
        for (com.chicoestudioso.caricraft.core.caritech.Concentrate c : com.chicoestudioso.caricraft.core.caritech.Concentrate.values()) {
            CONCENTRATES.put(c, new Item(new Item.Properties()));
        }
        for (com.chicoestudioso.caricraft.core.caritech.SoulType t : com.chicoestudioso.caricraft.core.caritech.SoulType.values()) {
            SOULS.put(t, new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
        }
    }

    private CaritechItems() {
    }

    public static void register() {
        reg("wrench", WRENCH);
        reg("circuit", CIRCUIT);
        reg("advanced_circuit", ADVANCED_CIRCUIT);
        reg("copper_coil", COPPER_COIL);
        reg("machine_casing", MACHINE_CASING);
        reg("speed_upgrade", SPEED_UPGRADE);
        reg("capacity_upgrade", CAPACITY_UPGRADE);
        reg("efficiency_upgrade", EFFICIENCY_UPGRADE);
        reg("range_upgrade", RANGE_UPGRADE);
        reg("factory_module", FACTORY_MODULE);
        reg("generator_module", GENERATOR_MODULE);
        FURNACE_KITS.forEach((tier, item) -> reg("furnace_kit_" + tier.id(), item));
        reg("cable_kit_iron", CABLE_KIT_IRON);
        reg("cable_kit_gold", CABLE_KIT_GOLD);
        reg("cable_kit_diamond", CABLE_KIT_DIAMOND);
        reg("cable_kit_netherite", CABLE_KIT_NETHERITE);
        reg("cable_kit_stellar", CABLE_KIT_STELLAR);
        reg("mechanical_orb", MECHANICAL_ORB);
        reg("building_gadget", BUILDING_GADGET);
        reg("exchanging_gadget", EXCHANGING_GADGET);
        reg("destruction_gadget", DESTRUCTION_GADGET);
        reg("copy_paste_gadget", COPY_PASTE_GADGET);
        reg("battery_pack", BATTERY_PACK);
        CONCENTRATES.forEach((c, item) -> reg("concentrate_" + c.id(), item));
        SOULS.forEach((t, item) -> reg("soul_" + t.id(), item));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CaricraftConstants.id("caritech"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(com.chicoestudioso.caricraft.block.ModBlocks.SOLAR_PANEL))
                .title(Component.translatable("itemGroup.caricraft.caritech"))
                .displayItems((params, output) -> TAB_ORDER.forEach(output::accept))
                .build());
    }

    /** Objeto del módulo de mejora de ese tipo. */
    public static Item upgrade(UpgradeKind kind) {
        return switch (kind) {
            case SPEED -> SPEED_UPGRADE;
            case CAPACITY -> CAPACITY_UPGRADE;
            case EFFICIENCY -> EFFICIENCY_UPGRADE;
            case RANGE -> RANGE_UPGRADE;
        };
    }

    /** Tipo de concentrado de un objeto, o {@code null}. */
    public static com.chicoestudioso.caricraft.core.caritech.Concentrate concentrate(net.minecraft.world.item.ItemStack stack) {
        for (java.util.Map.Entry<com.chicoestudioso.caricraft.core.caritech.Concentrate, Item> e : CONCENTRATES.entrySet()) {
            if (stack.is(e.getValue())) {
                return e.getKey();
            }
        }
        return null;
    }

    /** Tipo de alma de un objeto, o {@code null}. */
    public static com.chicoestudioso.caricraft.core.caritech.SoulType soul(net.minecraft.world.item.ItemStack stack) {
        for (java.util.Map.Entry<com.chicoestudioso.caricraft.core.caritech.SoulType, Item> e : SOULS.entrySet()) {
            if (stack.is(e.getValue())) {
                return e.getKey();
            }
        }
        return null;
    }

    private static void reg(String id, Item item) {
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id(id), item);
        TAB_ORDER.add(item);
    }
}
