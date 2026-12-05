package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Núcleo estelar (Caritech 6): el generador de final de partida. Multibloque de 3×3×3 con carcasa estelar que se alimenta
 * con estrellas del Nether: cada una le da {@code starCoreTicksPerStar} ticks de trabajo (un día de Minecraft). Con la energía
 * llena no gasta tiempo de estrella.
 */
public class StellarCoreBlockEntity extends StructureGeneratorBlockEntity {
    /** Ticks de trabajo que le quedan a la estrella que está usando. */
    private long starTicks;

    public StellarCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STELLAR_CORE, pos, state, 64_000_000, 1_048_576);
    }

    @Override
    protected Block casing() {
        return ModBlocks.STELLAR_CASING;
    }

    @Override
    public boolean isFuel(ItemStack stack) {
        return stack.is(Items.NETHER_STAR);
    }

    @Override
    protected long production(ServerLevel level) {
        boolean running = checkStructure(level) && energy.getAmount() < energy.getCapacity() && (starTicks > 0 || isFuel(items.get(FUEL)));
        setLit(level, running);
        return running ? rules().config().starCoreRate : 0;
    }

    @Override
    protected long generate(ServerLevel level, long rate) {
        if (starTicks <= 0) {
            if (consumeFuel().isEmpty()) {
                return 0;
            }
            starTicks = rules().starCoreTicksPerStar(efficiencyUpgrades);
        }
        long made = Math.min(rate, energy.getCapacity() - energy.getAmount());
        if (made > 0) {
            starTicks--;
            energy.add(made);
        }
        return made;
    }

    @Override
    public boolean accepts(UpgradeKind kind) {
        return kind == UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.stellar_core";
    }

    @Override
    protected Component detail() {
        if (!formed) {
            return Component.translatable("caricraft.caritech.detail.structure_missing", missing);
        }
        // Minutos de estrella que quedan (20 ticks por segundo) y estrellas en reserva.
        long minutes = (starTicks + 1199) / 1200;
        return Component.translatable("caricraft.caritech.detail.stellar", minutes, items.get(FUEL).getCount());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("StarTicks", starTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        starTicks = tag.getLong("StarTicks");
    }
}
