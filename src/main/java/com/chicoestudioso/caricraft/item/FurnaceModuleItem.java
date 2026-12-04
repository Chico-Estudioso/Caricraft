package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.block.entity.CaritechFurnaceBlockEntity;
import com.chicoestudioso.caricraft.core.caritech.FurnaceFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/**
 * Módulo de función de los hornos de Caritech: fábrica (funde en varias líneas a la vez con energía) o generador (quema
 * el combustible y da energía). Clic derecho sobre el horno; solo cabe uno y se saca desde su pantalla o con la llave.
 */
public class FurnaceModuleItem extends Item {
    private final FurnaceFunction function;

    public FurnaceModuleItem(FurnaceFunction function, Properties properties) {
        super(properties);
        this.function = function;
    }

    public FurnaceFunction function() {
        return function;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof CaritechFurnaceBlockEntity furnace)) {
            if (!context.getLevel().isClientSide() && context.getPlayer() instanceof ServerPlayer player
                    && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof com.chicoestudioso.caricraft.block.entity.MachineBlockEntity) {
                player.displayClientMessage(Component.translatable("caricraft.caritech.function.only_furnace").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (!furnace.setFunction(function)) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.function.full",
                    CaritechFurnaceBlockEntity.functionName(furnace.function())).withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (!player.isCreative()) {
            context.getItemInHand().shrink(1);
        }
        context.getLevel().playSound(null, context.getClickedPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
        player.displayClientMessage(Component.translatable("caricraft.caritech.function.installed",
                CaritechFurnaceBlockEntity.functionName(function)).withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.caritech.tooltip." + function.id() + "_module").withStyle(ChatFormatting.GRAY));
    }
}
