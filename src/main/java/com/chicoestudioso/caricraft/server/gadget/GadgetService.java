package com.chicoestudioso.caricraft.server.gadget;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.gadget.GadgetKind;
import com.chicoestudioso.caricraft.core.gadget.GadgetMode;
import com.chicoestudioso.caricraft.core.gadget.GadgetRules;
import com.chicoestudioso.caricraft.core.gadget.GadgetSettings;
import com.chicoestudioso.caricraft.core.gadget.GadgetShapes;
import com.chicoestudioso.caricraft.core.gadget.Template;
import com.chicoestudioso.caricraft.item.GadgetData;
import com.chicoestudioso.caricraft.item.GadgetItem;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.CollisionContext;
import team.reborn.energy.api.base.SimpleEnergyItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lo que hacen los gadgets en el servidor: construir, intercambiar, destruir, copiar y pegar. Las obras se reparten en
 * varios ticks ({@code caritech.gadgetBlocksPerTick} bloques por tick) para no dar lag, se pueden deshacer (la última de
 * cada jugador) y respetan las protecciones: permisos del jugador, protección del spawn y el evento de romper bloques de
 * Fabric (el que usan los mods de reclamar terreno). Nunca tocan bloques con datos (cofres, hornos…) ni irrompibles.
 */
public final class GadgetService {
    private enum Op { PLACE, EXCHANGE, REMOVE }

    /** Un bloque de una obra: qué poner (nada si es quitar) y qué objeto gasta. */
    private record Entry(BlockPos pos, BlockState target, Item item, int count) {
    }

    /** Un cambio hecho, para poder deshacerlo. */
    private record Change(BlockPos pos, BlockState before, BlockState after) {
    }

    private static final class Undo {
        final ResourceKey<Level> dimension;
        final Op op;
        final List<Change> changes = new ArrayList<>();

        Undo(ResourceKey<Level> dimension, Op op) {
            this.dimension = dimension;
            this.op = op;
        }
    }

    private static final class Job {
        final ServerLevel level;
        final Op op;
        final GadgetKind kind;
        final GadgetMode mode;
        final List<Entry> entries;
        final ItemStack gadget;
        int index;
        int done;
        int noMaterial;
        int blocked;
        final Undo undo;

        Job(ServerLevel level, Op op, GadgetKind kind, GadgetMode mode, List<Entry> entries, ItemStack gadget) {
            this.level = level;
            this.op = op;
            this.kind = kind;
            this.mode = mode;
            this.entries = entries;
            this.gadget = gadget;
            this.undo = new Undo(level.dimension(), op);
        }
    }

    private static final Map<UUID, Job> JOBS = new HashMap<>();
    private static final Map<UUID, Undo> UNDO = new HashMap<>();

    private GadgetService() {
    }

    public static void register() {
        GadgetItem.onUse = GadgetService::onUse;
        com.chicoestudioso.caricraft.item.BatteryPackItem.openMenu = Gigaconstructor::openPack;
        ServerTickEvents.END_SERVER_TICK.register(GadgetService::tick);
        ServerTickEvents.END_SERVER_TICK.register(BatteryPackCharger::tick);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            JOBS.remove(handler.getPlayer().getUUID());
            UNDO.remove(handler.getPlayer().getUUID());
        });
    }

    private static CaricraftConfig.CaritechConfig config() {
        CaricraftServer mod = CaricraftServer.get();
        return mod == null ? new CaricraftConfig.CaritechConfig() : mod.core().config().caritech;
    }

    private static void say(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("caricraft.gadget.msg." + key, args), true);
    }

    // ------------------------------------------------------------------ uso

    private static InteractionResult onUse(ServerPlayer player, ItemStack stack, GadgetKind kind, UseOnContext context) {
        if (!player.mayBuild()) {
            return InteractionResult.FAIL;
        }
        if (JOBS.containsKey(player.getUUID())) {
            say(player, "busy");
            return InteractionResult.FAIL;
        }
        ServerLevel level = (ServerLevel) context.getLevel();
        BlockPos hit = context.getClickedPos();
        Direction face = context.getClickedFace();
        GadgetSettings settings = GadgetData.settings(stack, kind);
        boolean sneaking = player.isShiftKeyDown();
        switch (kind) {
            case BUILDING, EXCHANGING -> {
                if (sneaking) {
                    chooseMaterial(player, stack, level.getBlockState(hit));
                } else {
                    shape(player, stack, kind, settings, level, hit, face);
                }
            }
            case DESTRUCTION -> shape(player, stack, kind, settings, level, hit, face);
            case COPY_PASTE -> {
                if (settings.mode() == GadgetMode.COPY) {
                    corner(player, stack, level, hit, sneaking ? 2 : 1);
                } else {
                    paste(player, stack, settings, level, hit.relative(face));
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Bloques que no se pueden usar como material (multibloque, con datos, fluidos o sin objeto). */
    static boolean badMaterial(BlockState state) {
        return state.isAir() || state.hasBlockEntity() || state.getBlock() instanceof LiquidBlock || state.getBlock().asItem() == Items.AIR
                || state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART);
    }

    private static void chooseMaterial(ServerPlayer player, ItemStack stack, BlockState state) {
        if (badMaterial(state)) {
            say(player, "bad_material");
            return;
        }
        GadgetData.setMaterial(stack, BlockStateParser.serialize(state));
        player.displayClientMessage(Component.translatable("caricraft.gadget.msg.material", state.getBlock().getName())
                .withStyle(ChatFormatting.AQUA), true);
    }

    /** Construir, intercambiar o destruir con la forma del modo actual. */
    private static void shape(ServerPlayer player, ItemStack stack, GadgetKind kind, GadgetSettings settings, ServerLevel level, BlockPos hit,
                              Direction face) {
        BlockState material = null;
        if (kind != GadgetKind.DESTRUCTION) {
            material = parse(level, GadgetData.material(stack));
            if (material == null) {
                say(player, "no_material");
                return;
            }
        }
        GadgetShapes.Context ctx = new GadgetShapes.Context(pos(hit), dir(face), pos(player.blockPosition()), dir(player.getDirection()), settings);
        List<GadgetShapes.Pos> shape = GadgetShapes.positions(kind, ctx, query(level));
        Op op = kind == GadgetKind.BUILDING ? Op.PLACE : kind == GadgetKind.EXCHANGING ? Op.EXCHANGE : Op.REMOVE;
        List<Entry> entries = new ArrayList<>();
        Item item = material == null ? null : material.getBlock().asItem();
        int count = material == null ? 0 : cost(material)[0];
        for (GadgetShapes.Pos p : shape) {
            BlockPos bp = new BlockPos(p.x(), p.y(), p.z());
            BlockState current = level.getBlockState(bp);
            boolean ok = switch (op) {
                case PLACE -> current.canBeReplaced();
                case EXCHANGE -> !current.equals(material) && removable(level, bp, current);
                case REMOVE -> removable(level, bp, current);
            };
            if (ok) {
                entries.add(new Entry(bp, material, item, count));
            }
        }
        start(player, stack, kind, settings.mode(), level, op, entries);
    }

    private static void start(ServerPlayer player, ItemStack stack, GadgetKind kind, GadgetMode mode, ServerLevel level, Op op, List<Entry> entries) {
        int max = Math.max(1, config().gadgetMaxBlocks);
        if (entries.size() > max) {
            entries = new ArrayList<>(entries.subList(0, max));
        }
        if (entries.isEmpty()) {
            say(player, "nothing");
            return;
        }
        long have = GadgetEnergy.available(player, stack);
        int affordable = GadgetRules.affordable(kind, mode, have);
        if (affordable <= 0) {
            say(player, "no_energy", GadgetRules.costPerBlock(kind, mode));
            return;
        }
        if (entries.size() > affordable) {
            entries = new ArrayList<>(entries.subList(0, affordable));
        }
        // La energía se cobra al empezar; lo que no se llegue a hacer se devuelve al acabar.
        GadgetEnergy.consume(player, stack, GadgetRules.cost(kind, mode, entries.size()));
        JOBS.put(player.getUUID(), new Job(level, op, kind, mode, entries, stack));
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.4F, 1.8F);
    }

    // ------------------------------------------------------------------ copiar y pegar

    private static void corner(ServerPlayer player, ItemStack stack, ServerLevel level, BlockPos pos, int which) {
        String dim = level.dimension().location().toString();
        if (!dim.equals(GadgetData.cornerDimension(stack))) {
            GadgetData.clearCorners(stack);
        }
        GadgetData.setCorner(stack, which, pos, dim);
        say(player, "corner_" + which, pos.getX(), pos.getY(), pos.getZ());
        BlockPos a = GadgetData.corner(stack, 1);
        BlockPos b = GadgetData.corner(stack, 2);
        if (a != null && b != null) {
            copy(player, stack, level, a, b);
        }
    }

    private static void copy(ServerPlayer player, ItemStack stack, ServerLevel level, BlockPos a, BlockPos b) {
        CaricraftConfig.CaritechConfig cfg = config();
        int maxSide = Math.max(1, cfg.copyMaxSide);
        if (!GadgetRules.copyFits(List.of(new int[]{a.getX(), a.getY(), a.getZ()}, new int[]{b.getX(), b.getY(), b.getZ()}), maxSide)) {
            say(player, "copy_too_big", maxSide);
            GadgetData.clearCorners(stack);
            return;
        }
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        Map<String, Integer> paletteIndex = new LinkedHashMap<>();
        List<String> palette = new ArrayList<>();
        List<String> items = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        List<Template.Block> blocks = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            BlockState state = level.getBlockState(p);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.is(Blocks.MOVING_PISTON) || state.is(Blocks.PISTON_HEAD)) {
                continue;
            }
            if (blocks.size() >= cfg.copyMaxBlocks) {
                say(player, "copy_too_many", cfg.copyMaxBlocks);
                GadgetData.clearCorners(stack);
                return;
            }
            String key = BlockStateParser.serialize(state);
            Integer idx = paletteIndex.get(key);
            if (idx == null) {
                idx = palette.size();
                paletteIndex.put(key, idx);
                palette.add(key);
                Item item = state.getBlock().asItem();
                int[] c = cost(state);
                items.add(item == Items.AIR ? "" : BuiltInRegistries.ITEM.getKey(item).toString());
                counts.add(c[0]);
            }
            blocks.add(new Template.Block(p.getX() - min.getX(), p.getY() - min.getY(), p.getZ() - min.getZ(), idx));
        }
        if (blocks.isEmpty()) {
            say(player, "nothing");
            return;
        }
        long energy = GadgetRules.cost(GadgetKind.COPY_PASTE, GadgetMode.COPY, blocks.size());
        if (!GadgetEnergy.consume(player, stack, energy)) {
            say(player, "no_energy", GadgetRules.costPerBlock(GadgetKind.COPY_PASTE, GadgetMode.COPY));
            return;
        }
        Template template = new Template(max.getX() - min.getX() + 1, max.getY() - min.getY() + 1, max.getZ() - min.getZ() + 1,
                palette, items, counts, blocks);
        String id = TemplateStore.save(level.getServer(), template);
        if (id.isEmpty()) {
            say(player, "copy_failed");
            return;
        }
        GadgetData.setTemplate(stack, id, template.width(), template.height(), template.depth(), template.size());
        GadgetData.setMaterials(stack, GadgetRules.materials(template));
        GadgetData.clearCorners(stack);
        player.displayClientMessage(Component.translatable("caricraft.gadget.msg.copied", template.width(), template.height(), template.depth(),
                template.size()).withStyle(ChatFormatting.AQUA), true);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    private static final Rotation[] ROTATIONS = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    /** Pega la plantilla centrada encima del bloque pulsado, girada según los ajustes. */
    private static void paste(ServerPlayer player, ItemStack stack, GadgetSettings settings, ServerLevel level, BlockPos anchor) {
        Template template = TemplateStore.load(level.getServer(), GadgetData.template(stack));
        if (template == null) {
            say(player, "no_template");
            return;
        }
        int rot = settings.rotation();
        int[] size = template.rotatedSize(rot);
        BlockPos origin = anchor.offset(-(size[0] / 2), 0, -(size[2] / 2));
        BlockState[] states = new BlockState[template.palette().size()];
        Item[] items = new Item[states.length];
        for (int i = 0; i < states.length; i++) {
            BlockState parsed = parse(level, template.palette().get(i));
            states[i] = parsed == null ? null : parsed.rotate(ROTATIONS[rot]);
            String itemId = template.items().get(i);
            items[i] = itemId.isEmpty() ? Items.AIR : BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
        }
        List<Entry> entries = new ArrayList<>();
        // De abajo arriba, para que lo que necesita apoyo (antorchas, carriles) tenga su bloque debajo.
        List<Template.Block> ordered = new ArrayList<>(template.blocks());
        ordered.sort((x, y) -> Integer.compare(x.y(), y.y()));
        for (Template.Block b : ordered) {
            BlockState state = states[b.palette()];
            if (state == null) {
                continue;
            }
            int[] xz = GadgetRules.rotate(b.x(), b.z(), template.width(), template.depth(), rot);
            BlockPos pos = origin.offset(xz[0], b.y(), xz[1]);
            if (level.getBlockState(pos).canBeReplaced()) {
                entries.add(new Entry(pos, state, items[b.palette()], template.itemCounts().get(b.palette())));
            }
        }
        start(player, stack, GadgetKind.COPY_PASTE, GadgetMode.PASTE, level, Op.PLACE, entries);
    }

    // ------------------------------------------------------------------ obras repartidas en ticks

    private static void tick(MinecraftServer server) {
        if (JOBS.isEmpty()) {
            return;
        }
        int perTick = Math.max(1, config().gadgetBlocksPerTick);
        var it = JOBS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Job> e = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            Job job = e.getValue();
            if (player == null || player.level() != job.level) {
                it.remove();
                continue;
            }
            int n = 0;
            while (job.index < job.entries.size() && n < perTick) {
                step(player, job, job.entries.get(job.index++));
                n++;
            }
            if (job.index >= job.entries.size()) {
                it.remove();
                finish(player, job);
            }
        }
    }

    private static void step(ServerPlayer player, Job job, Entry entry) {
        ServerLevel level = job.level;
        BlockPos pos = entry.pos();
        BlockState current = level.getBlockState(pos);
        switch (job.op) {
            case PLACE -> {
                if (!current.canBeReplaced() || !canModify(player, level, pos, current, false) || !entry.target().canSurvive(level, pos)
                        || !level.isUnobstructed(entry.target(), pos, CollisionContext.empty())) {
                    job.blocked++;
                    return;
                }
                if (!take(player, entry.item(), entry.count())) {
                    job.noMaterial++;
                    return;
                }
                level.setBlock(pos, entry.target(), Block.UPDATE_ALL);
                job.undo.changes.add(new Change(pos, current, entry.target()));
                job.done++;
            }
            case EXCHANGE -> {
                if (current.equals(entry.target()) || !removable(level, pos, current) || !canModify(player, level, pos, current, true)
                        || !entry.target().canSurvive(level, pos)) {
                    job.blocked++;
                    return;
                }
                if (!take(player, entry.item(), entry.count())) {
                    job.noMaterial++;
                    return;
                }
                level.setBlock(pos, entry.target(), Block.UPDATE_ALL);
                give(player, current);
                job.undo.changes.add(new Change(pos, current, entry.target()));
                job.done++;
            }
            case REMOVE -> {
                if (!removable(level, pos, current) || !canModify(player, level, pos, current, true)) {
                    job.blocked++;
                    return;
                }
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                job.undo.changes.add(new Change(pos, current, Blocks.AIR.defaultBlockState()));
                job.done++;
            }
        }
    }

    private static void finish(ServerPlayer player, Job job) {
        int unused = job.entries.size() - job.done;
        if (unused > 0 && !player.isCreative()) {
            // Se devuelve la energía de lo que no se llegó a hacer.
            long refund = GadgetRules.cost(job.kind, job.mode, unused);
            long stored = SimpleEnergyItem.getStoredEnergyUnchecked(job.gadget);
            SimpleEnergyItem.setStoredEnergyUnchecked(job.gadget, Math.min(GadgetRules.CAPACITY, stored + refund));
        }
        if (job.done > 0) {
            UNDO.put(player.getUUID(), job.undo);
        }
        String key = switch (job.op) {
            case PLACE -> "placed";
            case EXCHANGE -> "exchanged";
            case REMOVE -> "removed";
        };
        Component msg = Component.translatable("caricraft.gadget.msg." + key, job.done);
        if (job.noMaterial > 0) {
            msg = msg.copy().append(Component.translatable("caricraft.gadget.msg.missing_material", job.noMaterial).withStyle(ChatFormatting.RED));
        }
        if (job.blocked > 0) {
            msg = msg.copy().append(Component.translatable("caricraft.gadget.msg.blocked", job.blocked).withStyle(ChatFormatting.GRAY));
        }
        player.displayClientMessage(msg, true);
        job.level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.4F, 1.8F);
        CaricraftServer mod = CaricraftServer.get();
        if (mod != null) {
            mod.sendSnapshot(player);
        }
    }

    // ------------------------------------------------------------------ deshacer y ajustes (acciones del CariPhone)

    /** Deshace la última obra (si los bloques siguen como se dejaron). */
    public static ActionResult undo(ServerPlayer player) {
        if (JOBS.containsKey(player.getUUID())) {
            return ActionResult.fail("gadget_busy");
        }
        Undo undo = UNDO.remove(player.getUUID());
        if (undo == null) {
            return ActionResult.fail("gadget_nothing_to_undo");
        }
        ServerLevel level = player.server.getLevel(undo.dimension);
        if (level == null || player.level() != level) {
            return ActionResult.fail("gadget_undo_elsewhere");
        }
        int restored = 0;
        for (int i = undo.changes.size() - 1; i >= 0; i--) {
            Change c = undo.changes.get(i);
            BlockState now = level.getBlockState(c.pos());
            if (!now.equals(c.after()) || !canModify(player, level, c.pos(), now, !c.after().isAir())) {
                continue;
            }
            if (undo.op == Op.EXCHANGE && !take(player, c.before().getBlock().asItem(), cost(c.before())[0])) {
                continue; // sin el bloque que se devolvió, no se deshace ese
            }
            level.setBlock(c.pos(), c.before(), Block.UPDATE_ALL);
            if (undo.op != Op.REMOVE) {
                give(player, c.after());
            }
            restored++;
        }
        return ActionResult.ok("gadget_undone", restored);
    }

    /** Cambia un ajuste del gadget que se lleva en la mano. */
    public static ActionResult set(ServerPlayer player, String key, String value) {
        ItemStack stack = held(player);
        if (stack == null) {
            return ActionResult.fail("gadget_not_held");
        }
        GadgetKind kind = ((GadgetItem) stack.getItem()).kind();
        if ("clear".equals(key)) {
            GadgetData.clearCorners(stack);
            if (kind == GadgetKind.COPY_PASTE && "template".equals(value)) {
                GadgetData.setTemplate(stack, "", 0, 0, 0, 0);
            }
            return ActionResult.ok("gadget_cleared");
        }
        GadgetSettings next = GadgetData.settings(stack, kind).apply(kind, key, value);
        if (next == null) {
            return ActionResult.fail("invalid_request");
        }
        GadgetData.setSettings(stack, next);
        return ActionResult.ok("gadget_set");
    }

    /** El gadget de la mano principal o, si no, de la otra. */
    public static ItemStack held(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof GadgetItem) {
                return stack;
            }
        }
        return null;
    }

    /** Plantilla del gadget de copiar y pegar de la mano (para la lista de materiales). */
    public static Template heldTemplate(ServerPlayer player) {
        ItemStack stack = held(player);
        return stack == null ? null : TemplateStore.load(player.server, GadgetData.template(stack));
    }

    // ------------------------------------------------------------------ utilidades

    /** Objetos que gasta un estado: {cantidad}. 2 en una losa doble; 0 en la mitad de arriba de puertas, camas y plantas altas. */
    public static int[] cost(BlockState state) {
        if (state.getBlock().asItem() == Items.AIR) {
            return new int[]{0};
        }
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            return new int[]{0};
        }
        if (state.hasProperty(BlockStateProperties.BED_PART) && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) {
            return new int[]{0};
        }
        if (state.hasProperty(BlockStateProperties.SLAB_TYPE) && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE) {
            return new int[]{2};
        }
        return new int[]{1};
    }

    /** Si se puede quitar o cambiar: no es aire, no es irrompible y no guarda datos (cofres, hornos…). */
    private static boolean removable(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0 && !state.hasBlockEntity();
    }

    /** Permisos: mundo cargado, protección del spawn, modo de juego y, al quitar, el evento de romper de Fabric. */
    private static boolean canModify(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, boolean removing) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos) || !player.mayInteract(level, pos)
                || player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())) {
            return false;
        }
        if (removing) {
            BlockEntity be = level.getBlockEntity(pos);
            return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, be);
        }
        return true;
    }

    /** Quita {@code count} objetos del inventario (en creativo, nada). */
    private static boolean take(ServerPlayer player, Item item, int count) {
        if (count <= 0 || player.isCreative()) {
            return true;
        }
        if (item == null || item == Items.AIR) {
            return false;
        }
        var inv = player.getInventory();
        int have = inv.countItem(item);
        if (have < count) {
            return false;
        }
        int left = count;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item) && !(s.getItem() instanceof GadgetItem)) {
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
        return left <= 0;
    }

    /** Devuelve al jugador el objeto de un bloque quitado o deshecho (al suelo si no cabe). */
    private static void give(ServerPlayer player, BlockState state) {
        int n = cost(state)[0];
        Item item = state.getBlock().asItem();
        if (n <= 0 || item == Items.AIR || player.isCreative()) {
            return;
        }
        ItemStack stack = new ItemStack(item, n);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    static BlockState parse(Level level, String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), text, false).blockState();
        } catch (Exception e) {
            return null;
        }
    }

    private static GadgetShapes.BlockQuery query(Level level) {
        return new GadgetShapes.BlockQuery() {
            @Override
            public boolean free(GadgetShapes.Pos pos) {
                return level.getBlockState(new BlockPos(pos.x(), pos.y(), pos.z())).canBeReplaced();
            }

            @Override
            public boolean same(GadgetShapes.Pos a, GadgetShapes.Pos b) {
                return level.getBlockState(new BlockPos(a.x(), a.y(), a.z())).getBlock()
                        == level.getBlockState(new BlockPos(b.x(), b.y(), b.z())).getBlock();
            }
        };
    }

    static GadgetShapes.Pos pos(BlockPos p) {
        return new GadgetShapes.Pos(p.getX(), p.getY(), p.getZ());
    }

    static GadgetShapes.Dir dir(Direction d) {
        return GadgetShapes.Dir.byName(d.getName());
    }
}
