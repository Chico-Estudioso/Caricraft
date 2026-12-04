package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.PlayerGraveBlockEntity;
import com.chicoestudioso.caricraft.server.graves.PlayerGraves;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lápida de un jugador: sale donde muere con lo que llevaba encima. Clic derecho (su dueño o, si el servidor lo permite, su
 * compañero de dúo) devuelve los objetos y la quita. No se puede romper, ni la mueven pistones ni explosiones; si algo la
 * quita igualmente (un comando, otro mod), suelta lo que guardaba para que no se pierda.
 */
public class PlayerGraveBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final MapCodec<PlayerGraveBlock> CODEC = simpleCodec(PlayerGraveBlock::new);
    private static final VoxelShape NS = Block.box(2, 0, 5, 14, 15, 11);
    private static final VoxelShape EW = Block.box(5, 0, 2, 11, 15, 14);

    public PlayerGraveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlayerGraveBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof PlayerGraveBlockEntity grave) {
            PlayerGraves.open(serverPlayer, pos, grave);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Si la quitan sin recogerla (un comando, otro mod), suelta lo que guardaba y deja de salir en la app. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            if (level.getBlockEntity(pos) instanceof PlayerGraveBlockEntity grave) {
                for (PlayerGraveBlockEntity.Entry entry : grave.take()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), entry.stack());
                }
            }
            PlayerGraves.forget(serverLevel, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
