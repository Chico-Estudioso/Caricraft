package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.block.BatteryBlock;
import com.chicoestudioso.caricraft.block.CableBlock;
import com.chicoestudioso.caricraft.block.WindTurbineBlock;
import com.chicoestudioso.caricraft.block.entity.MachineBlockEntity;
import com.chicoestudioso.caricraft.server.caritech.CableNetworks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Llave inglesa de Caritech: clic derecho gira baterías y aerogeneradores y dice la información; con Mayús desmonta la
 * máquina o el cable (se recoge con sus mejoras, sin perder nada).
 */
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
        }
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        boolean machine = level.getBlockEntity(pos) instanceof MachineBlockEntity;
        boolean cable = state.getBlock() instanceof CableBlock;
        if (!machine && !cable) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            dismantle(level, pos, state, player);
            return InteractionResult.SUCCESS;
        }
        if (state.hasProperty(BatteryBlock.FACING)) {
            Direction next = Direction.values()[(state.getValue(BatteryBlock.FACING).ordinal() + 1) % 6];
            level.setBlock(pos, state.setValue(BatteryBlock.FACING, next), Block.UPDATE_ALL);
            CableNetworks.invalidate(level);
        } else if (state.hasProperty(WindTurbineBlock.FACING)) {
            level.setBlock(pos, state.setValue(WindTurbineBlock.FACING, state.getValue(WindTurbineBlock.FACING).getClockWise()), Block.UPDATE_ALL);
        }
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 1.6F);
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity be) {
            player.displayClientMessage(be.info(), true);
        } else {
            player.displayClientMessage(CableNetworks.info(level, pos), true);
        }
        return InteractionResult.SUCCESS;
    }

    /** Desmonta: el bloque y sus mejoras van al inventario (o al suelo). */
    private static void dismantle(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity be) {
            int[] upgrades = be.takeUpgrades();
            give(player, new ItemStack(CaritechItems.SPEED_UPGRADE, upgrades[0]));
            give(player, new ItemStack(CaritechItems.CAPACITY_UPGRADE, upgrades[1]));
        }
        ItemStack drop = new ItemStack(state.getBlock().asItem());
        if (level.getBlockEntity(pos) instanceof com.chicoestudioso.caricraft.block.entity.BatteryBlockEntity battery
                && battery.energy().getAmount() > 0) {
            // La batería se lleva su energía.
            drop.set(team.reborn.energy.api.EnergyStorage.ENERGY_COMPONENT, battery.energy().getAmount());
        }
        give(player, drop);
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 0.9F);
        player.displayClientMessage(Component.translatable("caricraft.caritech.dismantled", state.getBlock().getName()), true);
    }

    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.caritech.tooltip.wrench").withStyle(ChatFormatting.GRAY));
    }
}
