package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.GeneratorBlockEntity;
import com.chicoestudioso.caricraft.block.entity.ModBlockEntities;
import com.chicoestudioso.caricraft.block.entity.SolarPanelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Panel solar de Caritech: una losa de células azules que genera de día si ve el cielo. */
public class SolarPanelBlock extends GeneratorBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 6, 16);

    @SuppressWarnings("unchecked")
    public SolarPanelBlock(Properties properties, String tooltipKey) {
        super(properties, tooltipKey, SolarPanelBlockEntity::new,
                () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.SOLAR_PANEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
