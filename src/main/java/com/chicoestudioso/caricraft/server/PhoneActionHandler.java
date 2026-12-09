package com.chicoestudioso.caricraft.server;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.CaricraftState;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.core.lens.LensService;
import com.chicoestudioso.caricraft.core.camp.TravelRequest;
import com.chicoestudioso.caricraft.server.camp.CampTravel;
import com.chicoestudioso.caricraft.server.camp.TravelManager;
import com.chicoestudioso.caricraft.server.lens.PhotoUploads;
import com.chicoestudioso.caricraft.server.challenge.ChallengeManager;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Recibe las acciones del CariPhone (en el hilo del servidor), las valida y delega en el núcleo.
 */
public final class PhoneActionHandler {
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,48}");
    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private PhoneActionHandler() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(PhoneActionPayload.TYPE,
                (payload, context) -> handle(context.player(), payload));
    }

    static void handle(ServerPlayer player, PhoneActionPayload payload) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || payload.action() == null) {
            return;
        }
        if (payload.action() == PhoneAction.REQUEST_SNAPSHOT && !payload.arg1().isEmpty() && payload.arg1().length() <= 32) {
            // arg1: la app abierta (o «home», «closed», «all»). El foco se guarda aunque el limitador frene el snapshot.
            mod.setFocus(player.getUUID(), payload.arg1());
        }
        if (!mod.rateLimiter().tryAcquire(player.getUUID())) {
            return;
        }
        CaricraftCore core = mod.core();
        CaricraftState state = core.state();
        UUID uuid = player.getUUID();
        core.onPlayerJoin(uuid, player.getGameProfile().getName());

        // Jugadores cuyo teléfono cambia con esta acción, además del grupo del actor.
        Set<UUID> alsoRefresh = new HashSet<>();
        ActionResult result;
        try {
            result = switch (payload.action()) {
                case REQUEST_SNAPSHOT -> null;
                case BUY_ITEM -> validId(payload.arg1()) ? core.shop().buy(state, uuid, payload.arg1()) : invalid();
                case ACCEPT_MISSION -> validId(payload.arg1()) ? core.missions().accept(state, uuid, payload.arg1()) : invalid();
                case ABANDON_MISSION -> validId(payload.arg1()) ? core.missions().abandon(state, uuid, payload.arg1()) : invalid();
                case CLAIM_MISSION -> validId(payload.arg1())
                        ? com.chicoestudioso.caricraft.server.routine.RoutineManager.claimMission(mod, player, payload.arg1()) : invalid();
                case DELIVER_MISSION -> validId(payload.arg1())
                        ? core.missions().deliver(state, uuid, payload.arg1(), new ServerInventoryAccess(player)) : invalid();
                case INVITE_PLAYER -> invite(mod, player, payload.arg1(), alsoRefresh);
                case ACCEPT_INVITE -> withUuid(payload.arg1(), from -> {
                    UUID sourceParty = core.partyOf(uuid).id();
                    ActionResult r = core.parties().accept(state, uuid, from);
                    if (r.success()) {
                        com.chicoestudioso.caricraft.server.box.CariBoxManager.onMerge(mod, sourceParty, core.partyOf(uuid), player);
                    }
                    alsoRefresh.add(from);
                    return r;
                });
                case DECLINE_INVITE -> withUuid(payload.arg1(), from -> {
                    alsoRefresh.add(from);
                    return core.parties().decline(state, uuid, from);
                });
                case CANCEL_INVITE -> withUuid(payload.arg1(), to -> {
                    alsoRefresh.add(to);
                    return core.parties().cancel(state, uuid, to);
                });
                case LEAVE_PARTY -> core.parties().requestLeave(state, uuid);
                case CONFIRM_LEAVE_PARTY -> {
                    alsoRefresh.addAll(core.partyOf(uuid).members());
                    yield core.parties().confirmLeave(state, uuid);
                }
                case SELECT_THEME -> validId(payload.arg1()) ? core.shop().selectTheme(state, uuid, payload.arg1()) : invalid();
                case ADD_NOTE -> core.addNote(uuid, payload.arg1());
                case CV_GIFT -> com.chicoestudioso.caricraft.server.cobbleverse.CobbleverseManager.claimGift(mod, player);
                case CV_BUY -> validId(payload.arg1())
                        ? com.chicoestudioso.caricraft.server.cobbleverse.CobbleverseManager.buy(mod, player, payload.arg1()) : invalid();
                case CV_SELL -> payload.arg1().length() <= 36
                        ? com.chicoestudioso.caricraft.server.cobbleverse.CobbleverseManager.sell(mod, player, payload.arg1()) : invalid();
                case CV_PC_BOX -> payload.arg1().length() <= 4
                        ? com.chicoestudioso.caricraft.server.cobbleverse.SellDesk.showBox(mod, player, payload.arg1()) : invalid();
                case CV_SELL_MARK -> payload.arg1().length() <= 36
                        ? com.chicoestudioso.caricraft.server.cobbleverse.SellDesk.toggle(mod, player, payload.arg1()) : invalid();
                case CV_SELL_CLEAR -> com.chicoestudioso.caricraft.server.cobbleverse.SellDesk.clear(mod, player);
                case CV_SELL_MARKED -> com.chicoestudioso.caricraft.server.cobbleverse.SellDesk.sellMarked(mod, player);
                case CV_WONDER -> payload.arg1().length() <= 36
                        ? com.chicoestudioso.caricraft.server.cobbleverse.CobbleverseManager.wonderTrade(mod, player, payload.arg1()) : invalid();
                case CV_LEAGUE_CHALLENGE -> payload.arg1().length() <= 64
                        ? com.chicoestudioso.caricraft.server.cobbleverse.LeagueManager.challenge(mod, player, payload.arg1()) : invalid();
                case CV_LEAGUE_CLAIM -> com.chicoestudioso.caricraft.server.cobbleverse.LeagueManager.claim(mod, player);
                case CV_LEAGUE_TRAIN -> payload.arg1().length() <= 64
                        ? com.chicoestudioso.caricraft.server.cobbleverse.LeagueManager.train(mod, player, payload.arg1()) : invalid();
                case GRAVES_TOGGLE -> com.chicoestudioso.caricraft.server.graves.PlayerGraves.toggle(mod, player);
                case GIGA_OPEN -> com.chicoestudioso.caricraft.server.gadget.Gigaconstructor.open(mod, player);
                case GADGET_SET -> payload.arg1().length() <= 16 && payload.arg2().length() <= 16
                        ? com.chicoestudioso.caricraft.server.gadget.GadgetService.set(player, payload.arg1(), payload.arg2()) : invalid();
                case GADGET_UNDO -> com.chicoestudioso.caricraft.server.gadget.GadgetService.undo(player);
                case CLUB_ENROLL -> payload.arg1().length() <= 36
                        ? com.chicoestudioso.caricraft.server.club.ClubManager.enroll(mod, player, payload.arg1(), true) : invalid();
                case CLUB_LEAVE -> payload.arg1().length() <= 36
                        ? com.chicoestudioso.caricraft.server.club.ClubManager.enroll(mod, player, payload.arg1(), false) : invalid();
                case CLUB_RECOMMEND -> payload.arg1().length() <= 36 && payload.arg2().length() <= 80
                        ? com.chicoestudioso.caricraft.server.club.ClubManager.recommend(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case CLUB_TRAIN -> payload.arg1().length() <= 36
                        ? com.chicoestudioso.caricraft.server.club.ClubManager.train(mod, player, payload.arg1()) : invalid();
                case XP_DEPOSIT -> payload.arg1().length() <= 8
                        ? com.chicoestudioso.caricraft.server.xp.XpBankManager.deposit(mod, player, payload.arg1()) : invalid();
                case XP_WITHDRAW -> payload.arg1().length() <= 8
                        ? com.chicoestudioso.caricraft.server.xp.XpBankManager.withdraw(mod, player, payload.arg1()) : invalid();
                case FOREIGN_SELL -> payload.arg1().length() <= 128 && payload.arg2().length() <= 4
                        ? com.chicoestudioso.caricraft.server.company.ForeignTrade.sell(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case FOREIGN_BUY -> payload.arg1().length() <= 128 && payload.arg2().length() <= 4
                        ? com.chicoestudioso.caricraft.server.company.ForeignTrade.buy(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case CHALLENGE_RATE -> payload.arg1().length() <= 16
                        ? com.chicoestudioso.caricraft.server.challenge.ChallengeManager.rate(mod, player, payload.arg1()) : invalid();
                case COMMUNAL_TAKE -> !payload.arg1().isEmpty() && (payload.arg2().equals("stack") || payload.arg2().equals("half")
                        || payload.arg2().equals("all"))
                        ? com.chicoestudioso.caricraft.server.company.CommunalChests.take(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case CLUB_PLAY -> payload.arg1().length() <= 4 && payload.arg2().length() <= 24
                        ? com.chicoestudioso.caricraft.server.club.ClubManager.play(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case CV_BANNER_PULL -> payload.arg1().length() <= 2
                        ? com.chicoestudioso.caricraft.server.cobbleverse.BannerManager.pull(mod, player, payload.arg1()) : invalid();
                case CV_CRATE -> payload.arg1().length() <= 48
                        ? com.chicoestudioso.caricraft.server.cobbleverse.LuckManager.openCrate(mod, player, payload.arg1()) : invalid();
                case CV_SPIN -> payload.arg1().length() <= 2
                        ? com.chicoestudioso.caricraft.server.cobbleverse.LuckManager.spin(mod, player, payload.arg1()) : invalid();
                case CV_UPGRADE -> payload.arg1().length() <= 48 && payload.arg2().length() <= 36
                        ? com.chicoestudioso.caricraft.server.cobbleverse.LuckManager.upgrade(mod, player, payload.arg1(), payload.arg2())
                        : invalid();
                case CV_FUSE -> payload.arg1().length() <= 48
                        ? com.chicoestudioso.caricraft.server.cobbleverse.LuckManager.fuse(mod, player, payload.arg1()) : invalid();
                case CV_HEAL -> com.chicoestudioso.caricraft.server.cobbleverse.DuoPokemonManager.heal(mod, player);
                case CV_EXP_START -> payload.arg1().length() <= 32 && payload.arg2().length() <= 36
                        ? com.chicoestudioso.caricraft.server.cobbleverse.ExpeditionManager.start(mod, player, payload.arg1(), payload.arg2())
                        : invalid();
                case CV_EXP_CLAIM -> com.chicoestudioso.caricraft.server.cobbleverse.ExpeditionManager.claim(mod, player, payload.arg1());
                case CV_EXP_CANCEL -> com.chicoestudioso.caricraft.server.cobbleverse.ExpeditionManager.cancel(mod, player, payload.arg1());
                case SAVINGS_DEPOSIT -> com.chicoestudioso.caricraft.server.savings.SavingsManager.deposit(mod, player, payload.arg1());
                case SAVINGS_WITHDRAW -> com.chicoestudioso.caricraft.server.savings.SavingsManager.withdraw(mod, player, payload.arg1());
                case CV_TRAIN -> com.chicoestudioso.caricraft.server.cobbleverse.DuoPokemonManager.train(mod, player, payload.arg1());
                case CV_TRAIN_EV -> com.chicoestudioso.caricraft.server.cobbleverse.DuoPokemonManager.trainEv(mod, player, payload.arg1(),
                        payload.arg2());
                case TOGGLE_SHINY_COMPASS -> {
                    var profile = core.onPlayerJoin(uuid, player.getGameProfile().getName());
                    profile.setShinyCompass(!profile.shinyCompass());
                    mod.markDirty();
                    yield com.chicoestudioso.caricraft.core.ActionResult.ok(profile.shinyCompass() ? "shiny_compass_on" : "shiny_compass_off");
                }
                case TOGGLE_TIPS -> {
                    var profile = core.onPlayerJoin(uuid, player.getGameProfile().getName());
                    profile.setTipsEnabled(!profile.tipsEnabled());
                    yield com.chicoestudioso.caricraft.core.ActionResult.ok(profile.tipsEnabled() ? "tips_on" : "tips_off");
                }
                case TOGGLE_HUD -> {
                    if (!core.config().hud.enabled) {
                        yield com.chicoestudioso.caricraft.core.ActionResult.fail("hud_disabled");
                    }
                    var profile = core.onPlayerJoin(uuid, player.getGameProfile().getName());
                    profile.setHudEnabled(!profile.hudEnabled());
                    mod.markDirty();
                    com.chicoestudioso.caricraft.server.hud.BlockProbe.sendState(mod, player);
                    yield com.chicoestudioso.caricraft.core.ActionResult.ok(profile.hudEnabled() ? "hud_on" : "hud_off");
                }
                case TOGGLE_REFILL -> {
                    if (!core.config().refill.enabled) {
                        yield com.chicoestudioso.caricraft.core.ActionResult.fail("refill_disabled");
                    }
                    var profile = core.onPlayerJoin(uuid, player.getGameProfile().getName());
                    profile.setRefillEnabled(!profile.refillEnabled());
                    mod.markDirty();
                    yield com.chicoestudioso.caricraft.core.ActionResult.ok(profile.refillEnabled() ? "refill_on" : "refill_off");
                }
                case MARKET_BUY -> validId(payload.arg1())
                        ? core.market().buy(state, uuid, payload.arg1(), (item, count) -> giveItem(player, item, count)) : invalid();
                case ELITE_EXCHANGE -> {
                    int amount;
                    try {
                        amount = Integer.parseInt(payload.arg2());
                    } catch (NumberFormatException e) {
                        yield invalid();
                    }
                    yield core.exchange().exchange(state, uuid, com.chicoestudioso.caricraft.core.elite.ExchangeService.parse(payload.arg1()),
                            amount, new com.chicoestudioso.caricraft.server.elite.ServerPurse(player));
                }
                case ELITE_BUY -> validId(payload.arg1())
                        ? core.elite().buy(state, uuid, payload.arg1(), offer -> com.chicoestudioso.caricraft.server.elite.EliteGiver.give(player, offer))
                        : invalid();
                case PHOTO_REQUEST -> LensService.PHOTO_ID.matcher(payload.arg1()).matches()
                        ? PhotoUploads.send(mod, player, payload.arg1()) : invalid();
                case PHOTO_DELETE -> {
                    if (!LensService.PHOTO_ID.matcher(payload.arg1()).matches()) {
                        yield invalid();
                    }
                    ActionResult deleted = core.lens().deletePhoto(core.partyOf(uuid), payload.arg1());
                    if (deleted.success()) {
                        mod.photos().deleteIfUnused(payload.arg1(), state);
                    }
                    yield deleted;
                }
                case CAMP_SET -> CampTravel.setCamp(mod, player);
                case CAMP_GPS_FIND -> payload.arg1().length() <= 128
                        ? com.chicoestudioso.caricraft.server.camp.BiomeGpsManager.find(mod, player, payload.arg1()) : invalid();
                case CAMP_GPS_CLEAR -> com.chicoestudioso.caricraft.server.camp.BiomeGpsManager.clear(mod, player);
                case CAMP_GPS_COMPASS -> com.chicoestudioso.caricraft.server.camp.BiomeGpsManager.pointCompass(mod, player);
                case CAMP_TRAVEL -> "partner".equals(payload.arg1())
                        ? TravelManager.request(mod, player, TravelRequest.Kind.GO) : TravelManager.travelToCamp(mod, player);
                case TRAVEL_REQUEST -> TravelManager.request(mod, player,
                        "bring".equals(payload.arg1()) ? TravelRequest.Kind.BRING : TravelRequest.Kind.GO);
                case TRAVEL_ACCEPT -> TravelManager.accept(mod, player);
                case CARIBOX_OPEN -> com.chicoestudioso.caricraft.server.box.CariBoxManager.open(mod, player);
                case TRAVEL_DECLINE -> TravelManager.decline(mod, player);
                case CHALLENGE_BRING_FORWARD -> core.challenge().bringForward(core.partyOf(uuid),
                        ChallengeManager.day(mod.server()), ChallengeManager.night(mod.server()));
                case CHALLENGE_SKIP -> ChallengeManager.skip(mod, player);
                case TRASH_SLOT -> com.chicoestudioso.caricraft.server.trash.TrashManager.trashSlot(mod, player, payload.arg1(),
                        "all".equals(payload.arg2()));
                case TRASH_CURSOR -> com.chicoestudioso.caricraft.server.trash.TrashManager.trashCursor(mod, player, payload.arg1());
                case TRASH_UNDO -> com.chicoestudioso.caricraft.server.trash.TrashManager.undo(mod, player);
                case SORT_INVENTORY -> com.chicoestudioso.caricraft.server.inventory.InventorySorter.sort(player, payload.arg1());
                case WORKSHOP_INFUSE -> com.chicoestudioso.caricraft.server.workshop.Workshop.infuse(player, core.config(),
                        com.chicoestudioso.caricraft.server.workshop.Workshop.infuserLock(core, core.partyOf(uuid)), payload.arg1(), payload.arg2());
                case WORKSHOP_DISENCHANT -> com.chicoestudioso.caricraft.server.workshop.Workshop.disenchant(player, core.config(), payload.arg1(),
                        payload.arg2());
                case COMPANY_FOUND -> com.chicoestudioso.caricraft.server.company.CompanyManager.foundVillage(mod, player, payload.arg1());
                case COMPANY_HIRE -> com.chicoestudioso.caricraft.server.company.CompanyManager.hire(mod, player);
                case COMPANY_JOB -> com.chicoestudioso.caricraft.server.company.CompanyManager.job(mod, player, payload.arg1(), payload.arg2());
                case COMPANY_FOLLOW -> com.chicoestudioso.caricraft.server.company.CompanyManager.follow(mod, player, payload.arg1());
                case COMPANY_TALK -> com.chicoestudioso.caricraft.server.company.CompanyManager.talk(mod, player, payload.arg1());
                case COMPANY_DISMISS -> com.chicoestudioso.caricraft.server.company.CompanyManager.dismiss(mod, player, payload.arg1());
                case COMPANY_INTERACT -> com.chicoestudioso.caricraft.server.company.CompanyManager.interact(mod, player, payload.arg1(), payload.arg2());
                case COMPANY_PROPOSE -> com.chicoestudioso.caricraft.server.company.CompanyManager.propose(mod, player, payload.arg1());
                case FAMILY_BABY -> com.chicoestudioso.caricraft.server.company.CompanyManager.baby(mod, player, payload.arg1());
                case FAMILY_DIVORCE -> com.chicoestudioso.caricraft.server.company.CompanyManager.divorce(mod, player);
                case FAMILY_ACCEPT -> com.chicoestudioso.caricraft.server.company.CompanyManager.accept(mod, player);
                case FAMILY_DECLINE -> com.chicoestudioso.caricraft.server.company.CompanyManager.decline(mod, player);
                case TOWN_INAUGURATE -> com.chicoestudioso.caricraft.server.company.CompanyManager.inaugurate(mod, player, payload.arg1());
                case TOWN_TAX -> com.chicoestudioso.caricraft.server.company.CompanyManager.tax(mod, player, payload.arg1());
                case TOWN_COLLECT -> com.chicoestudioso.caricraft.server.company.CompanyManager.collect(mod, player);
                case TOWN_LOAN -> com.chicoestudioso.caricraft.server.company.CompanyManager.loan(mod, player, payload.arg1());
                case TOWN_REPAY -> com.chicoestudioso.caricraft.server.company.CompanyManager.repay(mod, player, payload.arg1());
                case TOWN_MAYOR -> com.chicoestudioso.caricraft.server.company.CompanyManager.transferMayor(mod, player);
                case CHAT_OPEN -> com.chicoestudioso.caricraft.server.company.CompanyManager.chatOpen(mod, player, payload.arg1());
                case CHAT_SEND -> com.chicoestudioso.caricraft.server.company.CompanyManager.chatSend(mod, player, payload.arg1(), payload.arg2());
                case MECH_DELIVER -> com.chicoestudioso.caricraft.server.caritech.MechInfuser.deliver(mod, player);
                case MECH_BUY_ORBS -> com.chicoestudioso.caricraft.server.caritech.MechInfuser.buyOrbs(mod, player, payload.arg1());
                case MECH_INFUSE -> com.chicoestudioso.caricraft.server.caritech.MechInfuser.infuse(mod, player, payload.arg1());
                case MECH_REROLL -> com.chicoestudioso.caricraft.server.caritech.MechInfuser.reroll(mod, player, payload.arg1());
                case MECH_CHOOSE -> com.chicoestudioso.caricraft.server.caritech.MechInfuser.choose(mod, player, payload.arg1(), payload.arg2());
                case MECH_DISASSEMBLE -> com.chicoestudioso.caricraft.server.caritech.MechInfuser.disassemble(mod, player, payload.arg1());
                case MECH_RUNE -> payload.arg2().length() <= 16
                        ? com.chicoestudioso.caricraft.server.caritech.MechInfuser.rune(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case COMPANY_EQUIP -> com.chicoestudioso.caricraft.server.company.CompanyManager.equip(mod, player, payload.arg1());
                case COMPANY_STAY -> com.chicoestudioso.caricraft.server.company.CompanyManager.stay(mod, player, payload.arg1(), payload.arg2());
                case TOWN_HEAL -> com.chicoestudioso.caricraft.server.company.VillageDefense.healAll(mod, player);
                case TOWN_BUILD -> payload.arg1().length() <= 32
                        ? com.chicoestudioso.caricraft.server.company.VillageDefense.declare(mod, player, payload.arg1()) : invalid();
                case COMPANY_HOME -> payload.arg2().length() <= 120
                        ? com.chicoestudioso.caricraft.server.company.CompanyManager.home(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case COMPANY_SUMMON -> com.chicoestudioso.caricraft.server.company.CompanyManager.summon(mod, player, payload.arg1());
                case TOWN_PLAN -> payload.arg1().length() <= 16 && payload.arg2().length() <= 160
                        ? com.chicoestudioso.caricraft.server.company.BuildingPlanner.act(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case CV_RANCH -> payload.arg1().length() <= 16 && payload.arg2().length() <= 200
                        ? com.chicoestudioso.caricraft.server.ranch.RanchWatch.act(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case TOWN_EXPAND -> payload.arg1().length() <= 128
                        ? com.chicoestudioso.caricraft.server.company.VillageDefense.expand(mod, player, payload.arg1()) : invalid();
                case RECRUIT_AD -> com.chicoestudioso.caricraft.server.company.Recruitment.ad(mod, player);
                case GOODS_BUY -> payload.arg1().length() <= 64 && payload.arg2().length() <= 4
                        ? com.chicoestudioso.caricraft.server.company.VillageCommerce.buyGood(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case BUYER_SELL -> payload.arg1().length() <= 128 && ("inventory".equals(payload.arg2()) || "chest".equals(payload.arg2()))
                        ? com.chicoestudioso.caricraft.server.company.VillageCommerce.sell(mod, player, payload.arg1(), payload.arg2()) : invalid();
                case BLACK_BUY -> payload.arg1().length() <= 4
                        ? com.chicoestudioso.caricraft.server.company.VillageCommerce.buyBlack(mod, player, payload.arg1()) : invalid();
                case MECH_TOTEM -> com.chicoestudioso.caricraft.server.caritech.MechInfuser.totem(mod, player, payload.arg1());
                case MINTER_COLLECT -> payload.arg1().length() <= 128
                        ? com.chicoestudioso.caricraft.server.caritech.Minters.collect(mod, player, payload.arg1()) : invalid();
                case MECH_RELEASE -> payload.arg1().length() <= 16
                        ? com.chicoestudioso.caricraft.server.caritech.MechInfuser.release(mod, player, payload.arg1()) : invalid();
                case PHOTO_PAGE -> {
                    try {
                        PhotoUploads.setAlbumPage(uuid, Integer.parseInt(payload.arg1()));
                    } catch (NumberFormatException e) {
                        yield invalid();
                    }
                    mod.sendSnapshot(player);
                    yield null;
                }
            };
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.error("Error procesando {} de {}", payload.action(), player.getGameProfile().getName(), e);
            result = ActionResult.fail("internal_error");
        }

        if ((payload.action() == PhoneAction.PHOTO_REQUEST || payload.action() == PhoneAction.CARIBOX_OPEN
                || payload.action() == PhoneAction.PHOTO_PAGE || payload.action() == PhoneAction.SORT_INVENTORY
                || payload.action() == PhoneAction.GIGA_OPEN || payload.action() == PhoneAction.CV_RANCH) && result == null) {
            return; // la respuesta es la foto, el propio cofre o el inventario ya ordenado
        }
        boolean quiet = result != null && result.success()
                && (payload.action() == PhoneAction.CHAT_OPEN || payload.action() == PhoneAction.CHAT_SEND
                || payload.action() == PhoneAction.GADGET_SET || payload.action() == PhoneAction.COMMUNAL_TAKE
                || payload.action() == PhoneAction.CHALLENGE_RATE || payload.action() == PhoneAction.CV_PC_BOX
                || payload.action() == PhoneAction.CV_SELL_MARK || payload.action() == PhoneAction.CV_SELL_CLEAR
                || payload.action() == PhoneAction.TOWN_PLAN && !"declare".equals(payload.arg1()) && !"check".equals(payload.arg1()));
        if (result != null) {
            mod.markDirty();
            com.chicoestudioso.caricraft.core.quests.ActionStats.count(core.partyOf(uuid), result);
            if (!quiet) {
                mod.notify(player, result.success(), result.key(), result.args());
            }
            if (result.success() && payload.action() == PhoneAction.CLAIM_MISSION) {
                notifyPartner(mod, player, "caricraft.notify.partner_claimed", List.of(player.getGameProfile().getName(), payload.arg1()));
            }
            if (result.success() && payload.action() == PhoneAction.BUY_ITEM) {
                notifyPartner(mod, player, "caricraft.notify.partner_bought", List.of(player.getGameProfile().getName(), payload.arg1()));
            }
            if (result.success() && payload.action() == PhoneAction.CHALLENGE_BRING_FORWARD) {
                notifyPartner(mod, player, "caricraft.notify.partner_challenge", List.of(player.getGameProfile().getName()));
            }
            if (result.success() && payload.action() == PhoneAction.ACCEPT_INVITE) {
                ServerPlayer inviter = onlinePlayer(mod, payload.arg1());
                if (inviter != null) {
                    mod.notify(inviter, true, "caricraft.notify.invite_accepted", List.of(player.getGameProfile().getName()));
                }
            }
        }
        if (payload.action() == PhoneAction.REQUEST_SNAPSHOT) {
            mod.sendSnapshot(player); // pedir un snapshot (o cambiar de app) no le cambia nada al compañero
            return;
        }
        mod.sendPartySnapshots(uuid);
        for (UUID other : alsoRefresh) {
            ServerPlayer online = mod.server().getPlayerList().getPlayer(other);
            if (online != null && !core.partyOf(uuid).members().contains(other)) {
                mod.sendSnapshot(online);
            }
        }
    }

    private static ActionResult invite(CaricraftServer mod, ServerPlayer player, String name, Set<UUID> alsoRefresh) {
        if (!PLAYER_NAME.matcher(name).matches()) {
            return ActionResult.fail("player_not_found", name);
        }
        ServerPlayer target = mod.server().getPlayerList().getPlayerByName(name);
        if (target == null) {
            return ActionResult.fail("player_not_found", name);
        }
        CaricraftCore core = mod.core();
        core.onPlayerJoin(target.getUUID(), target.getGameProfile().getName());
        ActionResult result = core.parties().invite(core.state(), player.getUUID(), target.getUUID());
        if (result.success()) {
            alsoRefresh.add(target.getUUID());
            mod.notify(target, true, "caricraft.notify.invite_received", List.of(player.getGameProfile().getName()));
        }
        return result;
    }

    /** Entrega ítems; lo que no cabe en el inventario cae a los pies del jugador. */
    /** Da un objeto (lo que no cabe cae al suelo). Lo usa también la tienda Cobbleverse. */
    public static void giveItemTo(ServerPlayer player, String itemId, int count) {
        giveItem(player, itemId, count);
    }

    private static void giveItem(ServerPlayer player, String itemId, int count) {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.parse(itemId);
        net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
        int remaining = count;
        while (remaining > 0) {
            int size = Math.min(remaining, item.getDefaultMaxStackSize());
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(item, size);
            if (!player.getInventory().add(stack) && !stack.isEmpty()) {
                player.drop(stack, false);
            }
            remaining -= size;
        }
        player.containerMenu.broadcastChanges();
    }

    private static void notifyPartner(CaricraftServer mod, ServerPlayer actor, String key, List<String> args) {
        for (UUID member : new ArrayList<>(mod.core().partyOf(actor.getUUID()).members())) {
            if (!member.equals(actor.getUUID())) {
                ServerPlayer online = mod.server().getPlayerList().getPlayer(member);
                if (online != null) {
                    mod.notify(online, true, key, args);
                }
            }
        }
    }

    private static ServerPlayer onlinePlayer(CaricraftServer mod, String uuid) {
        try {
            return mod.server().getPlayerList().getPlayer(UUID.fromString(uuid));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean validId(String id) {
        return ID.matcher(id).matches();
    }

    private static ActionResult invalid() {
        return ActionResult.fail("invalid_request");
    }

    private static ActionResult withUuid(String raw, java.util.function.Function<UUID, ActionResult> action) {
        try {
            return action.apply(UUID.fromString(raw));
        } catch (IllegalArgumentException e) {
            return invalid();
        }
    }
}
