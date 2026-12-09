package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.Building;
import com.chicoestudioso.caricraft.core.company.BuildingPlan;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.network.TownPlanPayload;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Planificador de construcciones de la aldea: el jugador elige un tipo (o una construcción ya declarada) y, mientras lo
 * tiene abierto, el servidor mira la zona cada medio segundo y le manda la lista de requisitos con lo que hay de cada
 * cosa, dónde está lo más cercano, el máximo de la capacidad y los bloques que resaltar en el mundo
 * ({@link TownPlanPayload}).
 *
 * <p>El centro va con el jugador hasta que lo fija; después se puede declarar desde cualquier sitio mientras esa zona esté
 * cargada. Todo se comprueba aquí: el cliente solo enseña lo que llega.
 */
public final class BuildingPlanner {
    /** Cada cuántos ticks se vuelve a mirar la zona. */
    static final int EVERY = 10;

    /**
     * Un plan abierto.
     *
     * @param center centro fijado, o {@code null} si va con el jugador
     * @param key    clave de la construcción declarada que se está viendo, o "" si es nueva
     */
    record Plan(BuildingType type, String dimension, BlockPos center, String key, int size) {
        Plan at(String newDimension, BlockPos newCenter) {
            return new Plan(type, newDimension, newCenter, key, size);
        }
    }

    private static final Map<UUID, Plan> PLANS = new ConcurrentHashMap<>();

    private BuildingPlanner() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(BuildingPlanner::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PLANS.remove(handler.getPlayer().getUUID()));
    }

    /** Para las pruebas: el plan abierto de un jugador ({@code null} si ninguno). */
    static Plan plan(UUID player) {
        return PLANS.get(player);
    }

    /**
     * Acción del CariPhone: {@code start} (arg = tipo), {@code fix} (fija el centro donde está el jugador),
     * {@code follow} (el centro vuelve a ir con él), {@code view} (arg = clave de una construcción declarada),
     * {@code check} (vuelve a mirar ya la construcción que se ve), {@code declare} (declara la del plan en su centro) y
     * {@code stop}.
     */
    public static ActionResult act(CaricraftServer mod, ServerPlayer player, String op, String arg) {
        Party party = mod.core().partyOf(player.getUUID());
        Village v = party == null ? null : party.company().village();
        if (v == null) {
            PLANS.remove(player.getUUID());
            send(player, TownPlanPayload.CLOSED);
            return ActionResult.fail("company_no_village");
        }
        Plan plan = PLANS.get(player.getUUID());
        String here = player.level().dimension().location().toString();
        switch (op) {
            case "start" -> {
                BuildingType type = BuildingType.byId(arg);
                if (type == null) {
                    return ActionResult.fail("invalid_request");
                }
                if (type.cobblemon() && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cobblemon")) {
                    return ActionResult.fail("town_build_cobblemon");
                }
                PLANS.put(player.getUUID(), new Plan(type, here, null, "", 1));
            }
            case "view" -> {
                Building b = party.company().town().defense.buildings.stream().filter(x -> x.key().equals(arg)).findFirst().orElse(null);
                if (b == null || b.kind() == null) {
                    return ActionResult.fail("invalid_request");
                }
                PLANS.put(player.getUUID(), new Plan(b.kind(), b.dimension(), new BlockPos(b.x(), b.y(), b.z()), b.key(), b.size()));
            }
            case "fix" -> {
                if (plan == null || !plan.key().isEmpty()) {
                    return ActionResult.fail("town_plan_none");
                }
                PLANS.put(player.getUUID(), plan.at(here, player.blockPosition()));
            }
            case "follow" -> {
                if (plan == null || !plan.key().isEmpty()) {
                    return ActionResult.fail("town_plan_none");
                }
                PLANS.put(player.getUUID(), plan.at(here, null));
            }
            case "check" -> {
                if (plan == null || plan.key().isEmpty()) {
                    return ActionResult.fail("town_plan_none");
                }
                ActionResult result = VillageDefense.check(mod, player, plan.key());
                refresh(mod, player);
                return result;
            }
            case "declare" -> {
                if (plan == null || !plan.key().isEmpty()) {
                    return ActionResult.fail("town_plan_none");
                }
                String dimension = plan.center() == null ? here : plan.dimension();
                BlockPos center = plan.center() == null ? player.blockPosition() : plan.center();
                ServerLevel level = CompanyManager.levelOf(mod.server(), dimension);
                if (level == null) {
                    return ActionResult.fail("town_plan_unloaded");
                }
                ActionResult result = VillageDefense.declareAt(mod, player, plan.type().id(), level, center);
                if (result.success()) {
                    // Ya está declarada: el plan pasa a enseñarla (su zona y su capacidad).
                    String key = new Building(plan.type().id(), dimension, center.getX(), center.getY(), center.getZ(), true).key();
                    PLANS.put(player.getUUID(), new Plan(plan.type(), dimension, center, key, 1));
                }
                refresh(mod, player);
                return result;
            }
            case "stop" -> {
                PLANS.remove(player.getUUID());
                send(player, TownPlanPayload.CLOSED);
                return ActionResult.ok("town_plan_closed");
            }
            default -> {
                return ActionResult.fail("invalid_request");
            }
        }
        refresh(mod, player);
        return ActionResult.ok("town_plan_" + op);
    }

    private static void tick(MinecraftServer server) {
        if (PLANS.isEmpty() || server.getTickCount() % EVERY != 0) {
            return;
        }
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return;
        }
        for (UUID id : List.copyOf(PLANS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                PLANS.remove(id);
            } else {
                refresh(mod, player);
            }
        }
    }

    /** Mira la zona del plan del jugador y se la manda (o le cierra el planificador si ya no tiene plan o aldea). */
    static void refresh(CaricraftServer mod, ServerPlayer player) {
        Plan plan = PLANS.get(player.getUUID());
        Party party = mod.core().partyOf(player.getUUID());
        Village v = party == null ? null : party.company().village();
        if (plan == null || v == null) {
            PLANS.remove(player.getUUID());
            send(player, TownPlanPayload.CLOSED);
            return;
        }
        // Si se ve una declarada, con su tamaño de ahora (puede haberse ampliado) y si sigue existiendo.
        int size = plan.size();
        if (!plan.key().isEmpty()) {
            Building b = party.company().town().defense.buildings.stream().filter(x -> x.key().equals(plan.key())).findFirst().orElse(null);
            if (b == null) {
                PLANS.remove(player.getUUID());
                send(player, TownPlanPayload.CLOSED);
                return;
            }
            size = b.size();
        }
        BuildingType type = plan.type();
        boolean following = plan.center() == null;
        String dimension = following ? player.level().dimension().location().toString() : plan.dimension();
        BlockPos center = following ? player.blockPosition() : plan.center();
        ServerLevel level = CompanyManager.levelOf(mod.server(), dimension);
        int flags = 0;
        if (VillageDefense.inVillage(v, dimension, center)) {
            flags |= TownPlanPayload.IN_VILLAGE;
        }
        if (type.cobblemon() && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cobblemon")) {
            flags |= TownPlanPayload.NO_COBBLEMON;
        }
        if (plan.key().isEmpty()) {
            for (Building b : party.company().town().defense.buildings) {
                if (VillageDefense.replaces(b, type, dimension, center)) {
                    flags |= TownPlanPayload.REPLACES;
                    break;
                }
            }
        }
        List<String> groups = BuildingPlan.groups(type);
        List<TownPlanPayload.Need> needs = new ArrayList<>();
        List<Integer> marks = new ArrayList<>();
        int counted = 0;
        int total = 0;
        int ring = type.radius(size);
        if (level != null && level.isLoaded(center)) {
            flags |= TownPlanPayload.LOADED;
            BuildingSurvey.Result seen = BuildingSurvey.survey(level, center, type, size, true);
            if (seen.ready(type)) {
                flags |= TownPlanPayload.READY;
            }
            for (BuildingPlan.Need need : BuildingPlan.needs(type, seen.counts())) {
                int[] near = seen.nearest().get(need.group());
                needs.add(new TownPlanPayload.Need(need.group(), need.have(), need.need(), near != null,
                        near == null ? 0 : near[0], near == null ? 0 : near[1], near == null ? 0 : near[2]));
            }
            for (BuildingSurvey.Mark mark : seen.marks()) {
                if (marks.size() >= TownPlanPayload.MAX_MARKS) {
                    break;
                }
                marks.add(TownPlanPayload.mark(mark.group(), mark.dx(), mark.dy(), mark.dz(), mark.excess()));
            }
            counted = seen.reach().counted();
            total = seen.reach().total();
            ring = seen.reach().ring();
        } else {
            for (BuildingPlan.Need need : BuildingPlan.needs(type, Map.of())) {
                needs.add(new TownPlanPayload.Need(need.group(), 0, need.need(), false, 0, 0, 0));
            }
        }
        if (groups.size() > 16) {
            marks.clear(); // no cabe el índice del grupo (no pasa con los tipos de ahora)
        }
        send(player, new TownPlanPayload(true, type.id(), dimension, center, following, size, flags, plan.key(), counted, total,
                type.capacityCap(size), ring, needs, marks));
    }

    private static void send(ServerPlayer player, TownPlanPayload payload) {
        if (ServerPlayNetworking.canSend(player, TownPlanPayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
