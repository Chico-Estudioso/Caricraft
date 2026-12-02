package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyState;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.Town;
import com.chicoestudioso.caricraft.core.company.TownService;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.company.WorkRecord;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Trabajo de los vecinos que no depende de que su chunk esté cargado:
 * <ul>
 *   <li>Parte de lo que producen (2/5 por defecto) va al <b>cofre comunitario</b> de la aldea, que solo abren los dueños.</li>
 *   <li>Cuando un trabajador no está cargado, sigue produciendo <b>calculado</b> a su ritmo observado
 *       ({@link WorkRecord}). Al cerrar el día, su parte va al cofre comunitario y el resto espera a entrar en el cofre de la
 *       aldea (de donde vende el comerciante) en cuanto ese cofre esté cargado.</li>
 * </ul>
 */
public final class VillageWork {
    /** Oficios que producen objetos y pueden seguir haciéndolo calculados. */
    public static final Set<Profession> PRODUCERS = EnumSet.of(Profession.FARMER, Profession.LUMBERJACK, Profession.FISHER,
            Profession.MINER, Profession.QUARRYMAN, Profession.APRICORN, Profession.HUNTER);
    /**
     * Un trabajador que no se ha visto en este tiempo está fuera de carga (no hace su tick, que llega cada 5 s). Con margen:
     * con el servidor a pocos TPS, uno cargado no debe parecer descargado y producir dos veces.
     */
    static final long OFFLINE_AFTER_MS = 60_000;
    /** Cada cuántos ticks se acumula y se entrega. */
    private static final int EVERY = 200;
    /** Montones como mucho por entrega al cofre de la aldea. */
    private static final int STACKS_PER_DELIVERY = 27;
    private static final RandomSource RANDOM = RandomSource.create();

    private VillageWork() {
    }

    // ---------------------------------------------------------------- cargado

    /**
     * Lo que produce un trabajador cargado: su parte va al cofre comunitario y se apunta para su ritmo. Devuelve lo que se
     * queda él (para llevarlo al cofre de la aldea).
     *
     * @param record si cuenta para su ritmo (no lo que recoge del suelo el recolector)
     */
    static List<ItemStack> produce(CaricraftServer mod, Party party, Companion c, List<ItemStack> stacks, boolean record) {
        CaricraftConfig.CompanyConfig config = mod.core().config().company;
        boolean village = party.company().village() != null;
        CommunalStorage storage = village ? mod.savedData().communal(party.id()) : null;
        List<ItemStack> kept = new ArrayList<>(stacks.size());
        for (ItemStack original : stacks) {
            if (original.isEmpty()) {
                continue;
            }
            ItemStack stack = original.copy();
            if (record && stack.getComponentsPatch().isEmpty()) {
                c.work().produced(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount());
            }
            if (storage != null) {
                // 2/5 de media: la parte entera y, con la fracción como probabilidad, una más.
                double exact = stack.getCount() * config.communalPercent / 100.0;
                int share = (int) Math.floor(exact) + (RANDOM.nextDouble() < exact - Math.floor(exact) ? 1 : 0);
                long accepted = storage.insert(stack, Math.min(share, stack.getCount()), config.communalMaxTypes);
                stack.shrink((int) accepted);
                if (accepted > 0) {
                    party.incrementStat("communal_items", accepted);
                    mod.markDirty();
                }
            }
            if (!stack.isEmpty()) {
                kept.add(stack);
            }
        }
        return kept;
    }

    // ---------------------------------------------------------------- fuera de carga

    /** Cada pocos segundos: acumula lo de los trabajadores fuera de carga y entrega lo pendiente al cofre de la aldea. */
    public static void tick(MinecraftServer server, CaricraftServer mod) {
        if (server.getTickCount() % EVERY != 0) {
            return;
        }
        CaricraftConfig.CompanyConfig config = mod.core().config().company;
        long now = mod.core().clock().now();
        for (Party party : mod.core().state().parties().values()) {
            CompanyState state = party.company();
            if (state.village() == null) {
                continue;
            }
            if (config.offlineWork) {
                for (Companion c : state.companions()) {
                    if (offline(c, now) && PRODUCERS.contains(c.profession()) && !c.child() && c.following() == null && !c.injured(now)) {
                        if (c.work().accrue(now, config.offlineMinObservedMinutes * 60_000L, config.offlineMaxPerHour)) {
                            mod.markDirty();
                        }
                    }
                }
            }
            if (!state.town().pendingMarket.isEmpty()) {
                deliver(server, mod, state);
            }
        }
    }

    static boolean offline(Companion c, long now) {
        return now - c.work().lastActive() > OFFLINE_AFTER_MS;
    }

    /**
     * Al cerrar el día (antes de pagar): lo producido fuera de carga se reparte. La parte comunitaria va al cofre comunitario y
     * el resto queda pendiente de entrar en el cofre de la aldea; si ya espera demasiado, también va al comunitario.
     */
    public static void closeDay(CaricraftServer mod, Party party, long closing) {
        CaricraftConfig.CompanyConfig config = mod.core().config().company;
        CompanyState state = party.company();
        Town town = state.town();
        CommunalStorage storage = mod.savedData().communal(party.id());
        long communal = 0;
        long market = 0;
        for (Companion c : state.companions()) {
            WorkRecord work = c.work();
            int units = work.takePendingUnits();
            if (units > 0) {
                TownService.recordWork(c, closing, units);
            }
            for (Map.Entry<String, Integer> made : work.takePending().entrySet()) {
                Item item = item(made.getKey());
                if (item == null) {
                    continue;
                }
                int n = made.getValue();
                long toCommunal = storage.insert(new ItemStack(item), WorkRecord.communalShare(n, config.communalPercent), config.communalMaxTypes);
                long rest = n - toCommunal;
                long room = Math.max(0, config.pendingMarketMax - town.pendingMarketTotal());
                long toMarket = Math.min(rest, room);
                if (toMarket > 0) {
                    town.pendingMarket.merge(made.getKey(), toMarket, Long::sum);
                }
                // Lo que no cabe en lo pendiente, al comunitario (si tampoco cabe ahí, se pierde: ya no hay sitio en ninguno).
                long overflow = rest - toMarket;
                if (overflow > 0) {
                    toCommunal += storage.insert(new ItemStack(item), overflow, config.communalMaxTypes);
                }
                communal += toCommunal;
                market += toMarket;
            }
        }
        if (communal + market > 0) {
            party.incrementStat("communal_items", communal);
            party.incrementStat("offline_items", communal + market);
            town.offlineDay = closing;
            town.offlineCommunal = communal;
            town.offlineMarket = market;
            mod.markDirty();
            CompanyManager.notifyParty(mod, party, "caricraft.notify.village_offline", List.of(String.valueOf(communal + market),
                    String.valueOf(communal), String.valueOf(market)));
        }
    }

    /** Mete en el cofre de la aldea (si está cargado) lo pendiente, montón a montón, hasta que se llene. */
    private static void deliver(MinecraftServer server, CaricraftServer mod, CompanyState state) {
        Village v = state.village();
        if (!v.hasChest()) {
            return;
        }
        ServerLevel level = level(server, v.dimension());
        BlockPos chest = new BlockPos(v.chestX(), v.chestY(), v.chestZ());
        if (level == null || !level.isLoaded(chest) || !(level.getBlockEntity(chest) instanceof Container container)) {
            return;
        }
        int stacks = 0;
        Iterator<Map.Entry<String, Long>> it = state.town().pendingMarket.entrySet().iterator();
        while (it.hasNext() && stacks < STACKS_PER_DELIVERY) {
            Map.Entry<String, Long> entry = it.next();
            Item item = item(entry.getKey());
            if (item == null) {
                it.remove();
                continue;
            }
            while (entry.getValue() > 0 && stacks < STACKS_PER_DELIVERY) {
                int count = (int) Math.min(entry.getValue(), item.getDefaultMaxStackSize());
                ItemStack rest = HopperBlockEntity.addItem(null, container, new ItemStack(item, count), null);
                int delivered = count - rest.getCount();
                if (delivered <= 0) {
                    return; // el cofre está lleno
                }
                entry.setValue(entry.getValue() - delivered);
                stacks++;
                mod.markDirty();
            }
            if (entry.getValue() <= 0) {
                it.remove();
            }
        }
    }

    private static Item item(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == Items.AIR ? null : item;
    }

    private static ServerLevel level(MinecraftServer server, String dimension) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().location().toString().equals(dimension)) {
                return level;
            }
        }
        return null;
    }

    /** Admin/QA: hace como si los trabajadores llevaran {@code minutes} sin cargar (a su ritmo, sin el mínimo observado). */
    public static int simulate(CaricraftServer mod, Party party, int minutes) {
        CaricraftConfig.CompanyConfig config = mod.core().config().company;
        long now = mod.core().clock().now();
        int workers = 0;
        for (Companion c : party.company().companions()) {
            if (!PRODUCERS.contains(c.profession()) || c.child()) {
                continue;
            }
            WorkRecord work = c.work();
            boolean any = false;
            long t = now - minutes * 60_000L;
            work.rewind(t);
            for (long step = t + WorkRecord.MAX_STEP_MS; step <= now; step += WorkRecord.MAX_STEP_MS) {
                any |= work.accrue(step, 1, config.offlineMaxPerHour);
            }
            if (any) {
                workers++;
            }
        }
        mod.markDirty();
        return workers;
    }
}
