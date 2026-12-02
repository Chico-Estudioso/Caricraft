package com.chicoestudioso.caricraft.entity;

import com.chicoestudioso.caricraft.core.company.Profession;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Tareas de los compañeros: seguir, guardar en el cofre, trabajar según el oficio y volver a la aldea. */
final class CompanionGoals {
    private CompanionGoals() {
    }

    /** Huecos ocupados del inventario del compañero. */
    static int used(CompanionEntity mob) {
        int used = 0;
        for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
            if (!mob.inventory.getItem(i).isEmpty()) {
                used++;
            }
        }
        return used;
    }

    /** Guarda lo que pueda; lo que no quepa cae al suelo junto al compañero. Su parte va antes al cofre comunitario. */
    static void store(CompanionEntity mob, List<ItemStack> stacks) {
        for (ItemStack stack : com.chicoestudioso.caricraft.server.company.CompanyManager.onProduce(mob, stacks, true)) {
            ItemStack rest = mob.inventory.addItem(stack);
            if (!rest.isEmpty()) {
                mob.spawnAtLocation(rest);
            }
        }
    }

    // ------------------------------------------------------------------ seguir

    static final class Follow extends Goal {
        private final CompanionEntity mob;
        private Player player;
        private int repath;

        Follow(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.following == null) {
                return false;
            }
            player = mob.level().getPlayerByUUID(mob.following);
            return player != null && !player.isSpectator() && mob.distanceToSqr(player) > 9;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.following != null && player != null && player.isAlive() && player.level() == mob.level() && mob.distanceToSqr(player) > 4;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            mob.getLookControl().setLookAt(player, 10.0F, mob.getMaxHeadXRot());
            if (mob.distanceToSqr(player) > 32 * 32 && player.onGround()) {
                mob.moveTo(player.getX() + 1, player.getY(), player.getZ() + 1, mob.getYRot(), mob.getXRot());
                mob.getNavigation().stop();
            } else if (--repath <= 0) {
                repath = 5;
                mob.getNavigation().moveTo(player, 1.0);
            }
        }

        @Override
        public void stop() {
            player = null;
            mob.getNavigation().stop();
        }
    }

    // ------------------------------------------------------------------ volver a la aldea

    static final class ReturnHome extends Goal {
        private final CompanionEntity mob;

        ReturnHome(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.following == null && mob.village != null && mob.level().dimension().location().toString().equals(mob.villageDimension)
                    && !mob.inVillage(mob.blockPosition());
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(mob.village.getX() + 0.5, mob.village.getY(), mob.village.getZ() + 0.5, 0.8);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && !mob.getNavigation().isDone();
        }
    }

    // ------------------------------------------------------------------ guardar en el cofre

    static final class Deposit extends Goal {
        private final CompanionEntity mob;
        private int timeout;
        /** Cuenta propia: Minecraft solo mira las tareas en ticks alternos según la entidad, no en múltiplos fijos. */
        private int check;

        Deposit(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.chest == null || mob.following != null || --check > 0) {
                return false;
            }
            check = 10;
            int used = used(mob);
            // Con el inventario casi lleno, o con algo y sin trabajo a la vista.
            return used >= 6 || used > 0 && mob.tickCount - mob.lastWork > 200;
        }

        @Override
        public void start() {
            timeout = 600;
            mob.getNavigation().moveTo(mob.chest.getX() + 0.5, mob.chest.getY(), mob.chest.getZ() + 0.5, 0.8);
        }

        @Override
        public boolean canContinueToUse() {
            return mob.chest != null && timeout > 0 && used(mob) > 0;
        }

        @Override
        public void tick() {
            timeout--;
            BlockPos chest = mob.chest;
            mob.getLookControl().setLookAt(Vec3.atCenterOf(chest));
            if (mob.distanceToSqr(Vec3.atCenterOf(chest)) > 3.5 * 3.5) {
                if (mob.getNavigation().isDone()) {
                    mob.getNavigation().moveTo(chest.getX() + 0.5, chest.getY(), chest.getZ() + 0.5, 0.8);
                }
                return;
            }
            BlockEntity entity = mob.level().getBlockEntity(chest);
            if (!(entity instanceof Container container)) {
                timeout = 0;
                return;
            }
            for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
                ItemStack stack = mob.inventory.getItem(i);
                if (!stack.isEmpty()) {
                    mob.inventory.setItem(i, HopperBlockEntity.addItem(null, container, stack, null));
                }
            }
            mob.swing(InteractionHand.MAIN_HAND);
            mob.level().playSound(null, chest, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.4F, 1.1F);
            timeout = 0;
        }
    }

    // ------------------------------------------------------------------ trabajar

    /**
     * Búsquedas de trabajo (recorrer la zona del puesto) como mucho por tick entre todos los vecinos: con muchos trabajadores,
     * los demás esperan unos ticks en vez de dar un tirón.
     */
    private static final int SCANS_PER_TICK = 4;
    private static long scanTick = Long.MIN_VALUE;
    private static int scansThisTick;

    static boolean takeScan(CompanionEntity mob) {
        long tick = mob.level().getGameTime();
        if (tick != scanTick) {
            scanTick = tick;
            scansThisTick = 0;
        }
        return scansThisTick++ < SCANS_PER_TICK;
    }

    static final class Work extends Goal {
        private static final int SCAN = 12;
        /** Sitios que se guardan de cada búsqueda (se gastan antes de volver a buscar). */
        private static final int QUEUE = 32;
        /** Sitios de trabajo de la última búsqueda, del más cercano al puesto al más lejano. */
        private final java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        private String queueKind = "";
        /** La última búsqueda se aplazó por falta de turno (no es que no haya trabajo). */
        private boolean deferred;
        private final CompanionEntity mob;
        private BlockPos target;
        private ItemEntity item;
        private int cooldown;
        private int timeout;
        private int actTimer;
        /** Leñador: troncos que quedan del árbol, de abajo arriba. */
        private final List<BlockPos> trunk = new ArrayList<>();

        Work(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean working() {
            Profession p = mob.profession();
            return mob.following == null && mob.stayAt == null && mob.village != null && !mob.isBaby() && used(mob) < 8
                    && !mob.defending() && mob.workplace() != null && mob.hasTool()
                    && (p == Profession.FARMER || p == Profession.LUMBERJACK || p == Profession.GATHERER || p == Profession.FISHER
                    || p == Profession.MINER || p == Profession.QUARRYMAN || p == Profession.APRICORN);
        }

        /** Radio de búsqueda: el de su puesto (al menos el de siempre). */
        private int scan() {
            return Math.max(SCAN, mob.workRadius);
        }

        @Override
        public boolean canUse() {
            if (!working() || --cooldown > 0) {
                return false;
            }
            // Si acaba de trabajar, busca enseguida lo siguiente; si no encontró nada, espera un poco.
            cooldown = mob.tickCount - mob.lastWork < 60 ? 2 : 40;
            deferred = false;
            target = null;
            item = null;
            trunk.clear();
            switch (mob.profession()) {
                case FARMER -> target = next("crop", this::matureCrop, -3, 3);
                case LUMBERJACK -> target = findTree();
                case GATHERER -> item = findItem();
                case FISHER -> target = next("water", this::openWater, -3, 2);
                case MINER, QUARRYMAN -> target = next("stone", this::exposedStone, -3, 3);
                case APRICORN -> target = next("apricorn", pos -> ripeApricorn(mob.level().getBlockState(pos)), -3, 6);
                default -> {
                }
            }
            if (target == null && item == null && !deferred) {
                cooldown = 40; // no hay nada que hacer: vuelve a mirar dentro de un rato
            }
            return target != null || item != null;
        }

        @Override
        public void start() {
            timeout = 600;
            actTimer = switch (mob.profession()) {
                case FISHER -> 200 + mob.getRandom().nextInt(300);
                case MINER, QUARRYMAN -> 60;
                default -> 10;
            };
            moveToTarget();
        }

        private void moveToTarget() {
            if (item != null) {
                mob.getNavigation().moveTo(item, 0.75);
            } else if (target != null) {
                mob.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.75);
            }
        }

        @Override
        public boolean canContinueToUse() {
            if (!working() || timeout <= 0) {
                return false;
            }
            return item != null ? item.isAlive() : target != null;
        }

        @Override
        public void stop() {
            target = null;
            item = null;
            trunk.clear();
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            timeout--;
            Vec3 where = item != null ? item.position() : Vec3.atCenterOf(target);
            mob.getLookControl().setLookAt(where);
            double reach = switch (mob.profession()) {
                case FISHER -> 5.0;
                case LUMBERJACK, MINER, QUARRYMAN, APRICORN -> 3.0;
                default -> 2.0;
            };
            if (mob.distanceToSqr(where) > reach * reach) {
                if (mob.getNavigation().isDone()) {
                    moveToTarget();
                }
                return;
            }
            mob.getNavigation().stop();
            if ((mob.profession() == Profession.MINER || mob.profession() == Profession.QUARRYMAN) && actTimer % 10 == 0) {
                mob.swing(InteractionHand.MAIN_HAND);
                mob.level().playSound(null, target, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.5F, 0.9F);
            }
            if (--actTimer > 0) {
                return;
            }
            mob.lastWork = mob.tickCount;
            switch (mob.profession()) {
                case FARMER -> harvest();
                case LUMBERJACK -> chop();
                case GATHERER -> pickUp();
                case FISHER -> fish();
                case MINER -> mine();
                case QUARRYMAN -> quarry();
                case APRICORN -> pickApricorn();
                default -> target = null;
            }
        }

        // ---------------------------------------------------------------- granjero

        /**
         * Siguiente sitio de trabajo: de la lista de la última búsqueda (si sigue valiendo) o, si se acabó, de una búsqueda
         * nueva por la zona de su puesto (si hay turno de búsqueda en este tick; si no, lo intenta enseguida).
         */
        private BlockPos next(String kind, java.util.function.Predicate<BlockPos> valid, int below, int above) {
            deferred = false;
            if (!kind.equals(queueKind)) {
                queue.clear();
                queueKind = kind;
            }
            while (!queue.isEmpty()) {
                BlockPos pos = queue.poll();
                if (mob.atWork(pos) && mob.level().isLoaded(pos) && valid.test(pos)) {
                    return pos;
                }
            }
            if (!takeScan(mob)) {
                cooldown = 3; // sin turno de búsqueda en este tick: lo intenta enseguida
                deferred = true;
                return null;
            }
            BlockPos origin = mob.workCenter();
            int r = mob.workplace() != null ? mob.workRadius : scan();
            List<BlockPos> hits = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, below, -r), origin.offset(r, above, r))) {
                if (mob.atWork(pos) && mob.level().isLoaded(pos) && valid.test(pos)) {
                    hits.add(pos.immutable());
                }
            }
            hits.sort(java.util.Comparator.comparingDouble(pos -> pos.distSqr(origin)));
            queue.addAll(hits.subList(0, Math.min(QUEUE, hits.size())));
            return queue.poll();
        }

        private boolean matureCrop(BlockPos pos) {
            BlockState state = mob.level().getBlockState(pos);
            return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
        }

        private void harvest() {
            if (!(mob.level() instanceof ServerLevel level)) {
                target = null;
                return;
            }
            BlockState state = level.getBlockState(target);
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, target, null, mob, mob.getMainHandItem()));
                // Una semilla se queda para volver a plantar.
                for (ItemStack drop : drops) {
                    if (drop.is(state.getBlock().asItem())) {
                        drop.shrink(1);
                        break;
                    }
                }
                level.setBlock(target, crop.getStateForAge(0), Block.UPDATE_ALL);
                level.playSound(null, target, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
                mob.swing(InteractionHand.MAIN_HAND);
                store(mob, drops.stream().filter(s -> !s.isEmpty()).toList());
                worked(mob, 1);
            }
            target = null;
        }

        // ---------------------------------------------------------------- leñador

        /** Base de un árbol de verdad: troncos sobre tierra con hojas naturales (no puestas por un jugador) arriba. */
        private BlockPos findTree() {
            // Primero bases con tronco sobre tierra; el árbol entero (más caro) solo se mira para la que toca.
            for (int tries = 0; tries < QUEUE; tries++) {
                BlockPos base = next("tree", pos -> mob.level().getBlockState(pos).is(BlockTags.LOGS)
                        && mob.level().getBlockState(pos.below()).is(BlockTags.DIRT), -2, 4);
                if (base == null) {
                    return null;
                }
                List<BlockPos> logs = naturalTrunk(base);
                if (!logs.isEmpty()) {
                    trunk.clear();
                    trunk.addAll(logs);
                    return base;
                }
            }
            return null;
        }

        private List<BlockPos> naturalTrunk(BlockPos base) {
            List<BlockPos> logs = new ArrayList<>();
            BlockPos pos = base;
            while (logs.size() < 24 && mob.level().getBlockState(pos).is(BlockTags.LOGS)) {
                logs.add(pos);
                pos = pos.above();
            }
            // Hojas naturales justo encima o alrededor de la copa.
            BlockPos top = logs.get(logs.size() - 1);
            for (BlockPos near : BlockPos.betweenClosed(top.offset(-2, -1, -2), top.offset(2, 2, 2))) {
                BlockState leaves = mob.level().getBlockState(near);
                if (leaves.getBlock() instanceof LeavesBlock && leaves.hasProperty(LeavesBlock.PERSISTENT)
                        && !leaves.getValue(LeavesBlock.PERSISTENT)) {
                    return logs;
                }
            }
            return List.of();
        }

        private void chop() {
            if (!(mob.level() instanceof ServerLevel level) || trunk.isEmpty()) {
                target = null;
                return;
            }
            BlockPos log = trunk.remove(0);
            BlockState state = level.getBlockState(log);
            if (state.is(BlockTags.LOGS)) {
                store(mob, Block.getDrops(state, level, log, null, mob, mob.getMainHandItem()));
                level.destroyBlock(log, false, mob);
                mob.swing(InteractionHand.MAIN_HAND);
                worked(mob, 1);
            }
            actTimer = 8;
            if (trunk.isEmpty()) {
                replant(level, target, state);
                target = null;
            }
        }

        /** Planta un brote del mismo árbol si se puede (roble → brote de roble…). */
        private void replant(ServerLevel level, BlockPos base, BlockState log) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(log.getBlock());
            String path = id.getPath();
            String sapling = path.equals("mangrove_log") ? "mangrove_propagule" : path.replace("_log", "_sapling").replace("_wood", "_sapling");
            ResourceLocation saplingId = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), sapling);
            if (!BuiltInRegistries.BLOCK.containsKey(saplingId) || !level.getBlockState(base).isAir()) {
                return;
            }
            BlockState state = BuiltInRegistries.BLOCK.get(saplingId).defaultBlockState();
            if (state.canSurvive(level, base)) {
                level.setBlock(base, state, Block.UPDATE_ALL);
            }
        }

        // ---------------------------------------------------------------- recolector

        private ItemEntity findItem() {
            List<ItemEntity> items = mob.level().getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(SCAN + 4, 4, SCAN + 4),
                    e -> e.isAlive() && !e.hasPickUpDelay() && mob.inVillage(e.blockPosition()) && mob.inventory.canAddItem(e.getItem()));
            ItemEntity best = null;
            double bestDistance = Double.MAX_VALUE;
            for (ItemEntity entity : items) {
                double distance = entity.distanceToSqr(mob);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = entity;
                }
            }
            return best;
        }

        private void pickUp() {
            if (item != null && item.isAlive()) {
                // Lo que recoge también deja su parte en el cofre comunitario (pero no cuenta para su ritmo fuera de carga).
                int before = item.getItem().getCount();
                List<ItemStack> kept = com.chicoestudioso.caricraft.server.company.CompanyManager.onProduce(mob, List.of(item.getItem().copy()), false);
                ItemStack rest = kept.isEmpty() ? ItemStack.EMPTY : mob.inventory.addItem(kept.get(0));
                mob.take(item, before - rest.getCount());
                if (rest.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(rest);
                }
                worked(mob, 1);
            }
            item = null;
        }

        // ---------------------------------------------------------------- pescador

        private boolean openWater(BlockPos pos) {
            return mob.level().getFluidState(pos).is(Fluids.WATER) && mob.level().getBlockState(pos.above()).isAir();
        }

        private void fish() {
            if (mob.level() instanceof ServerLevel level && level.getFluidState(target).is(Fluids.WATER)) {
                LootTable table = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);
                LootParams params = new LootParams.Builder(level)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(target))
                        .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                        .withParameter(LootContextParams.THIS_ENTITY, mob)
                        .withLuck(0)
                        .create(LootContextParamSets.FISHING);
                store(mob, table.getRandomItems(params));
                mob.swing(InteractionHand.MAIN_HAND);
                level.playSound(null, target, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.6F, 1.0F);
                worked(mob, 2);
            }
            target = null;
        }

        // ---------------------------------------------------------------- minero

        /** Piedra al descubierto dentro de la aldea (una cantera o la pared de una cueva). No la rompe. */
        private boolean exposedStone(BlockPos pos) {
            return mob.level().getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD) && exposed(pos);
        }

        private boolean exposed(BlockPos pos) {
            for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos side = pos.relative(direction);
                if (mob.level().getBlockState(side).isAir() && mob.level().getBlockState(side.below()).isSolid()) {
                    return true;
                }
            }
            return false;
        }

        /** Saca piedra y, a veces, carbón o menas (sin romper el bloque: la cantera dura para siempre). */
        private void mine() {
            if (mob.level() instanceof ServerLevel level && level.getBlockState(target).is(BlockTags.BASE_STONE_OVERWORLD)) {
                int roll = mob.getRandom().nextInt(1000);
                ItemStack found;
                if (roll < 5) {
                    found = new ItemStack(Items.DIAMOND);
                } else if (roll < 20) {
                    found = new ItemStack(Items.RAW_GOLD);
                } else if (roll < 100) {
                    found = new ItemStack(Items.RAW_IRON);
                } else if (roll < 200) {
                    found = new ItemStack(Items.RAW_COPPER, 2);
                } else if (roll < 400) {
                    found = new ItemStack(Items.COAL);
                } else {
                    found = new ItemStack(Items.COBBLESTONE, 4);
                }
                store(mob, List.of(found));
                level.playSound(null, target, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.7F, 1.0F);
                level.levelEvent(2001, target, Block.getId(level.getBlockState(target)));
                worked(mob, 1);
                actTimer = 400;
                return;
            }
            target = null;
        }
    
        // ---------------------------------------------------------------- cantero

        /** Saca piedras variadas de la cantera (sin romper el bloque: la cantera dura para siempre). */
        private void quarry() {
            if (mob.level() instanceof ServerLevel level && level.getBlockState(target).is(BlockTags.BASE_STONE_OVERWORLD)) {
                int roll = mob.getRandom().nextInt(100);
                ItemStack found = roll < 30 ? new ItemStack(Items.COBBLESTONE, 4) : roll < 45 ? new ItemStack(Items.ANDESITE, 3)
                        : roll < 60 ? new ItemStack(Items.DIORITE, 3) : roll < 75 ? new ItemStack(Items.GRANITE, 3)
                        : roll < 85 ? new ItemStack(Items.GRAVEL, 3) : roll < 95 ? new ItemStack(Items.TUFF, 2) : new ItemStack(Items.FLINT, 2);
                store(mob, List.of(found));
                level.playSound(null, target, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.7F, 0.9F);
                level.levelEvent(2001, target, Block.getId(level.getBlockState(target)));
                worked(mob, 1);
                actTimer = 300;
                return;
            }
            target = null;
        }

        // ---------------------------------------------------------------- recolector de bonguris (CobbleCari)

        /** Bonguri maduro (bloque {@code cobblemon:*_apricorn} con la edad al máximo) en su bonguriera. */
        private static boolean ripeApricorn(BlockState state) {
            net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (!"cobblemon".equals(id.getNamespace()) || !id.getPath().endsWith("_apricorn")) {
                return false;
            }
            for (net.minecraft.world.level.block.state.properties.Property<?> property : state.getProperties()) {
                if ("age".equals(property.getName()) && property instanceof net.minecraft.world.level.block.state.properties.IntegerProperty age) {
                    return state.getValue(age) >= age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(3);
                }
            }
            return false;
        }

        /** Coge el bonguri (vuelve a crecer) y lo guarda. */
        private void pickApricorn() {
            if (mob.level() instanceof ServerLevel level) {
                BlockState state = level.getBlockState(target);
                if (ripeApricorn(state)) {
                    net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    for (net.minecraft.world.level.block.state.properties.Property<?> property : state.getProperties()) {
                        if ("age".equals(property.getName()) && property instanceof net.minecraft.world.level.block.state.properties.IntegerProperty age) {
                            level.setBlock(target, state.setValue(age, 0), Block.UPDATE_ALL);
                        }
                    }
                    net.minecraft.world.item.Item fruit = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
                    if (fruit != Items.AIR) {
                        store(mob, List.of(new ItemStack(fruit)));
                    }
                    mob.swing(InteractionHand.MAIN_HAND);
                    level.playSound(null, target, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.1F);
                    worked(mob, 1);
                }
            }
            target = null;
        }
    }

    /** Apunta trabajo hecho para el sueldo del día. */
    static void worked(CompanionEntity mob, int units) {
        com.chicoestudioso.caricraft.server.company.CompanyManager.onWork(mob, units);
        mob.useTool(units);
    }

    // ------------------------------------------------------------------ comerciante

    /** Va al cofre de la aldea cada minuto y vende lo que sobra (deja 64 de cada cosa). */
    static final class Sell extends Goal {
        private final CompanionEntity mob;
        private int check = 200;
        private int timeout;

        Sell(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.profession() != Profession.MERCHANT || mob.chest == null || mob.workplace() == null || mob.following != null || mob.isBaby()
                    || --check > 0) {
                return false;
            }
            check = 1200;
            return true;
        }

        @Override
        public void start() {
            timeout = 600;
            mob.getNavigation().moveTo(mob.chest.getX() + 0.5, mob.chest.getY(), mob.chest.getZ() + 0.5, 0.7);
        }

        @Override
        public boolean canContinueToUse() {
            return timeout > 0 && mob.chest != null;
        }

        @Override
        public void tick() {
            timeout--;
            BlockPos chest = mob.chest;
            mob.getLookControl().setLookAt(Vec3.atCenterOf(chest));
            if (mob.distanceToSqr(Vec3.atCenterOf(chest)) > 3.5 * 3.5) {
                if (mob.getNavigation().isDone()) {
                    mob.getNavigation().moveTo(chest.getX() + 0.5, chest.getY(), chest.getZ() + 0.5, 0.7);
                }
                return;
            }
            if (mob.level().getBlockEntity(chest) instanceof Container container) {
                long sold = com.chicoestudioso.caricraft.server.company.CompanyManager.merchantSell(mob, container);
                if (sold > 0) {
                    mob.swing(InteractionHand.MAIN_HAND);
                    mob.level().playSound(null, chest, SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 0.6F, 1.0F);
                }
            }
            timeout = 0;
        }
    }

    // ------------------------------------------------------------------ banquero

    /** El banquero atiende la sucursal: se queda en el banco (su puesto). */
    static final class Post extends Goal {
        private final CompanionEntity mob;
        private int check;
        private int shift;

        Post(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if ((mob.profession() != Profession.BANKER && mob.profession() != Profession.CROUPIER) || mob.workplace() == null
                    || mob.following != null || mob.isBaby() || --check > 0) {
                return false;
            }
            check = 100;
            if (++shift % 6 == 0) {
                worked(mob, 1); // media hora de ventanilla cada tanto
            }
            return mob.distanceToSqr(Vec3.atBottomCenterOf(mob.workplace())) > 4 * 4;
        }

        @Override
        public void start() {
            BlockPos bank = mob.workplace();
            mob.getNavigation().moveTo(bank.getX() + 0.5, bank.getY(), bank.getZ() + 0.5, 0.6);
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.getNavigation().isDone();
        }
    }


    // ------------------------------------------------------------------ molinero (Caritech)

    /**
     * El molinero va al molino de la aldea más cercano y gira la manivela: cada vuelta cuenta para lo que genera el molino
     * (hasta 4 molineros por molino). Sin molino en la aldea, pasea.
     */
    static final class Mill extends Goal {
        private static final int SCAN = 16;
        private final CompanionEntity mob;
        private BlockPos mill;
        private int check;
        private int crank;
        private int shift;

        Mill(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean active() {
            return mob.profession() == Profession.MILLER && mob.village != null && mob.workplace() != null && mob.following == null
                    && mob.stayAt == null && !mob.isBaby() && !mob.defending();
        }

        @Override
        public boolean canUse() {
            if (!active() || --check > 0) {
                return false;
            }
            check = 60;
            mill = findMill();
            return mill != null;
        }

        private BlockPos findMill() {
            BlockPos origin = mob.workCenter();
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-SCAN, -4, -SCAN), origin.offset(SCAN, 4, SCAN))) {
                if (!mob.inVillage(pos) || !mob.level().isLoaded(pos)) {
                    continue;
                }
                if (mob.level().getBlockEntity(pos) instanceof com.chicoestudioso.caricraft.block.entity.VillageMillBlockEntity) {
                    double distance = pos.distSqr(origin);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = pos.immutable();
                    }
                }
            }
            return best;
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(mill.getX() + 0.5, mill.getY(), mill.getZ() + 0.5, 0.7);
        }

        @Override
        public boolean canContinueToUse() {
            return active() && mill != null
                    && mob.level().getBlockEntity(mill) instanceof com.chicoestudioso.caricraft.block.entity.VillageMillBlockEntity;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Vec3 center = Vec3.atCenterOf(mill);
            mob.getLookControl().setLookAt(center);
            if (mob.distanceToSqr(center) > 2.5 * 2.5) {
                if (mob.getNavigation().isDone()) {
                    mob.getNavigation().moveTo(mill.getX() + 0.5, mill.getY(), mill.getZ() + 0.5, 0.7);
                }
                return;
            }
            mob.getNavigation().stop();
            if (++crank % 20 != 0) {
                return;
            }
            if (mob.level().getBlockEntity(mill) instanceof com.chicoestudioso.caricraft.block.entity.VillageMillBlockEntity be
                    && be.work(mob.getUUID(), com.chicoestudioso.caricraft.server.company.CompanyManager.mood(mob), mob.level().getGameTime())) {
                mob.swing(InteractionHand.MAIN_HAND);
                if (crank % 80 == 0) {
                    mob.level().playSound(null, mill, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4F, 0.8F);
                }
                mob.lastWork = mob.tickCount;
                if (++shift % 60 == 0) {
                    worked(mob, 1); // una tarea por minuto de manivela
                }
            } else {
                mill = null; // molino lleno: busca otro más tarde
            }
        }
    }

    // ------------------------------------------------------------------ puestos sin bloques que trabajar

    /**
     * Cuidador de guardería y cazador (CobbleCari): van a su puesto y, cada rato que pasan allí, la guardería da amistad y
     * experiencia a los Pokémon de los rediles de su zona y el cazador trae materiales de Pokémon. Más zona (rediles),
     * más Pokémon cuidados.
     */
    static final class Station extends Goal {
        private final CompanionEntity mob;
        private int check;
        private int shift;

        Station(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean station() {
            Profession p = mob.profession();
            return (p == Profession.NURSERY || p == Profession.HUNTER) && mob.workplace() != null && mob.hasTool() && mob.following == null
                    && mob.stayAt == null && !mob.isBaby() && !mob.defending();
        }

        @Override
        public boolean canUse() {
            if (!station() || --check > 0) {
                return false;
            }
            check = 100;
            BlockPos at = mob.workplace();
            boolean there = mob.distanceToSqr(Vec3.atBottomCenterOf(at)) <= (mob.workRadius + 1) * (mob.workRadius + 1);
            if (there && ++shift % (mob.profession() == Profession.NURSERY ? 24 : 36) == 0) {
                work();
            }
            return !there;
        }

        private void work() {
            if (!(mob.level() instanceof ServerLevel level)) {
                return;
            }
            if (mob.profession() == Profession.NURSERY) {
                com.chicoestudioso.caricraft.server.caritech.RanchProbe probe = com.chicoestudioso.caricraft.server.caritech.RanchProbe.get();
                int cared = probe == null ? 0 : probe.nurse(level, mob.workplace(), mob.workRadius);
                if (cared > 0) {
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, mob.getX(), mob.getY() + 2, mob.getZ(), 3, 0.4, 0.2, 0.4, 0.02);
                    worked(mob, Math.min(4, cared));
                }
                return;
            }
            // Cazador: materiales que en COBBLEVERSE dan los Pokémon (no hay animales vanilla).
            int roll = mob.getRandom().nextInt(100);
            ItemStack found = roll < 20 ? new ItemStack(Items.FEATHER, 3) : roll < 40 ? new ItemStack(Items.LEATHER, 2)
                    : roll < 55 ? new ItemStack(Items.STRING, 3) : roll < 70 ? new ItemStack(Items.BONE, 2)
                    : roll < 80 ? new ItemStack(Items.RABBIT_HIDE, 2) : roll < 90 ? new ItemStack(Items.INK_SAC, 2)
                    : roll < 97 ? new ItemStack(Items.SLIME_BALL) : new ItemStack(Items.ENDER_PEARL);
            store(mob, List.of(found));
            mob.swing(InteractionHand.MAIN_HAND);
            worked(mob, 1);
        }

        @Override
        public void start() {
            BlockPos at = mob.workplace();
            mob.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.7);
        }

        @Override
        public boolean canContinueToUse() {
            return station() && !mob.getNavigation().isDone();
        }
    }

    // ------------------------------------------------------------------ dormir en casa

    /** De noche (si no defiende) vuelve a su cama, si tiene casa. */
    static final class GoHome extends Goal {
        private final CompanionEntity mob;
        private int check;

        GoHome(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean night() {
            long t = Math.floorMod(mob.level().getDayTime(), 24000L);
            return t >= 13000 && t < 23000;
        }

        @Override
        public boolean canUse() {
            if (--check > 0) {
                return false;
            }
            check = 60;
            BlockPos home = mob.home();
            return home != null && night() && !mob.defending() && mob.following == null && mob.stayAt == null && !mob.isBaby()
                    && mob.distanceToSqr(Vec3.atBottomCenterOf(home)) > 3 * 3;
        }

        @Override
        public void start() {
            BlockPos home = mob.home();
            mob.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.7);
        }

        @Override
        public boolean canContinueToUse() {
            return mob.home() != null && night() && !mob.defending() && !mob.getNavigation().isDone();
        }
    }
}
