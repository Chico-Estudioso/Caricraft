package com.chicoestudioso.caricraft.server.cobbleverse;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.cobbleverse.ExpeditionService;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.integration.cobbledollars.CobbleDollarsBridge;
import com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.PhoneActionHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * Expediciones: un Pokémon del equipo se va unos días de Minecraft a un destino y vuelve con CobbleDollars, Carins
 * (para el monedero del grupo) y objetos. El Pokémon no se puede usar mientras está fuera. Los días se miden con el
 * reloj de {@link ExpeditionData}, que avanza aquí cada tick.
 */
public final class ExpeditionManager {
    private static final Random RANDOM = new Random();
    private static long ticks;

    private ExpeditionManager() {
    }

    private static boolean enabled(CaricraftServer mod) {
        return CobbleverseManager.active(mod) && mod.core().expeditions().enabled();
    }

    /** {@code spec}: "destino:nivel" (p. ej. {@code cave:1}; el nivel va de 0 a 3). */
    public static ActionResult start(CaricraftServer mod, ServerPlayer player, String spec, String pokemonId) {
        if (!enabled(mod)) {
            return ActionResult.fail("cv_disabled");
        }
        String destinationId;
        int tierIndex;
        UUID uuid;
        try {
            int sep = spec.lastIndexOf(':');
            destinationId = spec.substring(0, sep);
            tierIndex = Integer.parseInt(spec.substring(sep + 1));
            uuid = UUID.fromString(pokemonId);
        } catch (RuntimeException e) {
            return ActionResult.fail("invalid_request");
        }
        ExpeditionService service = mod.core().expeditions();
        ExpeditionData data = ExpeditionData.get(mod.server());
        PlayerProfile profile = mod.core().onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        long day = mod.core().cobbleverse().day();
        Party party = mod.core().partyOf(player.getUUID());
        int upgrade = party == null ? 0 : party.upgradeLevel(com.chicoestudioso.caricraft.core.shop.AppCatalog.CC_EXPEDITION);
        PokemonBackend backend = CobblemonCompat.backend();
        List<PokemonBackend.PartyMon> mons = backend.party(player);
        PokemonBackend.PartyMon mon = mons.stream().filter(m -> m.uuid().equals(uuid)).findFirst().orElse(null);
        if (mon == null) {
            return ActionResult.fail("cv_pokemon_gone");
        }
        ActionResult check = service.canStart(profile, day, data.of(player.getUUID()).size(), upgrade, destinationId, tierIndex, mon.level());
        if (!check.success()) {
            return check;
        }
        if (backend.inBattle(player)) {
            return ActionResult.fail("cv_exp_blocked_in_battle");
        }
        if (mons.stream().filter(m -> !m.fainted()).count() <= 1 && !mon.fainted()) {
            return ActionResult.fail("cv_exp_blocked_last");
        }
        if (mon.fainted()) {
            return ActionResult.fail("cv_exp_blocked_fainted");
        }
        Optional<Object> taken = backend.take(player, uuid);
        if (taken.isEmpty()) {
            return ActionResult.fail("cv_pokemon_gone");
        }
        long now = data.clock();
        int days = service.days(tierIndex);
        try {
            data.add(player.getUUID(), new ExpeditionData.Away(destinationId, tierIndex, days, now, now + service.durationTicks(tierIndex),
                    backend.save(taken.get(), mod.server().registryAccess()), mon.species(), mon.level(), mon.info().shiny(),
                    mon.aspects(), mon.types(), false));
            saveNow(mod.server());
        } catch (RuntimeException e) {
            data.remove(player.getUUID(), data.of(player.getUUID()).size() - 1);
            backend.restore(player, taken.get());
            CaricraftMod.LOGGER.error("No se pudo mandar de expedición al Pokémon de {}; se devuelve.", player.getGameProfile().getName(), e);
            return ActionResult.fail("internal_error");
        }
        service.recordStart(profile, day);
        player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8f, 0.8f);
        mod.markDirty();
        return ActionResult.ok("cv_exp_started", mon.species(), "caricraft.phone.cv.exp." + destinationId, days);
    }

    /** {@code slot}: cuál de sus expediciones (0, 1…); vacío = la primera. */
    public static ActionResult claim(CaricraftServer mod, ServerPlayer player, String slot) {
        return finish(mod, player, slot(slot), false);
    }

    public static ActionResult cancel(CaricraftServer mod, ServerPlayer player, String slot) {
        return finish(mod, player, slot(slot), true);
    }

    private static int slot(String raw) {
        try {
            return raw == null || raw.isBlank() ? 0 : Math.max(0, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static ActionResult finish(CaricraftServer mod, ServerPlayer player, int slot, boolean cancel) {
        if (!CobbleverseManager.active(mod)) {
            return ActionResult.fail("cv_disabled");
        }
        ExpeditionData data = ExpeditionData.get(mod.server());
        List<ExpeditionData.Away> mine = data.of(player.getUUID());
        if (slot < 0 || slot >= mine.size()) {
            return ActionResult.fail("cv_exp_none");
        }
        ExpeditionData.Away away = mine.get(slot);
        long now = data.clock();
        if (!cancel && now < away.end) {
            // Horas de Minecraft que faltan (1.000 ticks cada una).
            return ActionResult.fail("cv_exp_not_ready", Math.max(1, (away.end - now + 999) / 1000));
        }
        PokemonBackend backend = CobblemonCompat.backend();
        Object pokemon;
        try {
            pokemon = backend.load(away.pokemon, mod.server().registryAccess());
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.error("No se pudo cargar el Pokémon de expedición de {}; se conserva en los datos.",
                    player.getGameProfile().getName(), e);
            return ActionResult.fail("internal_error");
        }
        data.remove(player.getUUID(), slot);
        try {
            backend.restore(player, pokemon);
        } catch (RuntimeException e) {
            data.put(player.getUUID(), slot, away);
            CaricraftMod.LOGGER.error("No se pudo devolver el Pokémon de expedición a {}", player.getGameProfile().getName(), e);
            return ActionResult.fail("internal_error");
        }
        saveNow(mod.server());
        mod.markDirty();
        if (cancel) {
            return ActionResult.ok("cv_exp_cancelled", away.species);
        }
        ExpeditionService.Destination destination = ExpeditionService.destination(away.destination);
        ExpeditionService.Tier tier = ExpeditionService.tier(Math.max(0, Math.min(ExpeditionService.TIERS.size() - 1, away.tier)));
        ExpeditionService.Reward reward = destination == null ? new ExpeditionService.Reward(0, 0, Map.of())
                : mod.core().expeditions().roll(destination, tier, away.level, ExpeditionService.typeMatch(destination, away.types), RANDOM);
        long dollars = reward.dollars();
        if (dollars > 0 && !CobbleDollarsBridge.add(player, dollars)) {
            PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
            if (profile != null) {
                profile.setPendingDollars(profile.pendingDollars() + dollars);
            }
        }
        int given = 0;
        for (Map.Entry<String, Integer> item : reward.items().entrySet()) {
            ResourceLocation id = ResourceLocation.tryParse(item.getKey());
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                PhoneActionHandler.giveItemTo(player, item.getKey(), item.getValue());
                given += item.getValue();
            }
        }
        Party party = mod.core().partyOf(player.getUUID());
        long carins = 0;
        if (party != null) {
            party.incrementStat("expeditions", 1);
            if (reward.carins() > 0 && mod.core().economy().credit(party.wallet(), reward.carins(), "expedition", away.destination, null)
                    == EconomyService.Result.OK) {
                carins = reward.carins();
            }
        }
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.5f);
        return ActionResult.ok("cv_exp_back", away.species, dollars, carins, given);
    }

    /** Avanza el reloj de expediciones cada tick y, cada 30 s, avisa a quien tenga una expedición recién terminada. */
    public static void tick(MinecraftServer server, CaricraftServer mod) {
        if (!enabled(mod)) {
            return;
        }
        ExpeditionData data = ExpeditionData.get(server);
        data.advance(server.overworld().getDayTime());
        if (++ticks % 600 != 0) {
            return;
        }
        data.setDirty();
        long now = data.clock();
        for (Map.Entry<UUID, List<ExpeditionData.Away>> entry : data.all().entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                continue;
            }
            boolean changed = false;
            for (ExpeditionData.Away away : entry.getValue()) {
                if (!away.notified && now >= away.end) {
                    away.notified = true;
                    changed = true;
                    mod.notify(player, true, "caricraft.notify.expedition_back", List.of("cobblemon:" + plain(away.species)));
                }
            }
            if (changed) {
                data.setDirty();
                mod.sendSnapshot(player);
            }
        }
    }

    /** Administración/QA: termina ya todas las expediciones. */
    public static int finishAll(MinecraftServer server) {
        ExpeditionData data = ExpeditionData.get(server);
        long now = data.clock();
        int n = 0;
        for (List<ExpeditionData.Away> list : data.all().values()) {
            for (int i = 0; i < list.size(); i++) {
                list.set(i, list.get(i).withEnd(now));
                n++;
            }
        }
        data.setDirty();
        return n;
    }

    private static String plain(String species) {
        int i = species.indexOf(':');
        return i < 0 ? species : species.substring(i + 1);
    }

    private static void saveNow(MinecraftServer server) {
        try {
            server.overworld().getDataStorage().save();
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.warn("No se pudieron guardar ya los datos de expediciones (se guardarán con el mundo)", e);
        }
    }

    static PhoneSnapshot.ExpeditionView view(CaricraftServer mod, ServerPlayer player, PlayerProfile profile) {
        if (!enabled(mod)) {
            return null;
        }
        ExpeditionService service = mod.core().expeditions();
        List<PhoneSnapshot.DestinationView> destinations = new ArrayList<>();
        for (ExpeditionService.Destination d : ExpeditionService.DESTINATIONS) {
            destinations.add(new PhoneSnapshot.DestinationView(d.id(), d.icon(), d.types(),
                    d.loot().stream().map(ExpeditionService.Loot::item).toList()));
        }
        ExpeditionData data = ExpeditionData.get(mod.server());
        long now = data.clock();
        List<PhoneSnapshot.AwayView> away = data.of(player.getUUID()).stream()
                .map(a -> new PhoneSnapshot.AwayView(a.species, a.aspects, a.shiny, a.level, a.destination, a.tier, a.days,
                        Math.max(0, a.end - now), Math.max(1, a.end - a.start), now >= a.end))
                .toList();
        List<PhoneSnapshot.ExpTierView> tiers = new ArrayList<>();
        for (int i = 0; i < ExpeditionService.TIERS.size(); i++) {
            ExpeditionService.Tier tier = ExpeditionService.TIERS.get(i);
            ExpeditionService.Reward base = service.guaranteed(tier, 1, false);
            tiers.add(new PhoneSnapshot.ExpTierView(tier.id(), service.days(i), tier.minLevel(), base.dollars(), base.carins(), tier.rolls(),
                    tier.rareRolls()));
        }
        Party party = mod.core().partyOf(player.getUUID());
        int upgrade = party == null ? 0 : party.upgradeLevel(com.chicoestudioso.caricraft.core.shop.AppCatalog.CC_EXPEDITION);
        return new PhoneSnapshot.ExpeditionView(destinations, tiers, service.perDay(upgrade),
                service.startedToday(profile, mod.core().cobbleverse().day()), away, ExpeditionService.slots(upgrade));
    }
}
