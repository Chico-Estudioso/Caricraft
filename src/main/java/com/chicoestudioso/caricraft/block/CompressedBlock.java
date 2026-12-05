package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.core.compress.Compression;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Bloque comprimido: guarda 9^nivel bloques de {@link #base()}. Se comporta como un bloque sólido normal (sin caer ni girar)
 * con el sonido y la herramienta del original, más duro cuanto mayor es el nivel.
 */
public class CompressedBlock extends Block {
    private final Block base;
    private final int tier;

    public CompressedBlock(Block base, int tier, Properties properties) {
        super(properties);
        this.base = base;
        this.tier = tier;
    }

    public Block base() {
        return base;
    }

    public int tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.compressed.tooltip", Compression.group(Compression.blocks(tier)), base.getName())
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("caricraft.compressed.tooltip_craft").withStyle(ChatFormatting.DARK_GRAY));
    }
}
