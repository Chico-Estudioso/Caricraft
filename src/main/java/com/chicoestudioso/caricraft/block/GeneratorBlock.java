package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.GeneratorBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/** Generador de Caritech (solar, eólico, sculk, rancho, molino): crea su bloque con datos y lo hace funcionar cada tick. */
public class GeneratorBlock extends MachineBlock {
    private final BiFunction<BlockPos, BlockState, ? extends GeneratorBlockEntity> factory;
    private final Supplier<BlockEntityType<? extends GeneratorBlockEntity>> type;
    private final MapCodec<GeneratorBlock> codec;

    public GeneratorBlock(Properties properties, String tooltipKey, BiFunction<BlockPos, BlockState, ? extends GeneratorBlockEntity> factory,
                          Supplier<BlockEntityType<? extends GeneratorBlockEntity>> type) {
        super(properties, tooltipKey);
        this.factory = factory;
        this.type = type;
        this.codec = simpleCodec(p -> new GeneratorBlock(p, tooltipKey, factory, type));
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
        return (lvl, pos, st, be) -> GeneratorBlockEntity.tick(lvl, pos, st, (GeneratorBlockEntity) be);
    }
}
