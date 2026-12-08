package com.chicoestudioso.caricraft.server.cobbleverse;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseService;
import com.chicoestudioso.caricraft.core.cobbleverse.SellCart;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.integration.cobbledollars.CobbleDollarsBridge;
import com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Pestaña Vender del CobbleCentro: el PC por cajas, los Pokémon marcados (del equipo o del PC) y la venta de todos a la vez.
 * Las marcas viven en el servidor ({@link SellCart}) mientras el jugador está conectado; todo se vuelve a comprobar al vender.
 */
public final class SellDesk {
    private static final Map<UUID, SellCart> CARTS = new HashMap<>();

    private SellDesk() {
    }

    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CARTS.remove(handler.getPlayer().getUUID()));
    }

    static SellCart cart(ServerPlayer player) {
        return CARTS.computeIfAbsent(player.getUUID(), id -> new SellCart());
    }

    /** Nivel de la mejora «Más ventas» del dúo del jugador. */
    static int salesUpgrade(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        return party == null ? 0 : party.upgradeLevel(AppCatalog.CC_SALES);
    }

    private static boolean open(CaricraftServer mod) {
        return CobbleverseManager.active(mod) && mod.core().config().cobbleverse.sellPokemon;
    }

    // ------------------------------------------------------------------ vista

    /** Caja del PC que está mirando (solo con el CobbleCentro abierto), o {@code null}. */
    static PhoneSnapshot.PcView pcView(CaricraftServer mod, ServerPlayer player, boolean battle) {
        SellCart cart = CARTS.get(player.getUUID());
        if (!open(mod) || cart == null || cart.box() < 0) {
            return null;
        }
        PokemonBackend backend = CobblemonCompat.backend();
        int boxes = Math.min(SellCart.MAX_BOXES, backend.pcBoxCount(player));
        if (boxes <= 0) {
            return new PhoneSnapshot.PcView(0, 0, List.of());
        }
        cart.showBox(cart.box(), boxes);
        CobbleverseService service = mod.core().cobbleverse();
        List<PhoneSnapshot.SellView> mons = new ArrayList<>();
        for (PokemonBackend.PartyMon mon : backend.pcBox(player, cart.box())) {
            mons.add(sellView(service, mon, pcBlocked(service, mon, battle)));
        }
        return new PhoneSnapshot.PcView(cart.box(), boxes, mons);
    }

    static PhoneSnapshot.SellView sellView(CobbleverseService service, PokemonBackend.PartyMon mon, String blocked) {
        return new PhoneSnapshot.SellView(mon.uuid().toString(), mon.species(), mon.nickname(), mon.level(), mon.info().shiny(),
                mon.info().ivTotal(), service.config().cobbleverse.sellPokemon ? service.sellPrice(mon.info()) : 0, blocked,
                mon.aspects(), mon.info().evTotal());
    }

    private static String pcBlocked(CobbleverseService service, PokemonBackend.PartyMon mon, boolean battle) {
        if (mon.pastured()) {
            return "pastured";
        }
        return service.sellBlocked(mon.info(), false, battle);
    }

    /** Marcados (quitando los que ya no están) y lo que se pagaría por todos. */
    static Marks marks(CaricraftServer mod, ServerPlayer player, List<PokemonBackend.PartyMon> party) {
        SellCart cart = CARTS.get(player.getUUID());
        if (!open(mod) || cart == null || cart.size() == 0) {
            return new Marks(List.of(), 0);
        }
        CobbleverseService service = mod.core().cobbleverse();
        PokemonBackend backend = CobblemonCompat.backend();
        long total = 0;
        List<String> kept = new ArrayList<>();
        for (String id : cart.marked()) {
            Optional<PokemonBackend.PartyMon> mon = find(backend, player, party, id);
            if (mon.isPresent()) {
                kept.add(id);
                total += service.sellPrice(mon.get().info());
            }
        }
        cart.retain(kept::contains);
        return new Marks(List.copyOf(kept), total);
    }

    record Marks(List<String> ids, long total) {
    }

    private static Optional<PokemonBackend.PartyMon> find(PokemonBackend backend, ServerPlayer player, List<PokemonBackend.PartyMon> party,
                                                         String id) {
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        for (PokemonBackend.PartyMon mon : party) {
            if (mon.uuid().equals(uuid)) {
                return Optional.of(mon);
            }
        }
        return backend.pcMon(player, uuid);
    }

    // ------------------------------------------------------------------ acciones

    /** Enseña una caja del PC ({@code -1} para volver al equipo). */
    public static ActionResult showBox(CaricraftServer mod, ServerPlayer player, String arg) {
        if (!open(mod)) {
            return ActionResult.fail("cv_disabled");
        }
        int box;
        try {
            box = Integer.parseInt(arg);
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        cart(player).showBox(box, Math.min(SellCart.MAX_BOXES, CobblemonCompat.backend().pcBoxCount(player)));
        return ActionResult.ok("cv_pc_box");
    }

    /** Marca o desmarca un Pokémon del equipo o del PC. */
    public static ActionResult toggle(CaricraftServer mod, ServerPlayer player, String pokemonId) {
        if (!open(mod)) {
            return ActionResult.fail("cv_disabled");
        }
        SellCart cart = cart(player);
        if (cart.isMarked(pokemonId)) {
            cart.unmark(pokemonId);
            return ActionResult.ok("cv_unmarked");
        }
        CobbleverseService service = mod.core().cobbleverse();
        PokemonBackend backend = CobblemonCompat.backend();
        List<PokemonBackend.PartyMon> party = backend.party(player);
        Optional<PokemonBackend.PartyMon> mon = find(backend, player, party, pokemonId);
        if (mon.isEmpty()) {
            return ActionResult.fail("cv_pokemon_gone");
        }
        boolean inParty = party.stream().anyMatch(m -> m.uuid().equals(mon.get().uuid()));
        String blocked = inParty ? service.sellBlocked(mon.get().info(), party.size() <= 1, backend.inBattle(player))
                : pcBlocked(service, mon.get(), backend.inBattle(player));
        if (blocked != null) {
            return ActionResult.fail("cv_sell_blocked_" + blocked);
        }
        PlayerProfile profile = CobbleverseManager.profile(mod, player);
        int left = service.salesLeft(profile, service.day(), salesUpgrade(mod, player));
        if (cart.toggle(pokemonId, left) == SellCart.Toggle.FULL) {
            return left <= 0 ? ActionResult.fail("cv_sell_limit", service.maxSalesPerDay(salesUpgrade(mod, player)))
                    : ActionResult.fail("cv_mark_full", left);
        }
        return ActionResult.ok("cv_marked");
    }

    public static ActionResult clear(CaricraftServer mod, ServerPlayer player) {
        cart(player).clear();
        return ActionResult.ok("cv_marks_cleared");
    }

    /**
     * Vende todos los marcados: primero los del PC y luego los del equipo, dejando siempre uno en el equipo. Cada uno se
     * comprueba otra vez; si algo falla con uno, se devuelve y se sigue con los demás.
     */
    public static ActionResult sellMarked(CaricraftServer mod, ServerPlayer player) {
        if (!open(mod)) {
            return ActionResult.fail("cv_disabled");
        }
        if (!CobbleDollarsBridge.available()) {
            return ActionResult.fail("cv_no_cobbledollars");
        }
        SellCart cart = cart(player);
        if (cart.size() == 0) {
            return ActionResult.fail("cv_nothing_marked");
        }
        CobbleverseService service = mod.core().cobbleverse();
        PokemonBackend backend = CobblemonCompat.backend();
        if (backend.inBattle(player)) {
            return ActionResult.fail("cv_sell_blocked_in_battle");
        }
        PlayerProfile profile = CobbleverseManager.profile(mod, player);
        long day = service.day();
        int upgrade = salesUpgrade(mod, player);
        List<String> order = new ArrayList<>();
        List<PokemonBackend.PartyMon> party = backend.party(player);
        // Primero los del PC: así el equipo no se queda vacío por el camino.
        for (String id : cart.marked()) {
            if (party.stream().noneMatch(m -> m.uuid().toString().equals(id))) {
                order.add(id);
            }
        }
        for (String id : cart.marked()) {
            if (!order.contains(id)) {
                order.add(id);
            }
        }
        int sold = 0;
        long earned = 0;
        int skipped = 0;
        for (String id : order) {
            if (!service.canSell(profile, day, upgrade).success()) {
                break;
            }
            UUID uuid = UUID.fromString(id);
            party = backend.party(player);
            PokemonBackend.PartyMon inParty = party.stream().filter(m -> m.uuid().equals(uuid)).findFirst().orElse(null);
            PokemonBackend.PartyMon mon = inParty != null ? inParty : backend.pcMon(player, uuid).orElse(null);
            String blocked = mon == null ? "gone" : inParty != null ? service.sellBlocked(mon.info(), party.size() <= 1, false)
                    : pcBlocked(service, mon, false);
            if (blocked != null) {
                skipped++;
                cart.unmark(id);
                continue;
            }
            long price = service.sellPrice(mon.info());
            Optional<Object> taken = inParty != null ? backend.take(player, uuid) : backend.takeFromPc(player, uuid);
            if (taken.isEmpty()) {
                skipped++;
                cart.unmark(id);
                continue;
            }
            if (!CobbleDollarsBridge.add(player, price)) {
                if (inParty != null) {
                    backend.restore(player, taken.get());
                } else {
                    backend.restoreToPc(player, taken.get());
                }
                break;
            }
            service.recordSale(profile, day);
            cart.unmark(id);
            sold++;
            earned += price;
        }
        if (sold == 0) {
            if (skipped > 0) {
                return ActionResult.fail("cv_pokemon_gone");
            }
            return service.canSell(profile, day, upgrade).success() ? ActionResult.fail("cv_no_cobbledollars")
                    : ActionResult.fail("cv_sell_limit", service.maxSalesPerDay(upgrade));
        }
        Party partyOf = mod.core().partyOf(player.getUUID());
        if (partyOf != null) {
            partyOf.incrementStat("pokemon_sold", sold);
        }
        cart.trim(service.salesLeft(profile, day, upgrade));
        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 0.8f);
        mod.markDirty();
        return ActionResult.ok("cv_sold_many", sold, earned);
    }
}
