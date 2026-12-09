package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.block.entity.GeneratorBlockEntity;
import com.chicoestudioso.caricraft.block.entity.ModBlockEntities;
import com.chicoestudioso.caricraft.block.entity.RanchGeneratorBlockEntity;
import com.chicoestudioso.caricraft.block.entity.VillageMillBlockEntity;
import com.chicoestudioso.caricraft.core.caritech.FurnaceTier;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.chicoestudioso.caricraft.item.CaritechItems;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Bloques de Caritech: cables, baterías, generadores, máquinas y hornos. */
public final class ModBlocks {
    /** En el orden de la pestaña del modo creativo. */
    public static final List<Block> ALL = new ArrayList<>();

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties cable() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.8F).sound(SoundType.WOOL).noOcclusion();
    }

    public static final CableBlock CABLE_COPPER = new CableBlock(EnergyTier.COPPER, cable());
    public static final CableBlock CABLE_IRON = new CableBlock(EnergyTier.IRON, cable());
    public static final CableBlock CABLE_GOLD = new CableBlock(EnergyTier.GOLD, cable());
    public static final CableBlock CABLE_DIAMOND = new CableBlock(EnergyTier.DIAMOND, cable());
    public static final CableBlock CABLE_NETHERITE = new CableBlock(EnergyTier.NETHERITE, cable());
    public static final CableBlock CABLE_STELLAR = new CableBlock(EnergyTier.STELLAR, cable().lightLevel(state -> 5));
    public static final BatteryBlock BATTERY_COPPER = new BatteryBlock(EnergyTier.COPPER, metal());
    public static final BatteryBlock BATTERY_IRON = new BatteryBlock(EnergyTier.IRON, metal());
    public static final BatteryBlock BATTERY_DIAMOND = new BatteryBlock(EnergyTier.DIAMOND, metal());
    public static final BatteryBlock BATTERY_NETHERITE = new BatteryBlock(EnergyTier.NETHERITE, metal().strength(10.0F, 1200.0F));
    public static final BatteryBlock BATTERY_STELLAR = new BatteryBlock(EnergyTier.STELLAR, metal().strength(10.0F, 1200.0F).lightLevel(state -> 7));
    public static final SolarPanelBlock SOLAR_PANEL = new SolarPanelBlock(metal().noOcclusion(), "caricraft.caritech.tooltip.solar_panel");
    public static final SolarPanelBlock SOLAR_PANEL_ADVANCED = new SolarPanelBlock(metal().noOcclusion(),
            "caricraft.caritech.tooltip.solar_panel_advanced");
    public static final SolarPanelBlock SOLAR_PANEL_ELITE = new SolarPanelBlock(metal().noOcclusion(),
            "caricraft.caritech.tooltip.solar_panel_elite");
    public static final SolarPanelBlock LUNAR_PANEL = new SolarPanelBlock(metal().noOcclusion().lightLevel(state -> 3),
            "caricraft.caritech.tooltip.lunar_panel");
    public static final WindTurbineBlock WIND_TURBINE = new WindTurbineBlock(metal(), "caricraft.caritech.tooltip.wind_turbine");
    public static final SculkResonatorBlock SCULK_RESONATOR = new SculkResonatorBlock(metal().lightLevel(state -> 4).sound(SoundType.SCULK_SENSOR),
            "caricraft.caritech.tooltip.sculk_resonator");
    @SuppressWarnings("unchecked")
    public static final GeneratorBlock RANCH_GENERATOR = new GeneratorBlock(metal(), "caricraft.caritech.tooltip.ranch_generator",
            RanchGeneratorBlockEntity::new,
            () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.RANCH_GENERATOR);
    @SuppressWarnings("unchecked")
    public static final GeneratorBlock VILLAGE_MILL = new GeneratorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F)
            .sound(SoundType.WOOD), "caricraft.caritech.tooltip.village_mill", VillageMillBlockEntity::new,
            () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.VILLAGE_MILL);

    // ------------------------------------------------------------------ Caritech 6: generadores pesados
    @SuppressWarnings("unchecked")
    public static final GeneratorBlock THERMO_GENERATOR = new GeneratorBlock(metal().lightLevel(state -> 6), "caricraft.caritech.tooltip.thermo_generator",
            com.chicoestudioso.caricraft.block.entity.ThermoGeneratorBlockEntity::new,
            () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.THERMO_GENERATOR);
    @SuppressWarnings("unchecked")
    public static final GeneratorBlock HYDRO_TURBINE = new GeneratorBlock(metal(), "caricraft.caritech.tooltip.hydro_turbine",
            com.chicoestudioso.caricraft.block.entity.HydroTurbineBlockEntity::new,
            () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.HYDRO_TURBINE);
    @SuppressWarnings("unchecked")
    public static final GeneratorBlock VOLT_DYNAMO = new GeneratorBlock(metal().lightLevel(state -> 5), "caricraft.caritech.tooltip.volt_dynamo",
            com.chicoestudioso.caricraft.block.entity.VoltDynamoBlockEntity::new,
            () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.VOLT_DYNAMO);
    /** Carcasa de la caldera de vapor (26 forman el cubo con el controlador). */
    public static final Block BOILER_CASING = new CasingBlock(metal(), "caricraft.caritech.tooltip.boiler_casing");
    @SuppressWarnings("unchecked")
    public static final StructureGeneratorBlock STEAM_BOILER = new StructureGeneratorBlock(metal()
            .lightLevel(state -> state.getValue(StructureGeneratorBlock.LIT) ? 13 : 0), "caricraft.caritech.tooltip.steam_boiler",
            com.chicoestudioso.caricraft.block.entity.SteamBoilerBlockEntity::new,
            () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.STEAM_BOILER);
    /** Carcasa del núcleo estelar (26 forman el cubo con el controlador). */
    public static final Block STELLAR_CASING = new CasingBlock(metal().strength(10.0F, 1200.0F).lightLevel(state -> 4),
            "caricraft.caritech.tooltip.stellar_casing");
    @SuppressWarnings("unchecked")
    public static final StructureGeneratorBlock STELLAR_CORE = new StructureGeneratorBlock(metal().strength(10.0F, 1200.0F)
            .lightLevel(state -> state.getValue(StructureGeneratorBlock.LIT) ? 15 : 6), "caricraft.caritech.tooltip.stellar_core",
            com.chicoestudioso.caricraft.block.entity.StellarCoreBlockEntity::new,
            () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.STELLAR_CORE);

    @SuppressWarnings("unchecked")
    public static final WorkerBlock MINTER = new WorkerBlock(metal().lightLevel(state -> 6), "caricraft.caritech.tooltip.minter",
            com.chicoestudioso.caricraft.block.entity.MinterBlockEntity::new,
            () -> (BlockEntityType<? extends com.chicoestudioso.caricraft.block.entity.WorkerBlockEntity>) (BlockEntityType<?>) ModBlockEntities.MINTER);
    @SuppressWarnings("unchecked")
    public static final WorkerBlock ORE_PROCESSOR = new WorkerBlock(metal(), "caricraft.caritech.tooltip.ore_processor",
            com.chicoestudioso.caricraft.block.entity.OreProcessorBlockEntity::new,
            () -> (BlockEntityType<? extends com.chicoestudioso.caricraft.block.entity.WorkerBlockEntity>) (BlockEntityType<?>) ModBlockEntities.ORE_PROCESSOR);
    @SuppressWarnings("unchecked")
    public static final WorkerBlock POTION_DISTILLER = new WorkerBlock(metal().noOcclusion(), "caricraft.caritech.tooltip.potion_distiller",
            com.chicoestudioso.caricraft.block.entity.PotionDistillerBlockEntity::new,
            () -> (BlockEntityType<? extends com.chicoestudioso.caricraft.block.entity.WorkerBlockEntity>) (BlockEntityType<?>) ModBlockEntities.POTION_DISTILLER);
    /** Terminal del club del casino de la aldea: gasta energía sin parar; sin ella, el casino cierra. */
    @SuppressWarnings("unchecked")
    public static final WorkerBlock CLUB_TERMINAL = new WorkerBlock(metal().lightLevel(state -> 7), "caricraft.caritech.tooltip.club_terminal",
            com.chicoestudioso.caricraft.block.entity.ClubTerminalBlockEntity::new,
            () -> (BlockEntityType<? extends com.chicoestudioso.caricraft.block.entity.WorkerBlockEntity>) (BlockEntityType<?>) ModBlockEntities.CLUB_TERMINAL);
    /** Hornos de Caritech por niveles (Caritech 5): uno por nivel, de cobre a netherita. */
    public static final Map<FurnaceTier, CaritechFurnaceBlock> FURNACES = new EnumMap<>(FurnaceTier.class);

    static {
        for (FurnaceTier tier : FurnaceTier.values()) {
            BlockBehaviour.Properties properties = metal();
            if (tier == FurnaceTier.OBSIDIAN || tier == FurnaceTier.NETHERITE) {
                properties = properties.strength(10.0F, 1200.0F);
            }
            FURNACES.put(tier, new CaritechFurnaceBlock(tier, properties));
        }
    }

    public static final CaritechTerminalBlock CARITECH_TERMINAL = new CaritechTerminalBlock(metal().lightLevel(state -> 3));
    /** Lápida de los aldeanos de la Compañía (no es de Caritech: no va en su pestaña). */
    public static final TombstoneBlock TOMBSTONE = new TombstoneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
            .strength(1.5F, 1200.0F).sound(SoundType.STONE).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));

    /**
     * Lápida de un jugador con lo que llevaba al morir: no se rompe (solo se recoge con clic derecho), ni la mueven pistones
     * ni explosiones. Sin objeto: solo sale al morir.
     */
    public static final PlayerGraveBlock PLAYER_GRAVE = new PlayerGraveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE)
            .strength(-1.0F, 3_600_000.0F).noLootTable().sound(SoundType.DEEPSLATE_BRICKS).noOcclusion().lightLevel(state -> 4)
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));

    /** Cofre comunitario de la aldea (de la Compañía, no de Caritech). */
    /** Recolector del rancho (CobbleCari): cofre que guarda el botín de los ranchos, también el de cuando no estáis. */
    public static final RanchCollectorBlock RANCH_COLLECTOR = new RanchCollectorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(2.5F, 6.0F).sound(SoundType.WOOD));

    public static final CommunalChestBlock COMMUNAL_CHEST = new CommunalChestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(2.5F).sound(SoundType.WOOD).ignitedByLava());
    /** Ascensor: saltar sube al siguiente del mismo color, agacharse baja. Ver docs/ELEVATOR.md. */
    public static final ElevatorBlock ELEVATOR = new ElevatorBlock(BlockBehaviour.Properties.of()
            .mapColor(state -> state.getValue(ElevatorBlock.COLOR).getMapColor()).strength(0.8F).sound(SoundType.WOOL).ignitedByLava());

    private ModBlocks() {
    }

    /** El cable de ese nivel. */
    public static CableBlock cable(EnergyTier tier) {
        return switch (tier) {
            case COPPER -> CABLE_COPPER;
            case IRON -> CABLE_IRON;
            case GOLD -> CABLE_GOLD;
            case DIAMOND -> CABLE_DIAMOND;
            case NETHERITE -> CABLE_NETHERITE;
            case STELLAR -> CABLE_STELLAR;
        };
    }

    public static void register() {
        reg("cable_copper", CABLE_COPPER);
        reg("cable_iron", CABLE_IRON);
        reg("cable_gold", CABLE_GOLD);
        reg("cable_diamond", CABLE_DIAMOND);
        reg("cable_netherite", CABLE_NETHERITE);
        reg("cable_stellar", CABLE_STELLAR);
        reg("battery_copper", BATTERY_COPPER);
        reg("battery_iron", BATTERY_IRON);
        reg("battery_diamond", BATTERY_DIAMOND);
        reg("battery_netherite", BATTERY_NETHERITE);
        reg("battery_stellar", BATTERY_STELLAR);
        reg("solar_panel", SOLAR_PANEL);
        reg("solar_panel_advanced", SOLAR_PANEL_ADVANCED);
        reg("solar_panel_elite", SOLAR_PANEL_ELITE);
        reg("lunar_panel", LUNAR_PANEL);
        reg("wind_turbine", WIND_TURBINE);
        reg("sculk_resonator", SCULK_RESONATOR);
        reg("ranch_generator", RANCH_GENERATOR);
        reg("ranch_collector", RANCH_COLLECTOR);
        reg("village_mill", VILLAGE_MILL);
        reg("thermo_generator", THERMO_GENERATOR);
        reg("hydro_turbine", HYDRO_TURBINE);
        reg("volt_dynamo", VOLT_DYNAMO);
        reg("steam_boiler", STEAM_BOILER);
        reg("boiler_casing", BOILER_CASING);
        reg("stellar_core", STELLAR_CORE);
        reg("stellar_casing", STELLAR_CASING);
        reg("minter", MINTER);
        reg("ore_processor", ORE_PROCESSOR);
        reg("potion_distiller", POTION_DISTILLER);
        reg("caritech_terminal", CARITECH_TERMINAL);
        reg("club_terminal", CLUB_TERMINAL);
        FURNACES.forEach((tier, block) -> reg("caritech_furnace_" + tier.id(), block));
        Registry.register(BuiltInRegistries.BLOCK, CaricraftConstants.id("tombstone"), TOMBSTONE);
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("tombstone"), new BlockItem(TOMBSTONE, new Item.Properties().stacksTo(1)));
        Registry.register(BuiltInRegistries.BLOCK, CaricraftConstants.id("player_grave"), PLAYER_GRAVE);
        Registry.register(BuiltInRegistries.BLOCK, CaricraftConstants.id("communal_chest"), COMMUNAL_CHEST);
        Item communal = new BlockItem(COMMUNAL_CHEST, new Item.Properties());
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("communal_chest"), communal);
        net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> entries.accept(communal));
        Registry.register(BuiltInRegistries.BLOCK, CaricraftConstants.id("elevator"), ELEVATOR);
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id("elevator"),
                new com.chicoestudioso.caricraft.item.ElevatorBlockItem(ELEVATOR, new Item.Properties()));
        net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> {
                    for (net.minecraft.world.item.DyeColor color : net.minecraft.world.item.DyeColor.values()) {
                        entries.accept(ElevatorBlock.stack(ELEVATOR, color));
                    }
                });
    }

    private static void reg(String id, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, CaricraftConstants.id(id), block);
        // Las baterías se llevan con su energía (objeto con energía de la API común).
        Item item = block instanceof BatteryBlock battery
                ? new com.chicoestudioso.caricraft.item.BatteryBlockItem(battery, battery.tier().ordinal() >= EnergyTier.NETHERITE.ordinal()
                        ? new Item.Properties().fireResistant() : new Item.Properties())
                : block instanceof CaritechFurnaceBlock furnace && furnace.tier() == FurnaceTier.NETHERITE
                ? new BlockItem(block, new Item.Properties().fireResistant())
                : block == CABLE_NETHERITE || block == CABLE_STELLAR || block == STELLAR_CORE || block == STELLAR_CASING
                ? new BlockItem(block, new Item.Properties().fireResistant())
                : new BlockItem(block, new Item.Properties());
        Registry.register(BuiltInRegistries.ITEM, CaricraftConstants.id(id), item);
        ALL.add(block);
        CaritechItems.TAB_ORDER.add(item);
    }
}
