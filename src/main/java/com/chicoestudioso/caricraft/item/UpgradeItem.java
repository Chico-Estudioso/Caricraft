package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.block.entity.MachineBlockEntity;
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
 * Mejora de Caritech: de velocidad (los generadores generan +50 % cada una) o de capacidad (guardan una vez más su base).
 * Clic derecho sobre la máquina. Hasta 4 de cada tipo; con la llave inglesa (Mayús) se recuperan.
 */
public class UpgradeItem extends Item {
    private final boolean speed;

    public UpgradeItem(boolean speed, Properties properties) {
        super(properties);
        this.speed = speed;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof MachineBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (speed && !machine.acceptsSpeed()) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.upgrade_wrong").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (!machine.addUpgrade(speed)) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.upgrade_full").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (!player.isCreative()) {
            context.getItemInHand().shrink(1);
        }
        context.getLevel().playSound(null, context.getClickedPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6F, 1.4F);
        player.displayClientMessage(machine.info(), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(speed ? "caricraft.caritech.tooltip.speed_upgrade" : "caricraft.caritech.tooltip.capacity_upgrade")
                .withStyle(ChatFormatting.GRAY));
    }
}
