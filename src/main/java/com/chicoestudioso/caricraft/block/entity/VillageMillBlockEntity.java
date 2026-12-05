package com.chicoestudioso.caricraft.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Molino de la aldea (Caricraft & Compañía): los compañeros con oficio de molinero giran la manivela y cada uno que
 * trabaja genera energía (hasta 4). Con buen ánimo, algo más.
 */
public class VillageMillBlockEntity extends GeneratorBlockEntity {
    /** Molineros como mucho por molino. */
    public static final int MAX_WORKERS = 4;
    /** Ticks que cuenta un molinero desde la última vuelta. */
    private static final long ACTIVE_TICKS = 80;
    private final Map<UUID, long[]> workers = new HashMap<>();
    private int active;

    public VillageMillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VILLAGE_MILL, pos, state, 200_000);
    }

    /** Un molinero da una vuelta a la manivela. Devuelve si hay sitio para él. */
    public boolean work(UUID worker, int mood, long time) {
        workers.entrySet().removeIf(e -> time - e.getValue()[0] > ACTIVE_TICKS);
        if (!workers.containsKey(worker) && workers.size() >= MAX_WORKERS) {
            return false;
        }
        workers.put(worker, new long[]{time, mood});
        return true;
    }

    @Override
    protected long production(ServerLevel level) {
        long time = level.getGameTime();
        workers.entrySet().removeIf(e -> time - e.getValue()[0] > ACTIVE_TICKS);
        active = workers.size();
        double mood = workers.values().stream().mapToLong(v -> v[1]).average().orElse(0);
        return rules().mill(active, mood, efficiencyUpgrades);
    }

    @Override
    public boolean accepts(com.chicoestudioso.caricraft.core.energy.UpgradeKind kind) {
        return kind == com.chicoestudioso.caricraft.core.energy.UpgradeKind.EFFICIENCY || super.accepts(kind);
    }

    @Override
    protected String nameKey() {
        return "block.caricraft.village_mill";
    }

    @Override
    protected Component detail() {
        return Component.translatable("caricraft.caritech.detail.mill", active, MAX_WORKERS);
    }
}
