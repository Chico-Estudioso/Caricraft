package com.chicoestudioso.caricraft.server;

import com.chicoestudioso.caricraft.core.CaricraftState;
import com.chicoestudioso.caricraft.core.camp.CampSite;
import com.chicoestudioso.caricraft.core.challenge.ChallengeState;
import com.chicoestudioso.caricraft.core.chronicle.ChronicleEntry;
import com.chicoestudioso.caricraft.core.economy.LedgerEntry;
import com.chicoestudioso.caricraft.core.lens.Photo;
import com.chicoestudioso.caricraft.core.mission.MissionState;
import com.chicoestudioso.caricraft.core.mission.MissionStatus;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Serialización NBT explícita y versionada de {@link CaricraftState}.
 * Si cambia el formato: incrementar {@link CaricraftState#SCHEMA_VERSION} y añadir el paso en {@link #migrate}.
 */
public final class StateCodec {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caricraft Mod");

    private StateCodec() {
    }

    public static CompoundTag write(CaricraftState state) {
        CompoundTag root = new CompoundTag();
        root.putInt("schemaVersion", CaricraftState.SCHEMA_VERSION);
        ListTag parties = new ListTag();
        state.parties().values().forEach(party -> parties.add(writeParty(party)));
        root.put("parties", parties);
        ListTag profiles = new ListTag();
        state.profiles().values().forEach(profile -> profiles.add(writeProfile(profile)));
        root.put("profiles", profiles);
        return root;
    }

    public static CaricraftState read(CompoundTag root) {
        CompoundTag data = migrate(root.copy());
        CaricraftState state = new CaricraftState();
        ListTag parties = data.getList("parties", Tag.TAG_COMPOUND);
        for (int i = 0; i < parties.size(); i++) {
            try {
                Party party = readParty(parties.getCompound(i));
                state.parties().put(party.id(), party);
            } catch (RuntimeException e) {
                LOGGER.error("Grupo {} ilegible; se omite.", i, e);
            }
        }
        ListTag profiles = data.getList("profiles", Tag.TAG_COMPOUND);
        for (int i = 0; i < profiles.size(); i++) {
            try {
                PlayerProfile profile = readProfile(profiles.getCompound(i));
                state.profiles().put(profile.uuid(), profile);
            } catch (RuntimeException e) {
                LOGGER.error("Perfil {} ilegible; se omite.", i, e);
            }
        }
        return state;
    }

    /** Aplica migraciones de esquema en orden. */
    static CompoundTag migrate(CompoundTag root) {
        int version = root.contains("schemaVersion", Tag.TAG_INT) ? root.getInt("schemaVersion") : CaricraftState.SCHEMA_VERSION;
        if (version > CaricraftState.SCHEMA_VERSION) {
            LOGGER.warn("Datos guardados con un esquema más nuevo ({} > {}). Se intentará leer igualmente.",
                    version, CaricraftState.SCHEMA_VERSION);
        }
        if (version < 2) {
            migrateV1ToV2(root);
        }
        root.putInt("schemaVersion", CaricraftState.SCHEMA_VERSION);
        return root;
    }

    /**
     * v1 → v2: los viajes con el compañero pasan de CariCamp a la app TP Dúo. Quien ya compró CariCamp
     * no pierde esa función: se le da TP Dúo.
     */
    private static void migrateV1ToV2(CompoundTag root) {
        ListTag parties = root.getList("parties", Tag.TAG_COMPOUND);
        for (int i = 0; i < parties.size(); i++) {
            CompoundTag party = parties.getCompound(i);
            ListTag apps = party.getList("apps", Tag.TAG_STRING);
            boolean camp = false;
            boolean travel = false;
            for (int j = 0; j < apps.size(); j++) {
                camp |= AppCatalog.CARICAMP.equals(apps.getString(j));
                travel |= AppCatalog.TPDUO.equals(apps.getString(j));
            }
            if (camp && !travel) {
                apps.add(StringTag.valueOf(AppCatalog.TPDUO));
                party.put("apps", apps);
            }
        }
    }

    private static CompoundTag writeParty(Party party) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", party.id());
        tag.putLong("createdAt", party.createdAt());
        ListTag members = new ListTag();
        party.members().forEach(member -> members.add(StringTag.valueOf(member.toString())));
        tag.put("members", members);

        tag.putLong("balance", party.wallet().balance());
        ListTag ledger = new ListTag();
        for (LedgerEntry entry : party.wallet().ledger()) {
            CompoundTag e = new CompoundTag();
            e.putLong("t", entry.time());
            e.putLong("d", entry.delta());
            e.putLong("b", entry.balanceAfter());
            e.putString("r", entry.reason());
            e.putString("x", entry.detail() == null ? "" : entry.detail());
            ledger.add(e);
        }
        tag.put("ledger", ledger);
        tag.put("keys", strings(party.wallet().processedKeys()));
        tag.put("apps", strings(party.ownedApps()));
        tag.put("claimed", strings(party.claimedEver()));
        tag.put("questRewards", strings(party.questRewards()));
        tag.put("biomes", strings(party.discoveredBiomes()));

        ListTag missions = new ListTag();
        for (Map.Entry<String, MissionState> entry : party.missions().entrySet()) {
            MissionState state = entry.getValue();
            CompoundTag m = new CompoundTag();
            m.putString("key", entry.getKey());
            m.putString("id", state.missionId());
            if (state.owner() != null) {
                m.putUUID("owner", state.owner());
            }
            m.putString("status", state.status().name());
            m.putLongArray("progress", state.progress());
            CompoundTag contributions = new CompoundTag();
            state.contributions().forEach((uuid, amount) -> contributions.putLong(uuid.toString(), amount));
            m.put("contrib", contributions);
            m.putLong("cycle", state.cycle());
            m.putLong("acceptedAt", state.acceptedAt());
            m.putLong("completedAt", state.completedAt());
            m.putLong("claimedAt", state.claimedAt());
            missions.add(m);
        }
        tag.put("missions", missions);

        ListTag chronicle = new ListTag();
        for (ChronicleEntry entry : party.chronicle()) {
            CompoundTag c = new CompoundTag();
            c.putLong("t", entry.time());
            c.putString("type", entry.type());
            if (entry.actor() != null) {
                c.putUUID("actor", entry.actor());
            }
            c.putString("name", entry.actorName());
            c.put("args", strings(entry.args()));
            chronicle.add(c);
        }
        tag.put("chronicle", chronicle);

        CompoundTag stats = new CompoundTag();
        party.stats().forEach(stats::putLong);
        tag.put("stats", stats);

        ChallengeState ch = party.challenge();
        CompoundTag challenge = new CompoundTag();
        challenge.putLong("last", ch.lastChallengeDay());
        challenge.putLong("scheduled", ch.scheduledDay());
        challenge.putBoolean("forced", ch.forced());
        challenge.putBoolean("active", ch.active());
        challenge.putInt("nights", ch.nightsCompleted());
        challenge.putLong("kills", ch.totalKills());
        challenge.putLong("carins", ch.totalCarins());
        challenge.putInt("nightKills", ch.nightKills());
        challenge.putLong("nightCarins", ch.nightCarins());
        challenge.putLong("xp", ch.xp());
        challenge.putString("tier", ch.tier().id());
        challenge.putLong("startDay", ch.startDay());
        challenge.putInt("passes", ch.passes());
        challenge.putInt("passProgress", ch.passProgress());
        challenge.putInt("skipped", ch.skipped());
        ListTag bosses = new ListTag();
        for (com.chicoestudioso.caricraft.core.challenge.ChallengeState.BossRecord b : ch.bosses()) {
            CompoundTag e = new CompoundTag();
            e.putInt("level", b.level());
            e.putString("boss", b.boss());
            e.putLong("time", b.time());
            e.putString("players", b.players());
            bosses.add(e);
        }
        challenge.put("bosses", bosses);
        challenge.putInt("adjust", ch.adjust());
        challenge.putLong("ratePending", ch.ratePendingDay());
        challenge.putString("lastRating", ch.lastRating());
        challenge.putString("ratedBy", ch.ratedBy());
        tag.put("challenge", challenge);
        tag.put("routine", writeRoutine(party.routine()));
        CompoundTag caritech = new CompoundTag();
        caritech.putBoolean("mechReady", party.caritech().mechReady);
        tag.put("caritech", caritech);
        CompoundTag savings = new CompoundTag();
        savings.putLong("balance", party.savings().balance());
        savings.putLong("day", party.savings().day());
        savings.putLong("min", party.savings().minToday());
        savings.putLong("total", party.savings().totalInterest());
        savings.putLong("last", party.savings().lastInterest());
        tag.put("savings", savings);
        CompoundTag xp = new CompoundTag();
        xp.putLong("points", party.xpBank().points());
        xp.putLong("in", party.xpBank().deposited());
        xp.putLong("out", party.xpBank().withdrawn());
        tag.put("xpBank", xp);

        CompoundTag market = new CompoundTag();
        party.marketPurchases().forEach(market::putInt);
        tag.put("market", market);
        CompoundTag elite = new CompoundTag();
        party.elitePurchases().forEach(elite::putInt);
        tag.put("elite", elite);
        CompoundTag exchange = new CompoundTag();
        party.exchangeEarned().forEach(exchange::putLong);
        tag.put("exchange", exchange);
        CompoundTag trash = new CompoundTag();
        CompoundTag trashSold = new CompoundTag();
        party.trash().sold().forEach(trashSold::putLong);
        trash.put("sold", trashSold);
        trash.putLong("pending", party.trash().pendingMillis());
        trash.putLong("paid", party.trash().paidCarinMillis());
        trash.putLong("start", party.trash().periodStart());
        tag.put("trash", trash);
        tag.put("company", writeCompany(party.company()));
        tag.put("duoPokemon", writeDuoPokemon(party.pokemon()));

        if (party.camp() != null) {
            CompoundTag camp = new CompoundTag();
            camp.putString("dim", party.camp().dimension());
            camp.putInt("x", party.camp().x());
            camp.putInt("y", party.camp().y());
            camp.putInt("z", party.camp().z());
            camp.putLong("t", party.camp().createdAt());
            tag.put("camp", camp);
        }
        CompoundTag cooldowns = new CompoundTag();
        party.travelCooldowns().forEach((uuid, until) -> cooldowns.putLong(uuid.toString(), until));
        tag.put("travel", cooldowns);

        CompoundTag upgrades = new CompoundTag();
        party.upgradeLevels().forEach(upgrades::putInt);
        tag.put("upgrades", upgrades);
        ListTag photos = new ListTag();
        for (Photo photo : party.photos()) {
            CompoundTag p = new CompoundTag();
            p.putString("id", photo.id());
            p.putUUID("author", photo.author());
            p.putString("name", photo.authorName());
            p.putLong("t", photo.time());
            p.putString("caption", photo.caption());
            p.putInt("w", photo.width());
            p.putInt("h", photo.height());
            p.putInt("bytes", photo.bytes());
            photos.add(p);
        }
        tag.put("photos", photos);
        return tag;
    }

    private static Party readParty(CompoundTag tag) {
        Party party = new Party(tag.getUUID("id"), tag.getLong("createdAt"));
        for (String member : readStrings(tag.getList("members", Tag.TAG_STRING))) {
            party.members().add(UUID.fromString(member));
        }
        List<LedgerEntry> ledger = new ArrayList<>();
        ListTag ledgerTag = tag.getList("ledger", Tag.TAG_COMPOUND);
        for (int i = 0; i < ledgerTag.size(); i++) {
            CompoundTag e = ledgerTag.getCompound(i);
            ledger.add(new LedgerEntry(e.getLong("t"), e.getLong("d"), e.getLong("b"), e.getString("r"), e.getString("x")));
        }
        party.wallet().restore(Math.max(0, tag.getLong("balance")), ledger, readStrings(tag.getList("keys", Tag.TAG_STRING)));
        party.ownedApps().addAll(readStrings(tag.getList("apps", Tag.TAG_STRING)));
        party.claimedEver().addAll(readStrings(tag.getList("claimed", Tag.TAG_STRING)));
        party.questRewards().addAll(readStrings(tag.getList("questRewards", Tag.TAG_STRING)));
        party.discoveredBiomes().addAll(readStrings(tag.getList("biomes", Tag.TAG_STRING)));

        ListTag missions = tag.getList("missions", Tag.TAG_COMPOUND);
        for (int i = 0; i < missions.size(); i++) {
            CompoundTag m = missions.getCompound(i);
            MissionStatus status;
            try {
                status = MissionStatus.valueOf(m.getString("status"));
            } catch (IllegalArgumentException e) {
                LOGGER.warn("Estado de misión desconocido '{}'; se omite.", m.getString("status"));
                continue;
            }
            MissionState state = new MissionState(m.getString("id"), m.hasUUID("owner") ? m.getUUID("owner") : null,
                    status, m.getLongArray("progress"), m.getLong("cycle"), m.getLong("acceptedAt"));
            state.setCompletedAt(m.getLong("completedAt"));
            state.setClaimedAt(m.getLong("claimedAt"));
            CompoundTag contributions = m.getCompound("contrib");
            for (String key : contributions.getAllKeys()) {
                state.contributions().put(UUID.fromString(key), contributions.getLong(key));
            }
            party.missions().put(m.getString("key"), state);
        }

        ListTag chronicle = tag.getList("chronicle", Tag.TAG_COMPOUND);
        for (int i = 0; i < chronicle.size(); i++) {
            CompoundTag c = chronicle.getCompound(i);
            party.chronicle().addLast(new ChronicleEntry(c.getLong("t"), c.getString("type"),
                    c.hasUUID("actor") ? c.getUUID("actor") : null, c.getString("name"),
                    readStrings(c.getList("args", Tag.TAG_STRING))));
        }

        CompoundTag stats = tag.getCompound("stats");
        for (String key : stats.getAllKeys()) {
            party.stats().put(key, stats.getLong(key));
        }

        if (tag.contains("challenge", Tag.TAG_COMPOUND)) {
            CompoundTag c = tag.getCompound("challenge");
            party.challenge().restore(c.getLong("last"), c.getLong("scheduled"), c.getBoolean("forced"),
                    c.getBoolean("active"), c.getInt("nights"), c.getLong("kills"), c.getLong("carins"),
                    c.getInt("nightKills"), c.getLong("nightCarins"));
            party.challenge().restoreXp(c.getLong("xp"), !c.contains("xp"));
            com.chicoestudioso.caricraft.core.challenge.ChallengeTier tier = com.chicoestudioso.caricraft.core.challenge.ChallengeTier.OVERWORLD;
            for (com.chicoestudioso.caricraft.core.challenge.ChallengeTier t : com.chicoestudioso.caricraft.core.challenge.ChallengeTier.values()) {
                if (t.id().equals(c.getString("tier"))) {
                    tier = t;
                }
            }
            party.challenge().restoreTier(tier, c.contains("startDay") ? c.getLong("startDay")
                    : com.chicoestudioso.caricraft.core.challenge.ChallengeState.UNSET);
            party.challenge().restorePasses(c.getInt("passes"), c.getInt("passProgress"), c.getInt("skipped"));
            ListTag bosses = c.getList("bosses", Tag.TAG_COMPOUND);
            List<com.chicoestudioso.caricraft.core.challenge.ChallengeState.BossRecord> records = new ArrayList<>();
            for (int i = 0; i < bosses.size(); i++) {
                CompoundTag e = bosses.getCompound(i);
                records.add(new com.chicoestudioso.caricraft.core.challenge.ChallengeState.BossRecord(e.getInt("level"),
                        e.getString("boss"), e.getLong("time"), e.getString("players")));
            }
            party.challenge().restoreBosses(records);
            // Mundos de antes de las valoraciones: la última noche jugada se puede valorar nada más actualizar.
            long lastNight = c.getLong("last");
            long pending = c.contains("ratePending") ? c.getLong("ratePending")
                    : lastNight >= 0 ? lastNight : com.chicoestudioso.caricraft.core.challenge.ChallengeState.NONE;
            party.challenge().restoreRating(c.getInt("adjust"), pending, c.getString("lastRating"), c.getString("ratedBy"));
        }
        if (tag.contains("routine", Tag.TAG_COMPOUND)) {
            readRoutine(tag.getCompound("routine"), party.routine());
        }
        party.caritech().mechReady = tag.getCompound("caritech").getBoolean("mechReady");
        if (tag.contains("savings", Tag.TAG_COMPOUND)) {
            CompoundTag sv = tag.getCompound("savings");
            party.savings().restore(sv.getLong("balance"), sv.contains("day") ? sv.getLong("day") : Long.MIN_VALUE, sv.getLong("min"),
                    sv.getLong("total"), sv.getLong("last"));
        }
        if (tag.contains("xpBank", Tag.TAG_COMPOUND)) {
            CompoundTag xp = tag.getCompound("xpBank");
            party.xpBank().restore(xp.getLong("points"), xp.getLong("in"), xp.getLong("out"));
        }
        if (tag.contains("duoPokemon", Tag.TAG_COMPOUND)) {
            readDuoPokemon(tag.getCompound("duoPokemon"), party.pokemon());
        }
        CompoundTag exchange = tag.getCompound("exchange");
        for (String key : exchange.getAllKeys()) {
            party.exchangeEarned().put(key, exchange.getLong(key));
        }
        if (tag.contains("trash", Tag.TAG_COMPOUND)) {
            CompoundTag trash = tag.getCompound("trash");
            CompoundTag trashSold = trash.getCompound("sold");
            java.util.Map<String, Long> sold = new java.util.HashMap<>();
            for (String key : trashSold.getAllKeys()) {
                sold.put(key, trashSold.getLong(key));
            }
            party.trash().restore(sold, trash.getLong("pending"), trash.getLong("paid"),
                    trash.contains("start") ? trash.getLong("start") : com.chicoestudioso.caricraft.core.trash.TrashLedger.UNSET);
        }
        if (tag.contains("company", Tag.TAG_COMPOUND)) {
            readCompany(tag.getCompound("company"), party.company());
        }
        CompoundTag elite = tag.getCompound("elite");
        for (String key : elite.getAllKeys()) {
            party.elitePurchases().put(key, elite.getInt(key));
        }
        CompoundTag market = tag.getCompound("market");
        for (String key : market.getAllKeys()) {
            party.marketPurchases().put(key, market.getInt(key));
        }
        if (tag.contains("camp", Tag.TAG_COMPOUND)) {
            CompoundTag camp = tag.getCompound("camp");
            party.setCamp(new CampSite(camp.getString("dim"), camp.getInt("x"), camp.getInt("y"), camp.getInt("z"), camp.getLong("t")));
        }
        CompoundTag cooldowns = tag.getCompound("travel");
        for (String key : cooldowns.getAllKeys()) {
            party.travelCooldowns().put(UUID.fromString(key), cooldowns.getLong(key));
        }
        CompoundTag upgrades = tag.getCompound("upgrades");
        for (String key : upgrades.getAllKeys()) {
            party.upgradeLevels().put(key, upgrades.getInt(key));
        }
        ListTag photos = tag.getList("photos", Tag.TAG_COMPOUND);
        for (int i = 0; i < photos.size(); i++) {
            CompoundTag p = photos.getCompound(i);
            if (p.hasUUID("author")) {
                party.photos().add(new Photo(p.getString("id"), p.getUUID("author"), p.getString("name"), p.getLong("t"),
                        p.getString("caption"), p.getInt("w"), p.getInt("h"), p.getInt("bytes")));
            }
        }
        return party;
    }

    private static CompoundTag writeRoutine(com.chicoestudioso.caricraft.core.routine.RoutineState r) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("streakLast", r.streakLastDay());
        tag.putInt("streakDays", r.streakDays());
        tag.putInt("streakBest", r.streakBest());
        tag.putLong("shieldWeek", r.shieldWeek());
        tag.putLong("duoPaid", r.duoPaidDay());
        ListTag active = new ListTag();
        r.activeDay().forEach((member, day) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("m", member);
            e.putLong("d", day);
            active.add(e);
        });
        tag.put("active", active);
        tag.putLong("eventWeek", r.eventWeek());
        tag.putLong("eventBase", r.eventBaseline());
        tag.putInt("eventPaid", r.eventPaid());
        CompoundTag medals = new CompoundTag();
        r.medals().forEach(medals::putInt);
        tag.put("medals", medals);
        return tag;
    }

    private static void readRoutine(CompoundTag tag, com.chicoestudioso.caricraft.core.routine.RoutineState r) {
        java.util.Map<UUID, Long> active = new java.util.LinkedHashMap<>();
        ListTag list = tag.getList("active", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            if (e.hasUUID("m")) {
                active.put(e.getUUID("m"), e.getLong("d"));
            }
        }
        r.restoreStreak(tag.contains("streakLast") ? tag.getLong("streakLast") : -1, tag.getInt("streakDays"), tag.getInt("streakBest"),
                tag.contains("shieldWeek") ? tag.getLong("shieldWeek") : Long.MIN_VALUE,
                tag.contains("duoPaid") ? tag.getLong("duoPaid") : -1, active);
        r.restoreEvent(tag.contains("eventWeek") ? tag.getLong("eventWeek") : Long.MIN_VALUE, tag.getLong("eventBase"), tag.getInt("eventPaid"));
        CompoundTag medals = tag.getCompound("medals");
        for (String id : medals.getAllKeys()) {
            r.medals().put(id, Math.max(0, Math.min(3, medals.getInt(id))));
        }
    }

    private static CompoundTag writeDuoPokemon(com.chicoestudioso.caricraft.core.cobbleverse.DuoPokemonState s) {
        CompoundTag tag = new CompoundTag();
        int n = com.chicoestudioso.caricraft.core.cobbleverse.HuntService.TARGETS;
        tag.putLong("huntDay", s.huntDay());
        int[] progress = new int[n];
        byte[] paid = new byte[n];
        for (int i = 0; i < n; i++) {
            progress[i] = s.huntProgress(i);
            paid[i] = (byte) (s.huntPaid(i) ? 1 : 0);
        }
        tag.putIntArray("huntProgress", progress);
        tag.putByteArray("huntPaid", paid);
        tag.putBoolean("huntCleared", s.huntCleared());
        tag.putBoolean("huntDuo", s.huntDuoBonus());
        CompoundTag contrib = new CompoundTag();
        s.huntContrib().forEach((uuid, count) -> contrib.putInt(uuid.toString(), count));
        tag.put("huntContrib", contrib);
        tag.putLong("huntWeek", s.huntWeek());
        tag.putInt("weekClears", s.weekClears());
        tag.putBoolean("weekPaid", s.weekPaid());
        tag.put("shinies", dexEntries(s.shinies()));
        tag.put("rares", dexEntries(s.rares()));
        tag.put("legends", dexEntries(s.legends()));
        tag.put("species", strings(s.species()));
        CompoundTag types = new CompoundTag();
        s.typeCounts().forEach(types::putInt);
        tag.put("types", types);
        tag.putLong("captures", s.captures());
        tag.put("goals", strings(s.goalsDone()));
        return tag;
    }

    private static ListTag dexEntries(List<com.chicoestudioso.caricraft.core.cobbleverse.DuoPokemonState.DexEntry> entries) {
        ListTag list = new ListTag();
        for (var entry : entries) {
            CompoundTag e = new CompoundTag();
            e.putString("species", entry.species());
            e.putString("player", entry.player());
            e.putInt("level", entry.level());
            e.putBoolean("shiny", entry.shiny());
            e.putInt("catchRate", entry.catchRate());
            e.putLong("t", entry.time());
            list.add(e);
        }
        return list;
    }

    private static List<com.chicoestudioso.caricraft.core.cobbleverse.DuoPokemonState.DexEntry> readDexEntries(ListTag list) {
        List<com.chicoestudioso.caricraft.core.cobbleverse.DuoPokemonState.DexEntry> entries = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            entries.add(new com.chicoestudioso.caricraft.core.cobbleverse.DuoPokemonState.DexEntry(e.getString("species"),
                    e.getString("player"), e.getInt("level"), e.getBoolean("shiny"), e.getInt("catchRate"), e.getLong("t")));
        }
        return entries;
    }

    private static void readDuoPokemon(CompoundTag tag, com.chicoestudioso.caricraft.core.cobbleverse.DuoPokemonState s) {
        byte[] paidBytes = tag.getByteArray("huntPaid");
        boolean[] paid = new boolean[paidBytes.length];
        for (int i = 0; i < paidBytes.length; i++) {
            paid[i] = paidBytes[i] != 0;
        }
        java.util.Map<UUID, Integer> contrib = new java.util.LinkedHashMap<>();
        CompoundTag c = tag.getCompound("huntContrib");
        for (String key : c.getAllKeys()) {
            try {
                contrib.put(UUID.fromString(key), c.getInt(key));
            } catch (IllegalArgumentException ignored) {
                // entrada corrupta: se ignora
            }
        }
        s.restoreHunt(tag.contains("huntDay") ? tag.getLong("huntDay") : -1, tag.getIntArray("huntProgress"), paid,
                tag.getBoolean("huntCleared"), tag.getBoolean("huntDuo"), contrib,
                tag.contains("huntWeek") ? tag.getLong("huntWeek") : -1, tag.getInt("weekClears"), tag.getBoolean("weekPaid"));
        java.util.Map<String, Integer> types = new java.util.LinkedHashMap<>();
        CompoundTag t = tag.getCompound("types");
        for (String key : t.getAllKeys()) {
            types.put(key, t.getInt(key));
        }
        s.restoreDex(readDexEntries(tag.getList("shinies", Tag.TAG_COMPOUND)), readDexEntries(tag.getList("rares", Tag.TAG_COMPOUND)),
                readDexEntries(tag.getList("legends", Tag.TAG_COMPOUND)),
                new java.util.LinkedHashSet<>(readStrings(tag.getList("species", Tag.TAG_STRING))), types, tag.getLong("captures"),
                new java.util.LinkedHashSet<>(readStrings(tag.getList("goals", Tag.TAG_STRING))));
    }

    private static CompoundTag writeProfile(PlayerProfile profile) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("uuid", profile.uuid());
        tag.putString("name", profile.name());
        if (profile.partyId() != null) {
            tag.putUUID("party", profile.partyId());
        }
        tag.put("cosmetics", strings(profile.ownedCosmetics()));
        tag.putString("theme", profile.theme());
        tag.putLong("cooldown", profile.linkCooldownUntil());
        tag.putBoolean("starterPhone", profile.starterPhoneGiven());
        tag.putInt("phoneSerial", profile.phoneSerial());
        tag.putBoolean("tips", profile.tipsEnabled());
        tag.putBoolean("hud", profile.hudEnabled());
        tag.putBoolean("graves", profile.gravesEnabled());
        tag.putBoolean("refill", profile.refillEnabled());
        tag.putLong("giftDay", profile.giftDay());
        tag.putInt("giftsToday", profile.giftsToday());
        tag.putLong("cvDay", profile.cobbleverseDay());
        tag.putInt("cvSales", profile.salesToday());
        tag.putInt("cvWonders", profile.wondersToday());
        CompoundTag bought = new CompoundTag();
        profile.boughtToday().forEach(bought::putInt);
        tag.put("cvBought", bought);
        tag.putLong("cvHealAt", profile.lastHealAt());
        tag.putLong("cvPending", profile.pendingDollars());
        tag.putBoolean("cvShinyCompass", profile.shinyCompass());
        if (profile.spouse() != null) {
            tag.putUUID("spouse", profile.spouse());
            tag.putString("spouseName", profile.spouseName());
            tag.putBoolean("spouseNpc", profile.spouseNpc());
            tag.putLong("marriedAt", profile.marriedAt());
        }
        tag.putLong("lastBaby", profile.lastBabyAt());
        CompoundTag mech = new CompoundTag();
        profile.mechSlots().forEach(mech::putString);
        tag.put("mech", mech);
        CompoundTag pity = new CompoundTag();
        profile.bannerPity().forEach(pity::putInt);
        tag.put("bannerPity", pity);
        tag.putLong("gigaEnergy", profile.gigaEnergy());
        CompoundTag league = new CompoundTag();
        league.putString("tier", profile.leagueTier());
        league.putLong("week", profile.leagueWeek());
        league.putInt("points", profile.leaguePoints());
        league.putLong("day", profile.leagueDay());
        league.putInt("battles", profile.leagueBattles());
        league.putInt("totalWins", profile.leagueTotalWins());
        league.putLong("pending", profile.leaguePending());
        league.putInt("lastRank", profile.leagueLastRank());
        league.putLong("closed", profile.leagueClosed());
        league.put("beaten", strings(profile.leagueBeaten()));
        league.putLong("pendingDollars", profile.leaguePendingDollars());
        league.put("pendingItems", strings(profile.leaguePendingItems()));
        tag.put("league", league);
        tag.put("minters", strings(profile.minters()));
        return tag;
    }

    private static PlayerProfile readProfile(CompoundTag tag) {
        PlayerProfile profile = new PlayerProfile(tag.getUUID("uuid"), tag.getString("name"));
        if (tag.hasUUID("party")) {
            profile.setPartyId(tag.getUUID("party"));
        }
        profile.ownedCosmetics().addAll(readStrings(tag.getList("cosmetics", Tag.TAG_STRING)));
        profile.setTheme(tag.getString("theme"));
        profile.setLinkCooldownUntil(tag.getLong("cooldown"));
        profile.setStarterPhoneGiven(tag.getBoolean("starterPhone"));
        profile.setPhoneSerial(tag.getInt("phoneSerial"));
        profile.setTipsEnabled(!tag.contains("tips") || tag.getBoolean("tips"));
        profile.setHudEnabled(!tag.contains("hud") || tag.getBoolean("hud"));
        profile.setGravesEnabled(!tag.contains("graves") || tag.getBoolean("graves"));
        profile.setRefillEnabled(!tag.contains("refill") || tag.getBoolean("refill"));
        profile.setGiftDay(tag.contains("giftDay") ? tag.getLong("giftDay") : -1);
        profile.setGiftsToday(tag.getInt("giftsToday"));
        profile.setCobbleverseDay(tag.contains("cvDay") ? tag.getLong("cvDay") : -1);
        profile.setSalesToday(tag.getInt("cvSales"));
        profile.setWondersToday(tag.getInt("cvWonders"));
        CompoundTag bought = tag.getCompound("cvBought");
        for (String key : bought.getAllKeys()) {
            profile.boughtToday().put(key, bought.getInt(key));
        }
        profile.setLastHealAt(tag.getLong("cvHealAt"));
        profile.setPendingDollars(tag.getLong("cvPending"));
        profile.setShinyCompass(!tag.contains("cvShinyCompass") || tag.getBoolean("cvShinyCompass"));
        if (tag.hasUUID("spouse")) {
            profile.marry(tag.getUUID("spouse"), tag.getString("spouseName"), tag.getBoolean("spouseNpc"), tag.getLong("marriedAt"));
        }
        profile.setLastBabyAt(tag.getLong("lastBaby"));
        CompoundTag mech = tag.getCompound("mech");
        for (String key : mech.getAllKeys()) {
            profile.mechSlots().put(key, mech.getString(key));
        }
        profile.minters().addAll(readStrings(tag.getList("minters", Tag.TAG_STRING)));
        if (tag.contains("league", Tag.TAG_COMPOUND)) {
            CompoundTag league = tag.getCompound("league");
            profile.setLeagueTier(league.getString("tier").isEmpty() ? "bronze" : league.getString("tier"));
            profile.setLeagueWeek(league.getLong("week"));
            profile.setLeaguePoints(league.getInt("points"));
            profile.setLeagueDay(league.getLong("day"));
            profile.setLeagueBattles(league.getInt("battles"));
            profile.setLeagueTotalWins(league.getInt("totalWins"));
            profile.setLeaguePending(league.getLong("pending"));
            profile.setLeagueLastRank(league.getInt("lastRank"));
            profile.setLeagueClosed(league.getLong("closed"));
            profile.leagueBeaten().addAll(readStrings(league.getList("beaten", Tag.TAG_STRING)));
            profile.setLeaguePendingDollars(league.getLong("pendingDollars"));
            profile.leaguePendingItems().addAll(readStrings(league.getList("pendingItems", Tag.TAG_STRING)));
        }
        profile.setGigaEnergy(tag.getLong("gigaEnergy"));
        CompoundTag pity = tag.getCompound("bannerPity");
        for (String key : pity.getAllKeys()) {
            profile.bannerPity().put(key, pity.getInt(key));
        }
        return profile;
    }

    private static ListTag strings(Collection<String> values) {
        ListTag list = new ListTag();
        values.forEach(value -> list.add(StringTag.valueOf(value)));
        return list;
    }

    private static List<String> readStrings(ListTag list) {
        List<String> values = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            values.add(list.getString(i));
        }
        return values;
    }

    private static CompoundTag writeCompany(com.chicoestudioso.caricraft.core.company.CompanyState company) {
        CompoundTag tag = new CompoundTag();
        com.chicoestudioso.caricraft.core.company.Village v = company.village();
        if (v != null) {
            CompoundTag village = new CompoundTag();
            village.putString("name", v.name());
            village.putString("dim", v.dimension());
            village.putInt("x", v.x());
            village.putInt("y", v.y());
            village.putInt("z", v.z());
            village.putInt("r", v.radius());
            village.putInt("cx", v.chestX());
            village.putInt("cy", v.chestY());
            village.putInt("cz", v.chestZ());
            village.putLong("t", v.foundedAt());
            tag.put("village", village);
        }
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (com.chicoestudioso.caricraft.core.company.Companion c : company.companions()) {
            CompoundTag one = new CompoundTag();
            one.putUUID("id", c.id());
            one.putString("name", c.name());
            one.putBoolean("female", c.female());
            one.putLong("seed", c.skinSeed());
            one.putString("job", c.profession().id());
            one.putInt("hearts", c.hearts());
            if (c.following() != null) {
                one.putUUID("follow", c.following());
            }
            one.putLong("recovers", c.recoversAt());
            one.putString("home", c.home());
            one.putString("dim", c.lastDimension());
            one.putInt("x", c.lastX());
            one.putInt("y", c.lastY());
            one.putInt("z", c.lastZ());
            CompoundTag talk = new CompoundTag();
            c.lastTalk().forEach((player, day) -> talk.putLong(player.toString(), day));
            one.put("talk", talk);
            one.putInt("mood", c.rawMood());
            one.putLong("moodAt", c.moodAt());
            if (c.spouse() != null) {
                one.putUUID("spouse", c.spouse());
                one.putString("spouseName", c.spouseName());
            }
            one.putBoolean("born", c.born());
            one.putBoolean("child", c.child());
            one.putLong("adultAt", c.adultAt());
            net.minecraft.nbt.ListTag parents = new net.minecraft.nbt.ListTag();
            for (int i = 0; i < c.parents().size(); i++) {
                CompoundTag parent = new CompoundTag();
                parent.putUUID("id", c.parents().get(i));
                parent.putString("name", i < c.parentNames().size() ? c.parentNames().get(i) : "");
                parents.add(parent);
            }
            one.put("parents", parents);
            one.putLong("parentSeed", c.parentSeed());
            one.putLong("lastBaby", c.lastBabyAt());
            one.putLong("workDay", c.workDay());
            one.putInt("workUnits", c.workUnits());
            one.putLong("lastWage", c.lastWage());
            one.put("work", writeWork(c.work()));
            net.minecraft.nbt.ListTag memories = new net.minecraft.nbt.ListTag();
            for (com.chicoestudioso.caricraft.core.company.Memory memory : c.memories()) {
                CompoundTag m = new CompoundTag();
                m.putString("type", memory.type());
                if (memory.player() != null) {
                    m.putUUID("player", memory.player());
                }
                m.putLong("time", memory.time());
                m.putString("arg", memory.arg() == null ? "" : memory.arg());
                memories.add(m);
            }
            one.put("memories", memories);
            one.put("interactions", perPlayer(c.interactions()));
            CompoundTag chatHearts = new CompoundTag();
            c.chatHearts().forEach((player, day) -> chatHearts.putLong(player.toString(), day));
            one.put("chatHearts", chatHearts);
            list.add(one);
        }
        tag.put("companions", list);
        tag.put("town", writeTown(company.town()));
        net.minecraft.nbt.ListTag babies = new net.minecraft.nbt.ListTag();
        for (com.chicoestudioso.caricraft.core.company.Baby baby : company.babies().values()) {
            CompoundTag b = new CompoundTag();
            b.putUUID("id", baby.id());
            b.putString("name", baby.name());
            b.putBoolean("female", baby.female());
            b.putLong("seed", baby.seed());
            b.putUUID("a", baby.parentA());
            b.putString("aName", baby.parentAName());
            if (baby.parentB() != null) {
                b.putUUID("b", baby.parentB());
                b.putString("bName", baby.parentBName());
            }
            b.putLong("parentSeed", baby.parentSeed());
            b.putLong("born", baby.bornAt());
            babies.add(b);
        }
        tag.put("babies", babies);
        tag.put("chat", writeChat(company.chat()));
        tag.put("board", writeBoard(company));
        tag.put("club", writeClub(company.club()));
        return tag;
    }

    /** Club del casino: vecinos apuntados (con su equipo) y la cartelera del día (con sus semillas, que no salen del servidor). */
    private static CompoundTag writeClub(com.chicoestudioso.caricraft.core.club.ClubState club) {
        CompoundTag tag = new CompoundTag();
        ListTag trainers = new ListTag();
        for (com.chicoestudioso.caricraft.core.club.ClubTrainer t : club.trainers()) {
            CompoundTag one = new CompoundTag();
            one.putUUID("id", t.companion());
            one.putInt("level", t.level());
            one.putString("team", String.join(",", t.team()));
            one.putInt("wins", t.wins());
            one.putInt("losses", t.losses());
            one.putLong("trained", t.trainedDay());
            trainers.add(one);
        }
        tag.put("trainers", trainers);
        ListTag card = new ListTag();
        for (com.chicoestudioso.caricraft.core.club.ClubMatch m : club.card()) {
            CompoundTag one = new CompoundTag();
            one.putInt("i", m.index());
            one.putUUID("trainer", m.trainer());
            one.putString("home", String.join(",", m.homeTeam()));
            one.putInt("homeLevel", m.homeLevel());
            one.putString("rival", m.rivalName());
            one.putInt("club", m.rivalClub());
            one.putString("team", String.join(",", m.rivalTeam()));
            one.putInt("level", m.rivalLevel());
            one.putLong("seed", m.seed());
            one.putInt("oh", m.oddsHome());
            one.putInt("oa", m.oddsAway());
            one.putInt("winner", m.winner());
            one.putString("side", m.betSide());
            one.putLong("bet", m.bet());
            one.putLong("payout", m.payout());
            card.add(one);
        }
        tag.put("card", card);
        tag.putLong("day", club.cardDay());
        tag.putLong("totalBet", club.totalBet());
        tag.putLong("totalWon", club.totalWon());
        tag.putInt("battles", club.battles());
        return tag;
    }

    private static java.util.List<String> csv(String text) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String s : text.split(",")) {
            if (!s.isBlank()) {
                out.add(s.trim());
            }
        }
        return out;
    }

    private static void readClub(CompoundTag tag, com.chicoestudioso.caricraft.core.club.ClubState club) {
        java.util.List<com.chicoestudioso.caricraft.core.club.ClubTrainer> trainers = new java.util.ArrayList<>();
        ListTag list = tag.getList("trainers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            if (!one.hasUUID("id")) {
                continue;
            }
            trainers.add(com.chicoestudioso.caricraft.core.club.ClubTrainer.restore(one.getUUID("id"), one.getInt("level"),
                    csv(one.getString("team")), one.getInt("wins"), one.getInt("losses"), one.getLong("trained")));
        }
        java.util.List<com.chicoestudioso.caricraft.core.club.ClubMatch> card = new java.util.ArrayList<>();
        ListTag matches = tag.getList("card", Tag.TAG_COMPOUND);
        for (int i = 0; i < matches.size(); i++) {
            CompoundTag one = matches.getCompound(i);
            if (!one.hasUUID("trainer")) {
                continue;
            }
            card.add(new com.chicoestudioso.caricraft.core.club.ClubMatch(card.size(), one.getUUID("trainer"), csv(one.getString("home")),
                    one.getInt("homeLevel"), one.getString("rival"),
                    one.getInt("club"), csv(one.getString("team")), one.getInt("level"), one.getLong("seed"), one.getInt("oh"), one.getInt("oa"),
                    one.getInt("winner"), one.getString("side"), one.getLong("bet"), one.getLong("payout")));
        }
        club.restore(trainers, card, tag.contains("day") ? tag.getLong("day") : Long.MIN_VALUE, tag.getLong("totalBet"),
                tag.getLong("totalWon"), tag.getInt("battles"));
    }

    private static CompoundTag writeBoard(com.chicoestudioso.caricraft.core.company.CompanyState company) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("day", company.boardDay());
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (com.chicoestudioso.caricraft.core.company.Candidate c : company.candidates()) {
            CompoundTag one = new CompoundTag();
            one.putUUID("id", c.id());
            one.putString("name", c.name());
            one.putBoolean("female", c.female());
            one.putLong("seed", c.seed());
            one.putString("wish", c.wish().id());
            one.putString("likes", String.join(",", c.likes().stream().map(com.chicoestudioso.caricraft.core.company.RecruitTopic::id).toList()));
            one.putString("dislike", c.dislike() == null ? "" : c.dislike().id());
            one.putLong("expires", c.expiresDay());
            one.putInt("interest", c.interest());
            one.putString("state", c.state().name());
            one.putLong("arrive", c.arriveAt());
            one.putLong("talkDay", c.talkDay());
            one.putInt("talks", c.talkCount());
            one.putInt("hints", c.hints());
            one.putLong("greetDay", c.greetDay());
            one.putLong("remindDay", c.remindDay());
            one.putString("told", String.join(",", c.told().stream().map(com.chicoestudioso.caricraft.core.company.RecruitTopic::id).toList()));
            list.add(one);
        }
        tag.put("candidates", list);
        return tag;
    }

    private static java.util.List<com.chicoestudioso.caricraft.core.company.RecruitTopic> topics(String csv) {
        java.util.List<com.chicoestudioso.caricraft.core.company.RecruitTopic> out = new java.util.ArrayList<>();
        for (String id : csv.split(",")) {
            com.chicoestudioso.caricraft.core.company.RecruitTopic t = com.chicoestudioso.caricraft.core.company.RecruitTopic.byId(id);
            if (t != null) {
                out.add(t);
            }
        }
        return out;
    }

    private static void readBoard(CompoundTag tag, com.chicoestudioso.caricraft.core.company.CompanyState company) {
        java.util.List<com.chicoestudioso.caricraft.core.company.Candidate> list = new java.util.ArrayList<>();
        net.minecraft.nbt.ListTag candidates = tag.getList("candidates", Tag.TAG_COMPOUND);
        for (int i = 0; i < candidates.size(); i++) {
            CompoundTag one = candidates.getCompound(i);
            java.util.List<com.chicoestudioso.caricraft.core.company.RecruitTopic> likes = topics(one.getString("likes"));
            if (!one.hasUUID("id") || likes.size() < 2) {
                continue;
            }
            com.chicoestudioso.caricraft.core.company.Candidate c = new com.chicoestudioso.caricraft.core.company.Candidate(one.getUUID("id"),
                    one.getString("name"), one.getBoolean("female"), one.getLong("seed"),
                    com.chicoestudioso.caricraft.core.company.Profession.of(one.getString("wish")), likes,
                    com.chicoestudioso.caricraft.core.company.RecruitTopic.byId(one.getString("dislike")), one.getLong("expires"));
            com.chicoestudioso.caricraft.core.company.Candidate.State state;
            try {
                state = com.chicoestudioso.caricraft.core.company.Candidate.State.valueOf(one.getString("state"));
            } catch (IllegalArgumentException e) {
                state = com.chicoestudioso.caricraft.core.company.Candidate.State.LOOKING;
            }
            c.restore(one.getInt("interest"), state, one.getLong("arrive"), one.getLong("talkDay"), one.getInt("talks"), one.getInt("hints"),
                    new java.util.HashSet<>(topics(one.getString("told"))), one.contains("greetDay") ? one.getLong("greetDay") : Long.MIN_VALUE,
                    one.contains("remindDay") ? one.getLong("remindDay") : Long.MIN_VALUE);
            list.add(c);
        }
        company.restoreBoard(list, tag.contains("day") ? tag.getLong("day") : Long.MIN_VALUE);
    }

    private static CompoundTag perPlayer(java.util.Map<java.util.UUID, long[]> map) {
        CompoundTag tag = new CompoundTag();
        map.forEach((player, values) -> tag.putLongArray(player.toString(), values));
        return tag;
    }

    private static CompoundTag writeTown(com.chicoestudioso.caricraft.core.company.Town town) {
        CompoundTag tag = new CompoundTag();
        if (town.mayor() != null) {
            tag.putUUID("mayor", town.mayor());
        }
        tag.putString("mayorName", town.mayorName());
        tag.putLong("inaugurated", town.inauguratedAt());
        tag.putInt("tax", town.taxRate());
        tag.putLong("treasury", town.treasury());
        tag.putLong("debt", town.debt());
        tag.putLong("payday", town.payday());
        tag.putInt("beds", town.beds());
        tag.putLong("salesDay", town.salesDay());
        tag.putLong("sales", town.salesToday());
        tag.putLong("totalTaxes", town.totalTaxes());
        net.minecraft.nbt.ListTag log = new net.minecraft.nbt.ListTag();
        for (com.chicoestudioso.caricraft.core.company.Town.DayLog day : town.log()) {
            log.add(new net.minecraft.nbt.LongArrayTag(new long[]{day.day(), day.wages(), day.taxes(), day.sales(), day.repaid()}));
        }
        tag.put("log", log);
        tag.put("defense", writeDefense(town.defense));
        tag.put("market", writeMarket(town.market));
        CompoundTag pending = new CompoundTag();
        town.pendingMarket.forEach(pending::putLong);
        tag.put("pendingMarket", pending);
        tag.putLongArray("offline", new long[]{town.offlineDay, town.offlineCommunal, town.offlineMarket});
        return tag;
    }

    private static CompoundTag writeWork(com.chicoestudioso.caricraft.core.company.WorkRecord work) {
        CompoundTag tag = new CompoundTag();
        tag.putString("job", work.job());
        tag.putLong("observed", work.observedMs());
        CompoundTag produced = new CompoundTag();
        work.produced().forEach(produced::putDouble);
        tag.put("produced", produced);
        tag.putDouble("units", work.units());
        tag.putBoolean("could", work.couldWork());
        CompoundTag pending = new CompoundTag();
        work.pending().forEach(pending::putDouble);
        tag.put("pending", pending);
        tag.putDouble("pendingUnits", work.pendingUnits());
        tag.putLong("active", work.lastActive());
        tag.putLong("accrual", work.lastAccrual());
        return tag;
    }

    private static void readWork(CompoundTag tag, com.chicoestudioso.caricraft.core.company.WorkRecord work) {
        java.util.Map<String, Double> produced = new java.util.TreeMap<>();
        CompoundTag p = tag.getCompound("produced");
        for (String key : p.getAllKeys()) {
            produced.put(key, p.getDouble(key));
        }
        java.util.Map<String, Double> pending = new java.util.TreeMap<>();
        CompoundTag q = tag.getCompound("pending");
        for (String key : q.getAllKeys()) {
            pending.put(key, q.getDouble(key));
        }
        work.restore(tag.getString("job"), tag.getLong("observed"), produced, tag.getDouble("units"), tag.getBoolean("could"), pending,
                tag.getDouble("pendingUnits"), tag.getLong("active"), tag.getLong("accrual"));
    }

    private static CompoundTag writeMarket(com.chicoestudioso.caricraft.core.company.TownMarket m) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("goodsDay", m.goodsDay());
        CompoundTag bought = new CompoundTag();
        m.goodsBought().forEach(bought::putInt);
        tag.put("bought", bought);
        tag.putLong("buyerDay", m.buyerDay());
        tag.putLong("buyerSold", m.buyerSold());
        tag.putLong("withdrawDay", m.withdrawDay());
        tag.putLong("withdrawn", m.withdrawn());
        tag.putLong("blackUntil", m.blackUntil());
        tag.putBoolean("blackFlawless", m.blackFlawless());
        net.minecraft.nbt.ListTag black = new net.minecraft.nbt.ListTag();
        for (com.chicoestudioso.caricraft.core.company.TownMarket.BlackOffer o : m.black()) {
            CompoundTag one = new CompoundTag();
            one.putString("kind", o.kind());
            one.putString("item", o.item());
            one.putInt("count", o.count());
            one.putLong("price", o.price());
            one.putString("extra", o.extra());
            one.putBoolean("sold", o.sold());
            black.add(one);
        }
        tag.put("black", black);
        tag.putLong("foreignDay", m.foreignDay());
        tag.putLong("foreignSold", m.foreignSold());
        return tag;
    }

    private static void readMarket(CompoundTag tag, com.chicoestudioso.caricraft.core.company.TownMarket m) {
        java.util.Map<String, Integer> bought = new java.util.HashMap<>();
        CompoundTag b = tag.getCompound("bought");
        for (String key : b.getAllKeys()) {
            bought.put(key, b.getInt(key));
        }
        java.util.List<com.chicoestudioso.caricraft.core.company.TownMarket.BlackOffer> black = new java.util.ArrayList<>();
        net.minecraft.nbt.ListTag list = tag.getList("black", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            black.add(new com.chicoestudioso.caricraft.core.company.TownMarket.BlackOffer(one.getString("kind"), one.getString("item"),
                    one.getInt("count"), one.getLong("price"), one.getString("extra"), one.getBoolean("sold")));
        }
        m.restore(tag.contains("goodsDay") ? tag.getLong("goodsDay") : Long.MIN_VALUE, bought,
                tag.contains("buyerDay") ? tag.getLong("buyerDay") : Long.MIN_VALUE, tag.getLong("buyerSold"),
                tag.contains("withdrawDay") ? tag.getLong("withdrawDay") : Long.MIN_VALUE, tag.getLong("withdrawn"),
                tag.getLong("blackUntil"), tag.getBoolean("blackFlawless"), black);
        m.restoreForeign(tag.contains("foreignDay") ? tag.getLong("foreignDay") : Long.MIN_VALUE, tag.getLong("foreignSold"));
    }

    private static CompoundTag writeDefense(com.chicoestudioso.caricraft.core.company.TownDefense d) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("nights", d.challengeNights);
        tag.putBoolean("raidNext", d.raidNext);
        tag.putLong("raidDay", d.raidDay);
        tag.putBoolean("engaged", d.raidEngaged);
        tag.putInt("alive", d.raidAlive);
        tag.putInt("deaths", d.raidDeaths);
        tag.putInt("waves", d.raidWaves);
        tag.putLong("lastRaid", d.lastRaidDay);
        tag.putBoolean("lastWon", d.lastRaidWon);
        tag.putBoolean("lastFlawless", d.lastRaidFlawless);
        net.minecraft.nbt.ListTag buildings = new net.minecraft.nbt.ListTag();
        for (com.chicoestudioso.caricraft.core.company.Building b : d.buildings) {
            CompoundTag one = new CompoundTag();
            one.putString("type", b.type());
            one.putString("dim", b.dimension());
            one.putIntArray("pos", new int[]{b.x(), b.y(), b.z()});
            one.putBoolean("ok", b.ok());
            one.putInt("size", b.size());
            one.putInt("capacity", b.capacity());
            one.putInt("reach", b.reach());
            buildings.add(one);
        }
        tag.put("buildings", buildings);
        return tag;
    }

    private static void readDefense(CompoundTag tag, com.chicoestudioso.caricraft.core.company.TownDefense d) {
        d.challengeNights = tag.getInt("nights");
        d.raidNext = tag.getBoolean("raidNext");
        d.raidDay = tag.contains("raidDay") ? tag.getLong("raidDay") : -1;
        d.raidEngaged = tag.getBoolean("engaged");
        d.raidAlive = tag.getInt("alive");
        d.raidDeaths = tag.getInt("deaths");
        d.raidWaves = tag.getInt("waves");
        d.lastRaidDay = tag.contains("lastRaid") ? tag.getLong("lastRaid") : -1;
        d.lastRaidWon = tag.getBoolean("lastWon");
        d.lastRaidFlawless = tag.getBoolean("lastFlawless");
        d.buildings.clear();
        net.minecraft.nbt.ListTag buildings = tag.getList("buildings", Tag.TAG_COMPOUND);
        for (int i = 0; i < buildings.size(); i++) {
            CompoundTag one = buildings.getCompound(i);
            int[] pos = one.getIntArray("pos");
            if (pos.length == 3) {
                d.buildings.add(new com.chicoestudioso.caricraft.core.company.Building(one.getString("type"), one.getString("dim"),
                        pos[0], pos[1], pos[2], one.getBoolean("ok"), one.contains("size") ? one.getInt("size") : 1, one.getInt("capacity"),
                        one.contains("reach") ? one.getInt("reach") : com.chicoestudioso.caricraft.core.company.BuildingPlan.WHOLE));
            }
        }
    }

    private static void readTown(CompoundTag tag, com.chicoestudioso.caricraft.core.company.Town town) {
        java.util.List<com.chicoestudioso.caricraft.core.company.Town.DayLog> log = new java.util.ArrayList<>();
        net.minecraft.nbt.ListTag list = tag.getList("log", Tag.TAG_LONG_ARRAY);
        for (int i = 0; i < list.size(); i++) {
            long[] v = list.getLongArray(i);
            if (v.length == 5) {
                log.add(new com.chicoestudioso.caricraft.core.company.Town.DayLog(v[0], v[1], v[2], v[3], v[4]));
            }
        }
        town.restore(tag.hasUUID("mayor") ? tag.getUUID("mayor") : null, tag.getString("mayorName"), tag.getLong("inaugurated"),
                tag.getInt("tax"), tag.getLong("treasury"), tag.getLong("debt"), tag.contains("payday") ? tag.getLong("payday") : Long.MIN_VALUE,
                tag.getInt("beds"), tag.contains("salesDay") ? tag.getLong("salesDay") : Long.MIN_VALUE, tag.getLong("sales"),
                tag.getLong("totalTaxes"), log);
        readDefense(tag.getCompound("defense"), town.defense);
        if (tag.contains("market", Tag.TAG_COMPOUND)) {
            readMarket(tag.getCompound("market"), town.market);
        }
        town.pendingMarket.clear();
        CompoundTag pending = tag.getCompound("pendingMarket");
        for (String key : pending.getAllKeys()) {
            long n = pending.getLong(key);
            if (n > 0) {
                town.pendingMarket.put(key, n);
            }
        }
        long[] offline = tag.getLongArray("offline");
        if (offline.length == 3) {
            town.offlineDay = offline[0];
            town.offlineCommunal = offline[1];
            town.offlineMarket = offline[2];
        }
    }

    private static CompoundTag writeChat(com.chicoestudioso.caricraft.core.company.ChatLog chat) {
        CompoundTag tag = new CompoundTag();
        CompoundTag threads = new CompoundTag();
        chat.threads().forEach((id, messages) -> {
            net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
            for (com.chicoestudioso.caricraft.core.company.ChatLog.Message m : messages) {
                CompoundTag one = new CompoundTag();
                one.putLong("id", m.id());
                one.putString("from", m.from());
                one.putString("fromName", m.fromName());
                one.putBoolean("npc", m.npc());
                one.putString("text", m.text());
                one.put("args", strings(m.args()));
                one.putLong("time", m.time());
                list.add(one);
            }
            threads.put(id, list);
        });
        tag.put("threads", threads);
        CompoundTag read = new CompoundTag();
        chat.read().forEach((player, map) -> {
            CompoundTag one = new CompoundTag();
            map.forEach(one::putLong);
            read.put(player.toString(), one);
        });
        tag.put("read", read);
        tag.putLong("next", chat.nextId());
        return tag;
    }

    private static void readChat(CompoundTag tag, com.chicoestudioso.caricraft.core.company.ChatLog chat) {
        java.util.Map<String, java.util.List<com.chicoestudioso.caricraft.core.company.ChatLog.Message>> threads = new java.util.LinkedHashMap<>();
        CompoundTag t = tag.getCompound("threads");
        for (String id : t.getAllKeys()) {
            java.util.List<com.chicoestudioso.caricraft.core.company.ChatLog.Message> messages = new java.util.ArrayList<>();
            net.minecraft.nbt.ListTag list = t.getList(id, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag one = list.getCompound(i);
                messages.add(new com.chicoestudioso.caricraft.core.company.ChatLog.Message(one.getLong("id"), one.getString("from"), one.getString("fromName"), one.getBoolean("npc"),
                        one.getString("text"), readStrings(one.getList("args", Tag.TAG_STRING)), one.getLong("time")));
            }
            threads.put(id, messages);
        }
        java.util.Map<java.util.UUID, java.util.Map<String, Long>> read = new java.util.HashMap<>();
        CompoundTag r = tag.getCompound("read");
        for (String key : r.getAllKeys()) {
            try {
                java.util.Map<String, Long> map = new java.util.HashMap<>();
                CompoundTag one = r.getCompound(key);
                for (String thread : one.getAllKeys()) {
                    map.put(thread, one.getLong(thread));
                }
                read.put(java.util.UUID.fromString(key), map);
            } catch (IllegalArgumentException ignored) {
                // clave rota: se ignora
            }
        }
        chat.restore(threads, read, tag.getLong("next"));
    }

    private static void readCompany(CompoundTag tag, com.chicoestudioso.caricraft.core.company.CompanyState company) {
        com.chicoestudioso.caricraft.core.company.Village village = null;
        if (tag.contains("village", Tag.TAG_COMPOUND)) {
            CompoundTag v = tag.getCompound("village");
            village = new com.chicoestudioso.caricraft.core.company.Village(v.getString("name"), v.getString("dim"), v.getInt("x"),
                    v.getInt("y"), v.getInt("z"), v.getInt("r"), v.getInt("cx"), v.getInt("cy"), v.getInt("cz"), v.getLong("t"));
        }
        java.util.List<com.chicoestudioso.caricraft.core.company.Companion> companions = new java.util.ArrayList<>();
        net.minecraft.nbt.ListTag list = tag.getList("companions", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            if (!one.hasUUID("id")) {
                continue;
            }
            com.chicoestudioso.caricraft.core.company.Companion c = new com.chicoestudioso.caricraft.core.company.Companion(
                    one.getUUID("id"), one.getString("name"), one.getBoolean("female"), one.getLong("seed"));
            c.restore(com.chicoestudioso.caricraft.core.company.Profession.of(one.getString("job")), one.getInt("hearts"),
                    one.hasUUID("follow") ? one.getUUID("follow") : null, one.getLong("recovers"));
            c.seenAt(one.getString("dim"), one.getInt("x"), one.getInt("y"), one.getInt("z"));
            c.setHome(one.getString("home"));
            CompoundTag talk = one.getCompound("talk");
            for (String key : talk.getAllKeys()) {
                try {
                    c.lastTalk().put(java.util.UUID.fromString(key), talk.getLong(key));
                } catch (IllegalArgumentException ignored) {
                    // clave rota: se ignora
                }
            }
            java.util.List<java.util.UUID> parents = new java.util.ArrayList<>();
            java.util.List<String> parentNames = new java.util.ArrayList<>();
            net.minecraft.nbt.ListTag parentList = one.getList("parents", Tag.TAG_COMPOUND);
            for (int p = 0; p < parentList.size(); p++) {
                CompoundTag parent = parentList.getCompound(p);
                if (parent.hasUUID("id")) {
                    parents.add(parent.getUUID("id"));
                    parentNames.add(parent.getString("name"));
                }
            }
            c.restoreLife(one.getInt("mood"), one.getLong("moodAt"), one.hasUUID("spouse") ? one.getUUID("spouse") : null,
                    one.getString("spouseName"), one.getBoolean("born"), one.getBoolean("child"), one.getLong("adultAt"), parents, parentNames,
                    one.getLong("parentSeed"), one.getLong("lastBaby"), one.contains("workDay") ? one.getLong("workDay") : Long.MIN_VALUE,
                    one.getInt("workUnits"), one.getLong("lastWage"));
            net.minecraft.nbt.ListTag memories = one.getList("memories", Tag.TAG_COMPOUND);
            for (int m = 0; m < memories.size(); m++) {
                CompoundTag memory = memories.getCompound(m);
                c.remember(new com.chicoestudioso.caricraft.core.company.Memory(memory.getString("type"), memory.hasUUID("player") ? memory.getUUID("player") : null,
                        memory.getLong("time"), memory.getString("arg")));
            }
            CompoundTag interactions = one.getCompound("interactions");
            for (String key : interactions.getAllKeys()) {
                try {
                    long[] values = interactions.getLongArray(key);
                    if (values.length == 3) {
                        c.interactions().put(java.util.UUID.fromString(key), values);
                    }
                } catch (IllegalArgumentException ignored) {
                    // clave rota: se ignora
                }
            }
            CompoundTag chatHearts = one.getCompound("chatHearts");
            for (String key : chatHearts.getAllKeys()) {
                try {
                    c.chatHearts().put(java.util.UUID.fromString(key), chatHearts.getLong(key));
                } catch (IllegalArgumentException ignored) {
                    // clave rota: se ignora
                }
            }
            if (one.contains("work", Tag.TAG_COMPOUND)) {
                readWork(one.getCompound("work"), c.work());
            }
            companions.add(c);
        }
        company.restore(village, companions);
        if (tag.contains("town", Tag.TAG_COMPOUND)) {
            readTown(tag.getCompound("town"), company.town());
        }
        net.minecraft.nbt.ListTag babies = tag.getList("babies", Tag.TAG_COMPOUND);
        for (int i = 0; i < babies.size(); i++) {
            CompoundTag b = babies.getCompound(i);
            if (!b.hasUUID("id") || !b.hasUUID("a")) {
                continue;
            }
            com.chicoestudioso.caricraft.core.company.Baby baby = new com.chicoestudioso.caricraft.core.company.Baby(b.getUUID("id"), b.getString("name"), b.getBoolean("female"), b.getLong("seed"),
                    b.getUUID("a"), b.getString("aName"), b.hasUUID("b") ? b.getUUID("b") : null, b.hasUUID("b") ? b.getString("bName") : null,
                    b.getLong("parentSeed"), b.getLong("born"));
            company.babies().put(baby.id(), baby);
        }
        if (tag.contains("chat", Tag.TAG_COMPOUND)) {
            readChat(tag.getCompound("chat"), company.chat());
        }
        if (tag.contains("board", Tag.TAG_COMPOUND)) {
            readBoard(tag.getCompound("board"), company);
        }
        if (tag.contains("club", Tag.TAG_COMPOUND)) {
            readClub(tag.getCompound("club"), company.club());
        }
    }
}
