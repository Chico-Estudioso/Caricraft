package com.chicoestudioso.caricraft.block;

import com.chicoestudioso.caricraft.block.entity.GeneratorBlockEntity;
import com.chicoestudioso.caricraft.block.entity.ModBlockEntities;
import com.chicoestudioso.caricraft.block.entity.SculkResonatorBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.gameevent.GameEventListener;

/** Resonador de sculk de Caritech: escucha las vibraciones de alrededor y las convierte en energía. */
public class SculkResonatorBlock extends GeneratorBlock {
    @SuppressWarnings("unchecked")
    public SculkResonatorBlock(Properties properties, String tooltipKey) {
        super(properties, tooltipKey, SculkResonatorBlockEntity::new,
                () -> (BlockEntityType<? extends GeneratorBlockEntity>) (BlockEntityType<?>) ModBlockEntities.SCULK_RESONATOR);
    }

    @Override
    public <T extends BlockEntity> GameEventListener getListener(ServerLevel level, T blockEntity) {
        return blockEntity instanceof SculkResonatorBlockEntity resonator ? resonator.getListener() : null;
    }
}
