package com.chicoestudioso.caricraft.block;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Carcasa de un multibloque de Caritech 6 (caldera de vapor o núcleo estelar): un bloque normal con su descripción. */
public class CasingBlock extends Block {
    private final String tooltipKey;

    public CasingBlock(Properties properties, String tooltipKey) {
        super(properties);
        this.tooltipKey = tooltipKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY));
    }
}
