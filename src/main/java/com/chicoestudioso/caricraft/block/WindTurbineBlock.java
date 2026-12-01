package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.GeneratorBlockEntity;
import com.chicoestudioso.caricraft.block.entity.ModBlockEntities;
import com.chicoestudioso.caricraft.block.entity.WindTurbineBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Aerogenerador canalizado de Caritech: un rotor dentro de un tubo (como una aspiradora al revés), sin aspas gigantes ni
 * animaciones pesadas: el rotor gira con una textura animada.
 */
public class WindTurbineBlock extends GeneratorBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    @SuppressWarnings("unchecked")
    public WindTurbineBlock(Properties properties, String tooltipKey) {
        super(properties, tooltipKey, WindTurbineBlockEntity::new,
                () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.WIND_TURBINE);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
}
