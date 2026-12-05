package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.GeneratorBlockEntity;
import com.chicoestudioso.caricraft.block.entity.StructureGeneratorBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * Controlador de un multibloque de Caritech 6 (caldera de vapor o núcleo estelar): mira hacia quien lo pone y se ilumina
 * mientras genera. Con combustible en la mano lo mete en su hueco; con la mano vacía devuelve lo que sobra (cubos vacíos) o
 * dice cómo está. Al quitarlo suelta lo que tenga dentro.
 */
public class StructureGeneratorBlock extends GeneratorBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private final MapCodec<StructureGeneratorBlock> codec;

    public StructureGeneratorBlock(Properties properties, String tooltipKey,
                                   BiFunction<BlockPos, BlockState, ? extends GeneratorBlockEntity> factory,
                                   Supplier<BlockEntityType<? extends GeneratorBlockEntity>> type) {
        super(properties, tooltipKey, factory, type);
        this.codec = simpleCodec(p -> new StructureGeneratorBlock(p, tooltipKey, factory, type));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                              BlockHitResult hit) {
        if (!stack.isEmpty() && level.getBlockEntity(pos) instanceof StructureGeneratorBlockEntity generator && generator.isFuel(stack)) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                generator.insertHeld(serverPlayer, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof StructureGeneratorBlockEntity generator) {
            if (!generator.giveLeftover(serverPlayer)) {
                serverPlayer.displayClientMessage(generator.info(), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof StructureGeneratorBlockEntity generator) {
            Containers.dropContents(level, pos, generator);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
