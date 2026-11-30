package com.chicoestudioso.caricraft.core.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Caricraft & Compañía: la aldea del dúo y sus compañeros. Aquí están las reglas (cuánto cuesta contratar, cuántos
 * caben, cuándo se puede asignar un oficio, cuántos corazones dan hablar y regalar). El servidor crea y mueve las
 * entidades. Ver docs/COMPANY.md.
 */
public final class CompanyService {
    /** Corazones: de -50 (enfadado) a 100 (gran amigo). */
    public static final int MIN_HEARTS = -50;
    public static final int MAX_HEARTS = 100;

    static final List<String> FEMALE_NAMES = List.of("Lucía", "Martina", "Sofía", "Julia", "Paula", "Valeria", "Alba", "Carla", "Noa",
            "Emma", "Daniela", "Olivia", "Vega", "Irene", "Elena", "Carmen", "Nerea", "Lola", "Aitana", "Inés", "Marta", "Claudia",
            "Abril", "Candela", "Rocío", "Celia", "Ainhoa", "Leire", "Maite", "Jimena");
    static final List<String> MALE_NAMES = List.of("Hugo", "Mateo", "Martín", "Lucas", "Leo", "Daniel", "Pablo", "Álvaro", "Manuel",
            "Adrián", "Mario", "Diego", "Bruno", "Marcos", "Iker", "Javier", "Sergio", "Rubén", "Gonzalo", "Andrés", "Íñigo", "Unai",
            "Thiago", "Nicolás", "Rodrigo", "Gael", "Óscar", "Raúl", "Víctor", "Joel");

    private final CaricraftConfig config;
    private final EconomyService economy;

    public CompanyService(CaricraftConfig config, EconomyService economy) {
        this.config = config;
        this.economy = economy;
    }

    public boolean enabled() {
        return config.company.enabled;
    }

    public CaricraftConfig.CompanyConfig settings() {
        return config.company;
    }

    // ------------------------------------------------------------------ aldea

    /** Funda la aldea del dúo (o la cambia de sitio: el cofre se olvida). */
    public ActionResult foundVillage(Party party, String name, String dimension, int x, int y, int z, long now) {
        if (!enabled()) {
            return ActionResult.fail("company_closed");
        }
        CompanyState state = party.company();
        String clean = name == null || name.isBlank() ? "Aldea" : name.strip();
        if (clean.length() > 32) {
            clean = clean.substring(0, 32);
        }
        boolean moved = state.village != null;
        state.village = moved
                ? new Village(state.village.name(), dimension, x, y, z, config.company.villageRadius, Village.NO_CHEST, Village.NO_CHEST,
                Village.NO_CHEST, state.village.foundedAt())
                : new Village(clean, dimension, x, y, z, config.company.villageRadius, Village.NO_CHEST, Village.NO_CHEST, Village.NO_CHEST, now);
        return ActionResult.ok(moved ? "company_village_moved" : "company_village_founded", state.village.name());
    }

    /** Elige el cofre de la aldea (tiene que estar dentro). */
    public ActionResult setChest(Party party, String dimension, int x, int y, int z) {
        Village village = party.company().village;
        if (village == null) {
            return ActionResult.fail("company_no_village");
        }
        if (!village.contains(dimension, x + 0.5, z + 0.5)) {
            return ActionResult.fail("company_chest_outside", village.radius());
        }
        party.company().village = village.withChest(x, y, z);
        return ActionResult.ok("company_chest_set");
    }

    // ------------------------------------------------------------------ compañeros

    /** Precio de contratar al siguiente compañero: cada uno cuesta un poco más que el anterior. */
    public long hireCost(Party party) {
        return config.company.hireCost + (long) config.company.hireCostStep * party.company().companions.size();
    }

    /**
     * Contrata a un compañero nuevo: cobra al dúo y le da un nombre y un aspecto al azar. El servidor lo hace aparecer
     * junto a quien lo contrata. Devuelve el compañero, o {@code null} con el motivo en {@code result}.
     */
    public Companion hire(Party party, Random random, ActionResult[] result) {
        if (!enabled()) {
            result[0] = ActionResult.fail("company_closed");
            return null;
        }
        CompanyState state = party.company();
        if (state.village == null) {
            result[0] = ActionResult.fail("company_no_village");
            return null;
        }
        if (state.companions.size() >= config.company.maxCompanions) {
            result[0] = ActionResult.fail("company_full", config.company.maxCompanions);
            return null;
        }
        long cost = hireCost(party);
        EconomyService.Result paid = economy.debit(party.wallet(), cost, "company_hire", "");
        if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
            result[0] = ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
            return null;
        }
        if (paid != EconomyService.Result.OK) {
            result[0] = ActionResult.fail("invalid_amount");
            return null;
        }
        boolean female = random.nextBoolean();
        List<String> names = female ? FEMALE_NAMES : MALE_NAMES;
        String name = names.get(random.nextInt(names.size()));
        // Sin nombres repetidos en el mismo dúo mientras queden libres.
        for (int i = 0; i < names.size() && taken(state, name); i++) {
            name = names.get((names.indexOf(name) + 1) % names.size());
        }
        Companion companion = new Companion(new UUID(random.nextLong(), random.nextLong()), name, female, random.nextLong());
        companion.hearts = config.company.startHearts;
        state.companions.add(companion);
        result[0] = ActionResult.ok("company_hired", name, cost);
        return companion;
    }

    private static boolean taken(CompanyState state, String name) {
        return state.companions.stream().anyMatch(c -> c.name().equals(name));
    }

    public ActionResult dismiss(Party party, UUID id) {
        Companion companion = party.company().get(id);
        if (companion == null) {
            return ActionResult.fail("company_unknown");
        }
        party.company().companions.remove(companion);
        return ActionResult.ok("company_dismissed", companion.name());
    }

    /** Asigna un oficio. Hace falta cierta confianza ({@code jobHearts}) salvo para quitarlo. */
    public ActionResult setProfession(Party party, UUID id, Profession profession) {
        Companion companion = party.company().get(id);
        if (companion == null) {
            return ActionResult.fail("company_unknown");
        }
        if (profession != Profession.NONE && companion.hearts < config.company.jobHearts) {
            return ActionResult.fail("company_needs_trust", companion.name(), config.company.jobHearts);
        }
        companion.profession = profession;
        companion.following = null;
        return ActionResult.ok("company_profession", companion.name(), profession.key());
    }

    /** Que te siga (o que vuelva a la aldea si ya te seguía). */
    public ActionResult toggleFollow(Party party, UUID id, UUID player) {
        Companion companion = party.company().get(id);
        if (companion == null) {
            return ActionResult.fail("company_unknown");
        }
        if (player.equals(companion.following)) {
            companion.following = null;
            return ActionResult.ok("company_stay", companion.name());
        }
        companion.following = player;
        return ActionResult.ok("company_follow", companion.name());
    }

    /**
     * Hablar: la primera vez al día de cada jugador da {@code talkHearts}. Devuelve la clave de la frase según la confianza.
     */
    public ActionResult talk(Party party, UUID id, UUID player, long day, Random random) {
        Companion companion = party.company().get(id);
        if (companion == null) {
            return ActionResult.fail("company_unknown");
        }
        Long last = companion.lastTalk.get(player);
        boolean first = last == null || last != day;
        if (first) {
            companion.lastTalk.put(player, day);
            addHearts(companion, config.company.talkHearts);
        }
        String line = "caricraft.company.talk." + band(companion.hearts) + "." + random.nextInt(4);
        return ActionResult.ok(first ? "company_talk_hearts" : "company_talk", companion.name(), line);
    }

    /**
     * Regalo: da entre 1 y {@code giftMaxHearts} corazones según {@code value} (lo que vale el regalo, 1 a 10). Como mucho
     * {@code giftsPerDay} regalos que cuenten por jugador y día.
     */
    public ActionResult gift(Party party, UUID id, UUID player, long day, int value) {
        Companion companion = party.company().get(id);
        if (companion == null) {
            return ActionResult.fail("company_unknown");
        }
        long[] today = companion.gifts.computeIfAbsent(player, p -> new long[]{day, 0});
        if (today[0] != day) {
            today[0] = day;
            today[1] = 0;
        }
        if (today[1] >= config.company.giftsPerDay) {
            return ActionResult.fail("company_gift_enough", companion.name());
        }
        today[1]++;
        int hearts = Math.max(1, Math.min(config.company.giftMaxHearts, value * config.company.giftMaxHearts / 10));
        addHearts(companion, hearts);
        return ActionResult.ok("company_gift", companion.name(), hearts);
    }

    /** Cuando cae herido: pierde corazones y vuelve a la aldea pasado un rato. */
    public void injure(Companion companion, long now) {
        addHearts(companion, -config.company.injuryHearts);
        companion.recoversAt = now + config.company.recoverMinutes * 60_000L;
        companion.following = null;
    }

    public void recovered(Companion companion) {
        companion.recoversAt = 0;
    }

    static void addHearts(Companion companion, int amount) {
        companion.hearts = Math.max(MIN_HEARTS, Math.min(MAX_HEARTS, companion.hearts + amount));
    }

    /** Nivel de confianza para las frases y la app: enfadado, desconocido, conocido, amigo o gran amigo. */
    public static String band(int hearts) {
        if (hearts < 0) {
            return "angry";
        }
        if (hearts < 10) {
            return "stranger";
        }
        if (hearts < 30) {
            return "acquaintance";
        }
        if (hearts < 60) {
            return "friend";
        }
        return "close";
    }
}
