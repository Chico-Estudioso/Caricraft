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
        return config.company.hireCost + config.company.hireCostStep * party.company().hired();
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
        if (state.hired() >= config.company.maxCompanions) {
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
        if (companion.born()) {
            return ActionResult.fail("company_dismiss_family", companion.name());
        }
        if (companion.married()) {
            return ActionResult.fail("company_dismiss_married", companion.name());
        }
        party.company().companions.remove(companion);
        party.company().chat.drop(companion.id().toString());
        return ActionResult.ok("company_dismissed", companion.name());
    }

    /** Asigna un oficio. Hace falta cierta confianza ({@code jobHearts}) salvo para quitarlo. */
    public ActionResult setProfession(Party party, UUID id, Profession profession) {
        Companion companion = party.company().get(id);
        if (companion == null) {
            return ActionResult.fail("company_unknown");
        }
        if (companion.child() && profession != Profession.NONE) {
            return ActionResult.fail("company_child_job", companion.name());
        }
        if (profession != Profession.NONE && companion.hearts < config.company.jobHearts) {
            return ActionResult.fail("company_needs_trust", companion.name(), config.company.jobHearts);
        }
        if (profession.needsTown() && !party.company().town.inaugurated()) {
            return ActionResult.fail("company_needs_town", profession.key());
        }
        if (profession == Profession.BANKER && party.company().companions.stream()
                .anyMatch(other -> other != companion && other.profession == Profession.BANKER)) {
            return ActionResult.fail("company_one_banker");
        }
        if (profession == Profession.CROUPIER && party.company().companions.stream()
                .anyMatch(other -> other != companion && other.profession == Profession.CROUPIER)) {
            return ActionResult.fail("company_one_croupier");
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
        return gift(party, id, player, day, value, 0, "");
    }

    /** Regalo, recordando qué fue y cuándo (para lo que dirá después). */
    public ActionResult gift(Party party, UUID id, UUID player, long day, int value, long now, String item) {
        ActionResult result = giftInner(party, id, player, day, value);
        Companion companion = party.company().get(id);
        if (result.success() && companion != null) {
            companion.remember(new Memory(Memory.GIFT, player, now, item == null ? "" : item));
            companion.addMood(value >= 7 ? 2 : 1, now);
        }
        return result;
    }

    private ActionResult giftInner(Party party, UUID id, UUID player, long day, int value) {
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
        if (companion.recall(Memory.PROMISE, player, Long.MIN_VALUE) != null) {
            // Cumplió lo que prometió por CariChat.
            companion.forget(Memory.PROMISE, player);
            hearts += 3;
            addHearts(companion, hearts);
            return ActionResult.ok("company_gift_promise", companion.name(), hearts);
        }
        addHearts(companion, hearts);
        return ActionResult.ok("company_gift", companion.name(), hearts);
    }

    // ------------------------------------------------------------------ interacciones en persona

    /**
     * Interacción en persona (pantalla de interacción): sale bien o mal según la confianza, el ánimo, su forma de ser y
     * lo que se haya hecho ya hoy. Coquetear y besar a quien está casado con otra persona siempre sale mal, y si quien lo
     * hace tiene pareja compañera, esa pareja se pone celosa.
     *
     * @param spouseCompanion pareja compañera de quien interactúa (para los celos), o {@code null}
     * @return «company_interact_good» o «company_interact_bad» con (nombre, clave de la frase, corazones)
     */
    public ActionResult interact(Party party, UUID id, UUID player, Interaction interaction, UUID spouseCompanion, long now, long day,
                                 Random random) {
        Companion c = party.company().get(id);
        if (c == null) {
            return ActionResult.fail("company_unknown");
        }
        if (interaction == null) {
            return ActionResult.fail("invalid_amount");
        }
        if (c.injured(now)) {
            return ActionResult.fail("company_injured_now", c.name());
        }
        if (interaction.romantic() && c.child) {
            return ActionResult.fail("company_interact_child", c.name());
        }
        long[] today = c.interactions.computeIfAbsent(player, p -> new long[]{day, 0, 0});
        if (today[0] != day) {
            today[0] = day;
            today[1] = 0;
            today[2] = 0;
        }
        today[1]++;
        if (interaction.romantic() && c.spouse != null && !c.spouse.equals(player)) {
            addHearts(c, -8);
            c.addMood(-2, now);
            return ActionResult.ok("company_interact_bad", c.name(), "caricraft.company.say.married_other." + random.nextInt(2), -8);
        }
        boolean spouse = player.equals(c.spouse);
        Memory insult = c.recall(Memory.INSULT, player, now - 2 * DAY_MS);
        double chance = c.hearts < interaction.minHearts() ? 0.05 : interaction.chance() + (c.hearts - interaction.minHearts()) / 200.0;
        chance += c.personality().modifier(interaction) + c.mood(now) * 0.03;
        if (interaction.romantic() && spouse) {
            chance += 0.35;
        }
        if (today[1] > 6) {
            chance -= (today[1] - 6) * 0.08;
        }
        if (insult != null) {
            chance -= 0.2;
        }
        chance = Math.max(0.02, Math.min(0.98, chance));
        boolean good = random.nextDouble() < chance;
        int delta;
        String line;
        if (good) {
            int reward = interaction.reward() + (spouse && interaction.romantic() ? 2 : 0);
            delta = (int) Math.max(0, Math.min(reward, config.company.interactHeartsPerDay - today[2]));
            today[2] += delta;
            addHearts(c, delta);
            c.addMood(interaction.romantic() ? 2 : 1, now);
            line = contextLine(c, player, interaction, spouse, insult, now);
            if (line == null) {
                line = "caricraft.company.say." + interaction.id() + ".ok." + random.nextInt(3);
            }
            if (insult != null) {
                c.forget(Memory.INSULT, player); // lo perdona
            }
            if (interaction.romantic() && spouseCompanion != null && !spouseCompanion.equals(c.id())) {
                Companion jealous = party.company().get(spouseCompanion);
                if (jealous != null) {
                    addHearts(jealous, -4);
                    jealous.addMood(-2, now);
                    jealous.remember(new Memory(Memory.JEALOUS, player, now, c.name()));
                }
            }
        } else {
            delta = interaction.penalty();
            addHearts(c, delta);
            c.addMood(-1, now);
            line = insult != null ? "caricraft.company.say.memory.insult" : "caricraft.company.say." + interaction.id() + ".fail." + random.nextInt(3);
        }
        return ActionResult.ok(good ? "company_interact_good" : "company_interact_bad", c.name(), line, delta);
    }

    static final long DAY_MS = 24 * 60 * 60_000L;

    /** Frase que tira de lo que recuerda (al charlar o saludar), o {@code null} para una normal. */
    private static String contextLine(Companion c, UUID player, Interaction interaction, boolean spouse, Memory insult, long now) {
        if (interaction != Interaction.CHAT && interaction != Interaction.GREET) {
            return null;
        }
        if (spouse && c.recall(Memory.JEALOUS, player, now - DAY_MS) != null) {
            c.forget(Memory.JEALOUS, player);
            return "caricraft.company.say.memory.jealous";
        }
        if (insult != null) {
            return "caricraft.company.say.memory.forgiven";
        }
        if (c.recall(Memory.PROMISE, player, now - DAY_MS) != null) {
            return "caricraft.company.say.memory.promise";
        }
        if (c.recall(Memory.CALLED, player, now - 60 * 60_000L) != null) {
            c.forget(Memory.CALLED, player);
            return "caricraft.company.say.memory.called";
        }
        if (spouse && c.recall(Memory.LOVE, player, now - DAY_MS) != null) {
            c.forget(Memory.LOVE, player);
            return "caricraft.company.say.memory.love";
        }
        if (c.recall(Memory.GIFT, player, now - DAY_MS) != null) {
            c.forget(Memory.GIFT, player);
            return "caricraft.company.say.memory.gift";
        }
        if (c.recall(Memory.PRAISE, player, now - DAY_MS) != null) {
            c.forget(Memory.PRAISE, player);
            return "caricraft.company.say.memory.praise";
        }
        if (spouse) {
            return "caricraft.company.say.spouse." + (int) (Math.abs(now / 1000) % 3);
        }
        return null;
    }

    /** Cuando cae herido: pierde corazones y vuelve a la aldea pasado un rato. */
    public void injure(Companion companion, long now) {
        addHearts(companion, -config.company.injuryHearts);
        companion.addMood(-3, now);
        companion.remember(new Memory(Memory.INJURED, null, now, ""));
        companion.recoversAt = now + config.company.recoverMinutes * 60_000L;
        companion.following = null;
    }

    public void recovered(Companion companion) {
        companion.recoversAt = 0;
    }

    public static void addHearts(Companion companion, int amount) {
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
