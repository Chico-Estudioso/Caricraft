package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.BatteryBlockEntity;
import com.chicoestudioso.caricraft.block.entity.ModBlockEntities;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Batería de Caritech (cobre, hierro o diamante). La cara con la luz roja es la salida; la llave inglesa la gira. */
public class BatteryBlock extends MachineBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private final EnergyTier tier;
    private final MapCodec<BatteryBlock> codec;

    public BatteryBlock(EnergyTier tier, Properties properties) {
        super(properties, "caricraft.caritech.tooltip.battery");
        this.tier = tier;
        this.codec = simpleCodec(p -> new BatteryBlock(tier, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public EnergyTier tier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // La salida mira hacia quien la pone (como un dispensador).
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BatteryBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != ModBlockEntities.BATTERY ? null
                : (lvl, pos, st, be) -> BatteryBlockEntity.tick(lvl, pos, st, (BatteryBlockEntity) be);
    }
}
