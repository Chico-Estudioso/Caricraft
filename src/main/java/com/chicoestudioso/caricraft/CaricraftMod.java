package com.chicoestudioso.caricraft;

import com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat;
import com.chicoestudioso.caricraft.item.ModItems;
import com.chicoestudioso.caricraft.network.CaricraftNetworking;
import com.chicoestudioso.caricraft.server.CaricraftCommands;
import com.chicoestudioso.caricraft.server.PhoneActionHandler;
import com.chicoestudioso.caricraft.server.ServerEvents;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Punto de entrada común (cliente y servidor). */
public final class CaricraftMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger(CaricraftConstants.MOD_NAME);

    @Override
    public void onInitialize() {
        // Componentes de datos antes que los objetos que los usan.
        com.chicoestudioso.caricraft.item.BallBagData.register();
        com.chicoestudioso.caricraft.item.ToolBeltData.register();
        ModItems.register();
        com.chicoestudioso.caricraft.entity.ModEntities.register();
        // Caritech: bloques, sus datos y energía (Team Reborn Energy), objetos y redes de cables.
        com.chicoestudioso.caricraft.block.ModBlocks.register();
        com.chicoestudioso.caricraft.block.CompressedBlocks.register();
        com.chicoestudioso.caricraft.block.entity.ModBlockEntities.register();
        com.chicoestudioso.caricraft.item.CaritechItems.register();
        com.chicoestudioso.caricraft.menu.ModMenus.register();
        com.chicoestudioso.caricraft.server.gadget.GadgetService.register();
        com.chicoestudioso.caricraft.entity.CaritechVillagers.register();
        com.chicoestudioso.caricraft.server.caritech.CableNetworks.register();
        com.chicoestudioso.caricraft.server.ranch.RanchCollectors.register();
        com.chicoestudioso.caricraft.server.camp.BiomeGpsManager.register();
        com.chicoestudioso.caricraft.server.caritech.MechCombat.register();
        CaricraftNetworking.registerPayloadTypes();
        PhoneActionHandler.register();
        com.chicoestudioso.caricraft.server.lens.PhotoUploads.register();
        com.chicoestudioso.caricraft.server.hud.BlockProbe.register();
        com.chicoestudioso.caricraft.server.belt.ToolBelts.register();
        com.chicoestudioso.caricraft.server.elevator.Elevators.register();
        com.chicoestudioso.caricraft.server.company.BuildingPlanner.register();
        com.chicoestudioso.caricraft.server.apricorn.ApricornPicking.register();
        com.chicoestudioso.caricraft.server.ranch.RanchWatch.register();
        com.chicoestudioso.caricraft.server.graves.PlayerGraves.register();
        ServerEvents.register();
        com.chicoestudioso.caricraft.server.company.CompanyManager.register();
        com.chicoestudioso.caricraft.server.cobbleverse.SellDesk.register();
        CaricraftCommands.register();
        CobblemonCompat.init();
        com.chicoestudioso.caricraft.server.quests.QuestStatsMirror.register();
        // Antes de que arranque ningún servidor: FTB Quests lee el libro al arrancar el mundo.
        com.chicoestudioso.caricraft.server.quests.QuestBookInstaller.autoInstall(
                com.chicoestudioso.caricraft.config.CaricraftConfig.loadOrCreate(
                        net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir()).quests.autoInstall);
        LOGGER.info("{} inicializado (protocolo {}).", CaricraftConstants.MOD_NAME, CaricraftConstants.PROTOCOL_VERSION);
    }
}
