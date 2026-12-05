package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.block.ModBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import team.reborn.energy.api.EnergyStorage;

/** Tipos de bloque con datos de Caritech y su energía para la API común (Team Reborn Energy). */
public final class ModBlockEntities {
    public static final BlockEntityType<BatteryBlockEntity> BATTERY = BlockEntityType.Builder.of(BatteryBlockEntity::new,
            ModBlocks.BATTERY_COPPER, ModBlocks.BATTERY_IRON, ModBlocks.BATTERY_DIAMOND, ModBlocks.BATTERY_NETHERITE, ModBlocks.BATTERY_STELLAR)
            .build(null);
    public static final BlockEntityType<SolarPanelBlockEntity> SOLAR_PANEL = BlockEntityType.Builder.of(SolarPanelBlockEntity::new,
            ModBlocks.SOLAR_PANEL, ModBlocks.SOLAR_PANEL_ADVANCED, ModBlocks.SOLAR_PANEL_ELITE, ModBlocks.LUNAR_PANEL).build(null);
    public static final BlockEntityType<WindTurbineBlockEntity> WIND_TURBINE = BlockEntityType.Builder.of(WindTurbineBlockEntity::new,
            ModBlocks.WIND_TURBINE).build(null);
    public static final BlockEntityType<SculkResonatorBlockEntity> SCULK_RESONATOR = BlockEntityType.Builder.of(SculkResonatorBlockEntity::new,
            ModBlocks.SCULK_RESONATOR).build(null);
    public static final BlockEntityType<RanchGeneratorBlockEntity> RANCH_GENERATOR = BlockEntityType.Builder.of(RanchGeneratorBlockEntity::new,
            ModBlocks.RANCH_GENERATOR).build(null);
    public static final BlockEntityType<RanchCollectorBlockEntity> RANCH_COLLECTOR = BlockEntityType.Builder.of(RanchCollectorBlockEntity::new,
            ModBlocks.RANCH_COLLECTOR).build(null);
    public static final BlockEntityType<VillageMillBlockEntity> VILLAGE_MILL = BlockEntityType.Builder.of(VillageMillBlockEntity::new,
            ModBlocks.VILLAGE_MILL).build(null);
    public static final BlockEntityType<ThermoGeneratorBlockEntity> THERMO_GENERATOR = BlockEntityType.Builder.of(ThermoGeneratorBlockEntity::new,
            ModBlocks.THERMO_GENERATOR).build(null);
    public static final BlockEntityType<HydroTurbineBlockEntity> HYDRO_TURBINE = BlockEntityType.Builder.of(HydroTurbineBlockEntity::new,
            ModBlocks.HYDRO_TURBINE).build(null);
    public static final BlockEntityType<VoltDynamoBlockEntity> VOLT_DYNAMO = BlockEntityType.Builder.of(VoltDynamoBlockEntity::new,
            ModBlocks.VOLT_DYNAMO).build(null);
    public static final BlockEntityType<SteamBoilerBlockEntity> STEAM_BOILER = BlockEntityType.Builder.of(SteamBoilerBlockEntity::new,
            ModBlocks.STEAM_BOILER).build(null);
    public static final BlockEntityType<StellarCoreBlockEntity> STELLAR_CORE = BlockEntityType.Builder.of(StellarCoreBlockEntity::new,
            ModBlocks.STELLAR_CORE).build(null);

    public static final BlockEntityType<MinterBlockEntity> MINTER = BlockEntityType.Builder.of(MinterBlockEntity::new,
            ModBlocks.MINTER).build(null);
    public static final BlockEntityType<OreProcessorBlockEntity> ORE_PROCESSOR = BlockEntityType.Builder.of(OreProcessorBlockEntity::new,
            ModBlocks.ORE_PROCESSOR).build(null);
    public static final BlockEntityType<PotionDistillerBlockEntity> POTION_DISTILLER = BlockEntityType.Builder.of(PotionDistillerBlockEntity::new,
            ModBlocks.POTION_DISTILLER).build(null);

    public static final BlockEntityType<ClubTerminalBlockEntity> CLUB_TERMINAL = BlockEntityType.Builder.of(ClubTerminalBlockEntity::new,
            ModBlocks.CLUB_TERMINAL).build(null);

    public static final BlockEntityType<CaritechFurnaceBlockEntity> CARITECH_FURNACE = BlockEntityType.Builder.of(CaritechFurnaceBlockEntity::new,
            ModBlocks.FURNACES.values().toArray(new net.minecraft.world.level.block.Block[0])).build(null);

    public static final BlockEntityType<TombstoneBlockEntity> TOMBSTONE = BlockEntityType.Builder.of(TombstoneBlockEntity::new,
            ModBlocks.TOMBSTONE).build(null);

    public static final BlockEntityType<PlayerGraveBlockEntity> PLAYER_GRAVE = BlockEntityType.Builder.of(PlayerGraveBlockEntity::new,
            ModBlocks.PLAYER_GRAVE).build(null);

    private ModBlockEntities() {
    }

    public static void register() {
        reg("battery", BATTERY);
        reg("solar_panel", SOLAR_PANEL);
        reg("wind_turbine", WIND_TURBINE);
        reg("sculk_resonator", SCULK_RESONATOR);
        reg("ranch_generator", RANCH_GENERATOR);
        reg("ranch_collector", RANCH_COLLECTOR);
        reg("village_mill", VILLAGE_MILL);
        reg("thermo_generator", THERMO_GENERATOR);
        reg("hydro_turbine", HYDRO_TURBINE);
        reg("volt_dynamo", VOLT_DYNAMO);
        reg("steam_boiler", STEAM_BOILER);
        reg("stellar_core", STELLAR_CORE);
        reg("minter", MINTER);
        reg("ore_processor", ORE_PROCESSOR);
        reg("potion_distiller", POTION_DISTILLER);
        reg("club_terminal", CLUB_TERMINAL);
        reg("tombstone", TOMBSTONE);
        reg("player_grave", PLAYER_GRAVE);
        reg("caritech_furnace", CARITECH_FURNACE);
        // Energía para la API común: cualquier mod que la use (Oritech, Tech Reborn…) se conecta a Caritech.
        energy(BATTERY);
        energy(SOLAR_PANEL);
        energy(WIND_TURBINE);
        energy(SCULK_RESONATOR);
        energy(RANCH_GENERATOR);
        energy(VILLAGE_MILL);
        energy(THERMO_GENERATOR);
        energy(HYDRO_TURBINE);
        energy(VOLT_DYNAMO);
        energy(STEAM_BOILER);
        energy(STELLAR_CORE);
        energy(MINTER);
        energy(ORE_PROCESSOR);
        energy(POTION_DISTILLER);
        energy(CLUB_TERMINAL);
        energy(CARITECH_FURNACE);
    }

    private static <T extends MachineBlockEntity> void energy(BlockEntityType<T> type) {
        EnergyStorage.SIDED.registerForBlockEntity((be, side) -> side == null ? be.energy() : be.sideStorage(side), type);
    }

    private static void reg(String id, BlockEntityType<?> type) {
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CaricraftConstants.id(id), type);
    }
}
