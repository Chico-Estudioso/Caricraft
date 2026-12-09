package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.core.company.BuildingPlan;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lo que hay alrededor del centro de una construcción: cuántos bloques de cada grupo (ver {@link BuildingType}), hasta
 * dónde llega su máximo de capacidad y, para el planificador, dónde está lo más cercano de cada cosa y qué bloques
 * resaltar.
 *
 * <p>La zona es un cubo: el radio en X y Z y la mitad del radio arriba y abajo (como siempre).
 */
public final class BuildingSurvey {
    /** Bloques resaltados como mucho por grupo (los más cercanos al centro). */
    public static final int MARKS_PER_GROUP = 48;
    /** De lo que sobra del máximo se resaltan como mucho estos (los más cercanos al borde de lo que cuenta). */
    public static final int EXCESS_MARKS = 24;
    /** Grupos de muchos bloques: solo se resaltan mientras faltan (si ya hay bastantes, sería ruido). */
    private static final java.util.Set<String> BULK = java.util.Set.of("stone", "water", "soil", "log");

    private BuildingSurvey() {
    }

    /**
     * Un bloque resaltado.
     *
     * @param group  índice en {@link BuildingPlan#groups(BuildingType)}
     * @param excess si es de la capacidad pero queda fuera del máximo
     */
    public record Mark(int group, int dx, int dy, int dz, boolean excess) {
    }

    /**
     * Lo que se ha visto.
     *
     * @param counts  cuántos hay de cada grupo en toda la zona
     * @param reach   hasta dónde llega el máximo de la capacidad
     * @param nearest para cada grupo que se enseña, el más cercano al centro ({@code dx, dy, dz}) o ninguno
     * @param marks   bloques a resaltar (vacío si no se han pedido)
     */
    public record Result(Map<String, Integer> counts, BuildingPlan.Reach reach, Map<String, int[]> nearest, List<Mark> marks) {
        public boolean ready(BuildingType type) {
            return BuildingPlan.ready(type, counts);
        }

        /** Alcance de trabajo para guardar en la construcción ({@link BuildingPlan#WHOLE} si cuenta toda la zona). */
        public int workReach(BuildingType type, int radius) {
            return BuildingPlan.workReach(type, radius, reach);
        }
    }

    /** Los grupos de un bloque (puede ser de varios: una valla con luz…). */
    static void classify(ServerLevel level, BlockPos pos, BlockState state, Consumer<String> out) {
        if (state.is(BlockTags.DIRT) && !level.getBlockState(pos.above()).isSolid()) {
            out.accept("soil");
        }
        if (state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS) || state.is(BlockTags.FENCE_GATES)) {
            out.accept("fence");
        }
        if (state.getLightEmission() > 0) {
            out.accept("light");
        }
        if (state.is(BlockTags.BEDS) && state.hasProperty(BedBlock.PART) && state.getValue(BedBlock.PART) == BedPart.HEAD) {
            out.accept("bed");
        }
        if (state.is(BlockTags.DOORS)) {
            out.accept("door");
        }
        if (state.is(Blocks.FARMLAND)) {
            out.accept("farmland");
        }
        if (level.getFluidState(pos).is(Fluids.WATER)) {
            out.accept("water");
        }
        if (state.is(BlockTags.LOGS)) {
            out.accept("log");
        }
        if (state.is(BlockTags.BASE_STONE_OVERWORLD)) {
            out.accept("stone");
        }
        if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)) {
            out.accept("chest");
        }
        if (state.is(Blocks.BARREL)) {
            out.accept("barrel");
        }
        if (state.is(BlockTags.ALL_SIGNS)) {
            out.accept("sign");
        }
        if (state.is(Blocks.LECTERN)) {
            out.accept("lectern");
        }
        if (state.is(Blocks.GOLD_BLOCK)) {
            out.accept("gold");
        }
        if (state.is(Blocks.BELL)) {
            out.accept("bell");
        }
        if (state.is(Blocks.CRAFTING_TABLE)) {
            out.accept("crafting");
        }
        if (state.is(Blocks.FLETCHING_TABLE)) {
            out.accept("fletching");
        }
        if (state.is(ModBlocks.VILLAGE_MILL)) {
            out.accept("mill");
        }
        if (state.is(ModBlocks.CLUB_TERMINAL)) {
            out.accept("club");
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if ("cobblemon".equals(id.getNamespace())) {
            if ("pasture".equals(id.getPath())) {
                out.accept("pasture");
            } else if (id.getPath().endsWith("_apricorn")) {
                out.accept("apricorn");
            } else if ("apricorn_log".equals(id.getPath()) && !level.getBlockState(pos.below()).is(state.getBlock())) {
                // Un árbol de bonguri: la base de su tronco.
                out.accept("apricorn_tree");
            }
        }
    }

    /** Solo cuenta (sin tipo): cuántos de cada grupo hay en la zona. */
    static Map<String, Integer> counts(ServerLevel level, BlockPos center, int radius) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius / 2; dy <= radius / 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir()) {
                        classify(level, pos, state, group -> counts.merge(group, 1, Integer::sum));
                    }
                }
            }
        }
        return counts;
    }

    /**
     * Mira la zona de una construcción de ese tipo y tamaño: lo que hay, el máximo y, si {@code withMarks}, dónde está lo
     * más cercano de cada cosa y qué resaltar.
     */
    public static Result survey(ServerLevel level, BlockPos center, BuildingType type, int size, boolean withMarks) {
        int radius = type.radius(size);
        List<String> groups = BuildingPlan.groups(type);
        String capacityGroup = type.capacityGroup();
        Map<String, Integer> counts = new LinkedHashMap<>();
        int[] perRing = new int[radius + 1];
        List<List<int[]>> found = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            found.add(new ArrayList<>());
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius / 2; dy <= radius / 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    final int fx = dx;
                    final int fy = dy;
                    final int fz = dz;
                    classify(level, pos, state, group -> {
                        counts.merge(group, 1, Integer::sum);
                        if (group.equals(capacityGroup)) {
                            perRing[BuildingPlan.ring(fx, fz)]++;
                        }
                        int index = groups.indexOf(group);
                        if (index >= 0) {
                            found.get(index).add(new int[]{fx, fy, fz, fx * fx + fy * fy + fz * fz});
                        }
                    });
                }
            }
        }
        BuildingPlan.Reach reach = BuildingPlan.reach(perRing, type.capacityCap(size));
        Map<String, int[]> nearest = new LinkedHashMap<>();
        List<Mark> marks = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            String group = groups.get(i);
            List<int[]> list = found.get(i);
            list.sort(Comparator.comparingInt(p -> p[3]));
            if (!list.isEmpty()) {
                int[] first = list.get(0);
                nearest.put(group, new int[]{first[0], first[1], first[2]});
            }
            if (!withMarks) {
                continue;
            }
            int need = type.needs().getOrDefault(group, 0);
            boolean capacity = group.equals(capacityGroup);
            if (BULK.contains(group) && list.size() >= need && !(capacity && reach.limited())) {
                continue; // ya hay bastantes: resaltar cientos de bloques de piedra no ayuda
            }
            int inside = 0;
            List<int[]> outside = new ArrayList<>();
            for (int[] p : list) {
                boolean excess = capacity && reach.limited() && BuildingPlan.ring(p[0], p[2]) > reach.ring();
                if (excess) {
                    outside.add(p);
                } else if (inside < MARKS_PER_GROUP) {
                    marks.add(new Mark(i, p[0], p[1], p[2], false));
                    inside++;
                }
            }
            for (int j = 0; j < Math.min(EXCESS_MARKS, outside.size()); j++) {
                int[] p = outside.get(j);
                marks.add(new Mark(i, p[0], p[1], p[2], true));
            }
        }
        return new Result(counts, reach, nearest, marks);
    }
}
