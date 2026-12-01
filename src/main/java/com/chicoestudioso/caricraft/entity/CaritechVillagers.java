package com.chicoestudioso.caricraft.entity;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.core.caritech.Concentrate;
import com.chicoestudioso.caricraft.item.CaritechItems;
import com.google.common.collect.ImmutableSet;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Técnico de Caritech: un aldeano normal que se queda con el oficio al ponerle un Terminal Caritech como puesto de
 * trabajo. Compra concentrados de mena por esmeraldas (comercio de aldeano) y, junto al terminal, por Carins.
 */
public final class CaritechVillagers {
    public static final ResourceKey<PoiType> TERMINAL_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
            CaricraftConstants.id("caritech_terminal"));
    public static VillagerProfession TECHNICIAN;

    private CaritechVillagers() {
    }

    public static void register() {
        PointOfInterestHelper.register(TERMINAL_POI.location(), 1, 1, ModBlocks.CARITECH_TERMINAL);
        TECHNICIAN = Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, CaricraftConstants.id("caritech_technician"),
                new VillagerProfession("caritech_technician", holder -> holder.is(TERMINAL_POI), holder -> holder.is(TERMINAL_POI),
                        ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_TOOLSMITH));
        // Nivel 1: carbón, cobre e hierro · 2: oro, lapislázuli y redstone · 3: cuarzo y esmeralda · 4: diamante · 5: netherita.
        trade(1, Concentrate.COAL, Concentrate.COPPER, Concentrate.IRON);
        trade(2, Concentrate.GOLD, Concentrate.LAPIS, Concentrate.REDSTONE);
        trade(3, Concentrate.QUARTZ, Concentrate.EMERALD);
        trade(4, Concentrate.DIAMOND);
        trade(5, Concentrate.NETHERITE);
    }

    private static void trade(int level, Concentrate... concentrates) {
        TradeOfferHelper.registerVillagerOffers(TECHNICIAN, level, factories -> {
            for (Concentrate c : concentrates) {
                factories.add((entity, random) -> new MerchantOffer(new ItemCost(CaritechItems.CONCENTRATES.get(c), c.units()),
                        new ItemStack(Items.EMERALD, c.emeralds()), 16, 2 + level * 3, 0.05F));
            }
        });
    }

    public static boolean isTechnician(Villager villager) {
        return TECHNICIAN != null && villager.getVillagerData().getProfession() == TECHNICIAN;
    }
}
