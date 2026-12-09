package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.core.belt.BeltRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Bolsa para el cinturón: junto a un cinturón en la mesa de trabajo le añade un hueco (hasta 9). */
public class BeltPouchItem extends Item {
    public BeltPouchItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.belt_pouch.tooltip", BeltRules.MAX_SLOTS).withStyle(ChatFormatting.GRAY));
    }
}
