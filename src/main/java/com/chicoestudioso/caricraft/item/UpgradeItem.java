package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.block.entity.MachineBlockEntity;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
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
 * Módulo de mejora de Caritech ({@link UpgradeKind}): velocidad, capacidad, eficiencia o alcance. Clic derecho sobre la
 * máquina. Hasta 4 de cada tipo; con la llave inglesa (Mayús) o desde la pantalla del horno se recuperan.
 */
public class UpgradeItem extends Item {
    private final UpgradeKind kind;

    public UpgradeItem(UpgradeKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public UpgradeKind kind() {
        return kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof MachineBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        switch (machine.addUpgrade(kind)) {
            case WRONG -> {
                player.displayClientMessage(Component.translatable("caricraft.caritech.upgrade_wrong." + kind.id()).withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            case FULL -> {
                player.displayClientMessage(Component.translatable("caricraft.caritech.upgrade_full").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            case ADDED -> {
            }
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
        lines.add(Component.translatable("caricraft.caritech.tooltip." + kind.id() + "_upgrade").withStyle(ChatFormatting.GRAY));
    }
}
