package com.chicoestudioso.caricraft.client.block;

import com.chicoestudioso.caricraft.block.CompressedBlock;
import com.chicoestudioso.caricraft.block.CompressedBlocks;
import com.chicoestudioso.caricraft.core.compress.Compression;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/**
 * Cliente de los bloques comprimidos: el marco va en la capa con recorte (sus huecos son transparentes) y la textura del
 * bloque original se oscurece un poco más en cada nivel (tinte 0 del modelo).
 */
public final class CompressedBlocksClient {
    private CompressedBlocksClient() {
    }

    public static void register() {
        Block[] blocks = CompressedBlocks.all().toArray(new Block[0]);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), blocks);
        ColorProviderRegistry.BLOCK.register((state, level, pos, tintIndex) ->
                tintIndex == 0 && state.getBlock() instanceof CompressedBlock block ? tint(block.tier()) : -1, blocks);
        ColorProviderRegistry.ITEM.register((stack, tintIndex) ->
                tintIndex == 0 && stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CompressedBlock block
                        ? tint(block.tier()) : -1, blocks);
    }

    /** Gris opaco que multiplica la textura: más oscuro cuanto mayor es el nivel. */
    static int tint(int tier) {
        int v = Math.round(255 * Compression.shade(tier));
        return 0xFF000000 | v << 16 | v << 8 | v;
    }
}
