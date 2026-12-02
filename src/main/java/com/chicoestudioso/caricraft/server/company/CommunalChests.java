package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.Town;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ventanilla del cofre comunitario: quién lo tiene abierto, qué ve y sacar cosas. El servidor solo deja sacar a un dueño de
 * la aldea que haya abierto un cofre comunitario dentro de ella y siga cerca.
 */
public final class CommunalChests {
    /** Distancia máxima al cofre abierto para seguir sacando. */
    private static final double REACH = 8.0;
    /** Montones como mucho al sacar «todo». */
    private static final int MAX_STACKS = 36;
    private record Session(String dimension, BlockPos pos) {
    }

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    private CommunalChests() {
    }

    /** Clic derecho en un cofre comunitario. */
    public static void open(ServerPlayer player, BlockPos pos) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return;
        }
        Party party = mod.core().partyOf(player.getUUID());
        String dimension = player.level().dimension().location().toString();
        String status = status(party, dimension, pos);
        if (!status.equals("ok")) {
            SESSIONS.remove(player.getUUID());
            mod.notify(player, false, "caricraft.result.communal_" + status, List.of());
            return;
        }
        SESSIONS.put(player.getUUID(), new Session(dimension, pos.immutable()));
        mod.sendSnapshot(player); // la pantalla ya pidió sus datos, quizá antes de que llegara este clic
    }

    public static void forget(UUID player) {
        SESSIONS.remove(player);
    }

    /** {@code ok}, {@code no_village} o {@code not_owner} (el cofre no está en la aldea de su dúo). */
    private static String status(Party party, String dimension, BlockPos pos) {
        Village v = party == null ? null : party.company().village();
        if (v == null) {
            return "no_village";
        }
        long dx = pos.getX() - v.x();
        long dz = pos.getZ() - v.z();
        if (!v.dimension().equals(dimension) || dx * dx + dz * dz > (long) v.radius() * v.radius()) {
            return "not_owner";
        }
        return "ok";
    }

    /** Tiene un cofre abierto y sigue cerca; si no, el motivo. */
    private static String access(ServerPlayer player, Party party) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !session.dimension().equals(player.level().dimension().location().toString())
                || player.distanceToSqr(session.pos().getX() + 0.5, session.pos().getY() + 0.5, session.pos().getZ() + 0.5) > REACH * REACH) {
            return "far";
        }
        return status(party, session.dimension(), session.pos());
    }

    /**
     * Saca una cosa del cofre al inventario.
     *
     * @param mode {@code stack} (un montón), {@code half} (medio) o {@code all} (todo lo que quepa)
     */
    public static ActionResult take(CaricraftServer mod, ServerPlayer player, String key, String mode) {
        Party party = mod.core().partyOf(player.getUUID());
        String access = access(player, party);
        if (!access.equals("ok")) {
            return ActionResult.fail("caricraft.result.communal_" + access);
        }
        CommunalStorage storage = mod.savedData().communal(party.id());
        if (storage.count(key) <= 0) {
            return ActionResult.fail("caricraft.result.communal_empty");
        }
        int stacks = mode.equals("all") ? MAX_STACKS : 1;
        long given = 0;
        String name = "";
        for (int i = 0; i < stacks && storage.count(key) > 0; i++) {
            ItemStack probe = storage.extract(key, Integer.MAX_VALUE);
            if (probe.isEmpty()) {
                break;
            }
            int want = mode.equals("half") ? Math.max(1, probe.getMaxStackSize() / 2) : probe.getMaxStackSize();
            if (probe.getCount() > want) {
                storage.putBack(key, probe.split(probe.getCount() - want));
            }
            name = probe.getHoverName().getString();
            int before = probe.getCount();
            player.getInventory().add(probe);
            given += before - probe.getCount();
            if (!probe.isEmpty()) {
                storage.putBack(key, probe); // inventario lleno
                break;
            }
        }
        if (given <= 0) {
            return ActionResult.fail("caricraft.result.communal_full");
        }
        mod.markDirty();
        return ActionResult.ok("caricraft.result.communal_taken", given, name);
    }

    /** Lo que ve en la pantalla del cofre (solo si la tiene abierta: es la parte «communal» del snapshot). */
    public static PhoneSnapshot.CommunalView view(CaricraftServer mod, ServerPlayer player, Party party) {
        CaricraftConfig.CompanyConfig config = mod.core().config().company;
        String access = access(player, party);
        Village v = party == null ? null : party.company().village();
        CommunalStorage storage = party == null ? null : mod.savedData().communal(party.id());
        List<PhoneSnapshot.CommunalItemView> items = new ArrayList<>();
        if (access.equals("ok") && storage != null) {
            List<CommunalStorage.Entry> entries = new ArrayList<>(storage.entries());
            entries.sort(Comparator.comparingLong(CommunalStorage.Entry::count).reversed());
            for (CommunalStorage.Entry e : entries) {
                ItemStack proto = e.prototype();
                String data = proto.getComponentsPatch().isEmpty() ? "" : proto.save(player.registryAccess()).toString();
                items.add(new PhoneSnapshot.CommunalItemView(e.key(), BuiltInRegistries.ITEM.getKey(proto.getItem()).toString(),
                        e.count(), data));
            }
        }
        return new PhoneSnapshot.CommunalView(access, v == null ? "" : v.name(), storage == null ? 0 : storage.types(),
                config.communalMaxTypes, storage == null ? 0 : storage.total(), items);
    }

    /** Resumen para la app Aldea. */
    public static PhoneSnapshot.StoreView store(CaricraftServer mod, Party party) {
        CommunalStorage storage = mod.savedData().communal(party.id());
        Town t = party.company().town();
        return new PhoneSnapshot.StoreView(storage.types(), storage.total(), mod.core().config().company.communalPercent, t.offlineDay,
                t.offlineCommunal, t.offlineMarket, t.pendingMarketTotal(), mod.core().config().company.offlineWork);
    }
}
