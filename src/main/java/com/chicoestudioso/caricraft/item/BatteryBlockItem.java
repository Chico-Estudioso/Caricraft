package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.block.BatteryBlock;
import com.chicoestudioso.caricraft.block.entity.BatteryBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import team.reborn.energy.api.base.SimpleEnergyItem;

import java.util.List;

/**
 * Batería de Caritech como objeto: guarda la energía que tenía al recogerla (con la llave inglesa o rompiéndola) y la
 * devuelve al ponerla. Es un objeto con energía de la API común de Fabric (Team Reborn Energy): la cargan y descargan el
 * Gigaconstructor, el portabaterías y los cargadores de otros mods (como el de Oritech).
 */
public class BatteryBlockItem extends BlockItem implements SimpleEnergyItem {
    private final BatteryBlock battery;

    public BatteryBlockItem(BatteryBlock block, Properties properties) {
        super(block, properties);
        this.battery = block;
    }

    @Override
    public long getEnergyCapacity(ItemStack stack) {
        return BatteryBlockEntity.capacity(battery.tier());
    }

    @Override
    public long getEnergyMaxInput(ItemStack stack) {
        return BatteryBlockEntity.rate(battery.tier()) * 8;
    }

    @Override
    public long getEnergyMaxOutput(ItemStack stack) {
        return BatteryBlockEntity.rate(battery.tier()) * 8;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getStoredEnergy(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13.0 * getStoredEnergy(stack) / Math.max(1, getEnergyCapacity(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x2EC4B6;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.caritech.tooltip.stored", EnergyText.format(getStoredEnergy(stack)),
                EnergyText.format(getEnergyCapacity(stack))).withStyle(ChatFormatting.AQUA));
    }
}
