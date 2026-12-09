package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.block.ElevatorBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Objeto del ascensor: el nombre lleva el color («Ascensor (rojo)») y la descripción explica cómo se usa. */
public final class ElevatorBlockItem extends BlockItem {
    public ElevatorBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        DyeColor color = ElevatorBlock.colorOf(stack);
        return Component.translatable("block.caricraft.elevator.colored", Component.translatable("color.minecraft." + color.getName()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("caricraft.elevator.tooltip.jump").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("caricraft.elevator.tooltip.sneak").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("caricraft.elevator.tooltip.color").withStyle(ChatFormatting.DARK_GRAY));
    }
}
