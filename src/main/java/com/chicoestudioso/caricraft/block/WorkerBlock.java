package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.WorkerBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * Bloque de una máquina de Caritech que gasta energía. Con algo en la mano se lo ofrece a la máquina (menas, cristal,
 * almas…); si no lo quiere, el objeto hace lo suyo (llave, mejoras). Con la mano vacía, la máquina decide (recoger o
 * información). Al quitarla suelta lo que tenga dentro.
 */
public class WorkerBlock extends MachineBlock {
    private final BiFunction<BlockPos, BlockState, ? extends WorkerBlockEntity> factory;
    private final Supplier<BlockEntityType<? extends WorkerBlockEntity>> type;
    private final MapCodec<WorkerBlock> codec;

    public WorkerBlock(Properties properties, String tooltipKey, BiFunction<BlockPos, BlockState, ? extends WorkerBlockEntity> factory,
                       Supplier<BlockEntityType<? extends WorkerBlockEntity>> type) {
        super(properties, tooltipKey);
        this.factory = factory;
        this.type = type;
        this.codec = simpleCodec(p -> new WorkerBlock(p, tooltipKey, factory, type));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        if (level.isClientSide() || blockEntityType != type.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> WorkerBlockEntity.tick(lvl, pos, st, (WorkerBlockEntity) be);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                              BlockHitResult hit) {
        if (!stack.isEmpty() && level.getBlockEntity(pos) instanceof WorkerBlockEntity worker) {
            if (level.isClientSide()) {
                return worker.acceptsOnClient(stack) ? ItemInteractionResult.SUCCESS : super.useItemOn(stack, state, level, pos, player, hand, hit);
            }
            if (player instanceof ServerPlayer serverPlayer && worker.useHeld(serverPlayer, stack)) {
                return ItemInteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof WorkerBlockEntity worker) {
            worker.useEmpty(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide() || !(placer instanceof ServerPlayer player) || !(level.getBlockEntity(pos) instanceof WorkerBlockEntity worker)) {
            return;
        }
        if (!worker.onPlaced(player)) {
            level.removeBlock(pos, false);
            if (!player.isCreative()) {
                ItemStack back = new ItemStack(this);
                if (!player.getInventory().add(back)) {
                    player.drop(back, false);
                }
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof WorkerBlockEntity worker) {
            if (worker instanceof Container container) {
                Containers.dropContents(level, pos, container);
            }
            worker.onRemoved(server);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
