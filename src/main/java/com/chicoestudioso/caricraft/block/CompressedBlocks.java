package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.core.compress.Compression;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registro de los bloques comprimidos: uno por bloque de {@link Compression#BASES} y nivel, con su objeto, y su pestaña del
 * modo creativo. Las recetas, el botín y los modelos son datos (ver {@code tools/compressed_blocks.py}).
 */
public final class CompressedBlocks {
    private static final List<CompressedBlock> ALL = new ArrayList<>();

    private CompressedBlocks() {
    }

    /** Todos, en el orden de la pestaña (por bloque y, dentro, del nivel I al IX). */
    public static List<CompressedBlock> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static void register() {
        for (String baseId : Compression.BASES) {
            Block base = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(baseId));
            if (base == Blocks.AIR) {
                throw new IllegalStateException("No existe el bloque de Minecraft " + baseId);
            }
            for (int tier = 1; tier <= Compression.TIERS; tier++) {
                // Copia el sonido, el color en el mapa, la herramienta que pide y demás del original, no su botín.
                BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofLegacyCopy(base)
                        .mapColor(base.defaultMapColor())
                        .strength(Compression.hardness(base.defaultDestroyTime(), tier),
                                Compression.resistance(base.getExplosionResistance(), tier));
                CompressedBlock block = new CompressedBlock(base, tier, properties);
                ResourceLocation id = CaricraftConstants.id(Compression.id(baseId, tier));
                Registry.register(BuiltInRegistries.BLOCK, id, block);
                Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties()));
                ALL.add(block);
            }
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CaricraftConstants.id("compressed"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(ALL.get(0)))
                .title(Component.translatable("itemGroup.caricraft.compressed"))
                .displayItems((params, output) -> ALL.forEach(output::accept))
                .build());
    }
}
