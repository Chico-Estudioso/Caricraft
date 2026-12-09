package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import com.chicoestudioso.caricraft.core.company.Candidate;
import com.chicoestudioso.caricraft.core.company.ChatLog;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyState;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.RecruitService;
import com.chicoestudioso.caricraft.core.company.RecruitTopic;
import com.chicoestudioso.caricraft.core.company.TownService;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Servidor del reclutamiento: el tablón «Buscan aldea» se renueva cada día, los candidatos contestan por CariChat según
 * lo que la aldea tiene de verdad ({@link RecruitService.Facts}) y los convencidos llegan a la puesta de sol siguiente al
 * centro de la aldea (cuando está cargada), sin cama.
 */
public final class Recruitment {
    private static final Random RANDOM = new Random();

    private Recruitment() {
    }

    static boolean cobblemon() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cobblemon");
    }

    /** Cada 10 s: tablón del día y llegadas. */
    static void tick(CaricraftServer mod, MinecraftServer server) {
        RecruitService recruit = mod.core().recruit();
        if (!recruit.enabled()) {
            return;
        }
        long day = mod.core().day();
        long now = mod.core().clock().now();
        ServerLevel overworld = server.overworld();
        long gameTime = overworld.getGameTime();
        for (Party party : mod.core().state().parties().values()) {
            CompanyState state = party.company();
            if (state.village() == null) {
                continue;
            }
            long before = state.candidates().size();
            List<Candidate> known = new ArrayList<>(state.candidates());
            for (Candidate gone : recruit.refreshBoard(party, day, cobblemon(), RANDOM)) {
                state.chat().drop(gone.id().toString());
            }
            boolean fresh = false;
            for (Candidate c : state.candidates()) {
                if (!known.contains(c)) {
                    introduce(party, c, now);
                    fresh = true;
                }
            }
            if (fresh || state.candidates().size() != before) {
                mod.markDirty();
            }
            if (fresh) {
                CompanyManager.notifyParty(mod, party, "caricraft.notify.recruit_board", List.of());
            }
            arrivals(mod, server, party, gameTime);
        }
    }

    /** Se presenta en su conversación: busca aldea y le gustaría trabajar de lo suyo. */
    private static void introduce(Party party, Candidate c, long now) {
        party.company().chat().post(c.id().toString(), c.id().toString(), c.name(), true,
                c.wish() == Profession.NONE ? "caricraft.recruit.intro_any" : "caricraft.recruit.intro", List.of(c.wish().key()), now);
    }

    private static void arrivals(CaricraftServer mod, MinecraftServer server, Party party, long gameTime) {
        RecruitService recruit = mod.core().recruit();
        Village village = party.company().village();
        for (Candidate c : new ArrayList<>(party.company().candidates())) {
            if (!recruit.due(c, gameTime)) {
                continue;
            }
            ServerLevel level = CompanyManager.levelOf(server, village.dimension());
            BlockPos center = new BlockPos(village.x(), village.y(), village.z());
            if (level == null || !level.isLoaded(center)) {
                continue; // llega cuando alguien esté cerca de la aldea
            }
            Companion companion = recruit.arrive(party, c);
            CompanyManager.spawn(level, party, companion, center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5);
            CompanyManager.notifyParty(mod, party, "caricraft.notify.recruit_arrived", List.of(companion.name()));
            CompanyManager.npcSays(mod, party, companion, ChatLog.VILLAGE, "caricraft.chat.event.arrived", List.of(), 40, false);
            mod.markDirty();
        }
    }

    /** Lo que la aldea respalda hoy para este candidato. */
    static RecruitService.Facts facts(CaricraftServer mod, Party party, Candidate c) {
        CompanyState state = party.company();
        long now = mod.core().clock().now();
        var buildings = state.town().defense.buildings;
        boolean freeBed = freeBed(mod, party);
        BuildingType place = BuildingType.workplaceOf(c.wish());
        boolean wishPlace = buildings.stream().anyMatch(b -> b.ok() && (place == null ? b.kind() != null && b.kind().worker() != null
                : b.type().equals(place.id())));
        boolean safe = state.companions().stream().anyMatch(o -> !o.child() && o.profession() == Profession.GUARD)
                || buildings.stream().anyMatch(b -> b.ok() && b.type().equals(BuildingType.BARRACKS.id()))
                || state.town().defense.lastRaidWon;
        boolean rich = TownService.level(state, now) >= 2 || TownService.hasBanker(state, now)
                || buildings.stream().anyMatch(b -> b.ok() && b.type().equals(BuildingType.BANK.id()));
        boolean nature = buildings.stream().anyMatch(b -> b.ok() && (b.type().equals(BuildingType.FARM.id())
                || b.type().equals(BuildingType.DOCK.id()) || b.type().equals(BuildingType.SAWMILL.id())
                || b.type().equals(BuildingType.APRICORN_GROVE.id())));
        boolean pokemon = buildings.stream().anyMatch(b -> b.ok() && b.kind() != null && b.kind().cobblemon());
        return new RecruitService.Facts(freeBed, wishPlace, safe, rich, TownService.adults(state), nature, pokemon);
    }

    /**
     * Si hay una cama libre en una casa declarada. Con las casas cargadas se miran las camas de verdad; si alguna está lejos
     * y sin cargar (se le escribe desde el Nether o de viaje), vale la última cuenta de camas de la aldea frente a los
     * vecinos que ya tienen la suya, para que el candidato no diga que no hay cama solo porque nadie está cerca.
     */
    static boolean freeBed(CaricraftServer mod, Party party) {
        CompanyState state = party.company();
        if (CompanyManager.beds(mod, party).stream()
                .anyMatch(bed -> state.companions().stream().noneMatch(other -> bed.key().equals(other.home())))) {
            return true;
        }
        boolean allLoaded = true;
        for (var b : state.town().defense.buildings) {
            if (b.ok() && BuildingType.HOUSE.id().equals(b.type())) {
                ServerLevel level = CompanyManager.levelOf(mod.server(), b.dimension());
                if (level == null || !level.isLoaded(new BlockPos(b.x(), b.y(), b.z()))) {
                    allLoaded = false;
                    break;
                }
            }
        }
        if (allLoaded) {
            return false;
        }
        long homed = state.companions().stream().filter(o -> o.home() != null && !o.home().isEmpty()).count();
        return state.town().beds() > homed;
    }

    /** Mensaje de CariChat a un candidato: contesta al poco según lo que le cuentas. */
    static ActionResult pitch(CaricraftServer mod, ServerPlayer player, Party party, Candidate c, String text) {
        ServerLevel overworld = mod.server().overworld();
        RecruitService.Reply reply = mod.core().recruit().pitch(party, c, text, facts(mod, party, c), mod.core().day(),
                overworld.getGameTime(), overworld.getDayTime());
        CompanyManager.npcSaysAs(mod, party, c.id().toString(), c.name(), c.id().toString(), "caricraft.recruit.reply." + reply.key(),
                reply.args(), 30 + RANDOM.nextInt(40), true);
        if (c.state() == Candidate.State.COMING) {
            CompanyManager.notifyParty(mod, party, "caricraft.notify.recruit_convinced", List.of(c.name()));
        }
        mod.markDirty();
        return ActionResult.ok("chat_sent");
    }

    /** Anuncio en el tablón: gente nueva a cambio de Carins. */
    public static ActionResult ad(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        List<Candidate> known = new ArrayList<>(party.company().candidates());
        List<Candidate> gone = new ArrayList<>();
        ActionResult result = mod.core().recruit().postAd(party, mod.core().day(), cobblemon(), RANDOM, gone);
        if (result.success()) {
            gone.forEach(c -> party.company().chat().drop(c.id().toString()));
            long now = mod.core().clock().now();
            party.company().candidates().stream().filter(c -> !known.contains(c)).forEach(c -> introduce(party, c, now));
            mod.markDirty();
        }
        return result;
    }

    static List<PhoneSnapshot.CandidateView> views(CaricraftServer mod, Party party) {
        long day = mod.core().day();
        long gameTime = mod.server().overworld().getGameTime();
        long talkDay = RecruitService.worldDay(mod.server().overworld().getDayTime());
        List<PhoneSnapshot.CandidateView> out = new ArrayList<>();
        for (Candidate c : party.company().candidates()) {
            if (c.state() == Candidate.State.GONE) {
                continue;
            }
            out.add(new PhoneSnapshot.CandidateView(c.id().toString(), c.name(), c.female(), c.seed(), c.wish().id(), c.personality().id(),
                    c.interest(), c.state().name().toLowerCase(java.util.Locale.ROOT), c.revealed().stream().map(RecruitTopic::id).toList(),
                    Math.max(0, RecruitService.TALKS_PER_DAY - c.talkToday(talkDay)), Math.max(0, c.expiresDay() - day + 1),
                    c.state() == Candidate.State.COMING ? Math.max(0, c.arriveAt() - gameTime) : 0));
        }
        return out;
    }
}
