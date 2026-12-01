package com.chicoestudioso.caricraft.core.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.CaricraftState;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Familia de Caricraft & Compañía: casarse con un compañero o con otro jugador (con anillo de boda), divorciarse, tener
 * bebés, dejarlos en el suelo cuando ya pueden y que los niños se hagan mayores. El servidor comprueba el anillo y da
 * los objetos; aquí están las reglas. Ver docs/COMPANY.md.
 */
public final class FamilyService {
    /** Lo que dura una petición de boda o de bebé entre jugadores. */
    public static final long REQUEST_MS = 60_000;

    private final CaricraftConfig config;
    private final CaricraftState state;
    private final List<MarriageRequest> requests = new ArrayList<>();

    public FamilyService(CaricraftConfig config, CaricraftState state) {
        this.config = config;
        this.state = state;
    }

    private CaricraftConfig.CompanyConfig settings() {
        return config.company;
    }

    // ------------------------------------------------------------------ boda con un compañero

    /** Pedir matrimonio a un compañero (el anillo lo comprueba el servidor). */
    public ActionResult proposeNpc(Party party, UUID companionId, PlayerProfile player, long now) {
        Companion c = party.company().get(companionId);
        if (c == null) {
            return ActionResult.fail("company_unknown");
        }
        if (c.child) {
            return ActionResult.fail("company_marry_child", c.name());
        }
        if (player.married()) {
            return ActionResult.fail("company_already_married", player.spouseName());
        }
        if (c.spouse != null) {
            return ActionResult.fail("company_marry_taken", c.name(), c.spouseName);
        }
        if (c.hearts < settings().marryHearts) {
            CompanyService.addHearts(c, -2);
            return ActionResult.fail("company_marry_low", c.name(), settings().marryHearts);
        }
        c.spouse = player.uuid();
        c.spouseName = player.name();
        c.following = null;
        CompanyService.addHearts(c, 10);
        c.addMood(5, now);
        c.remember(new Memory(Memory.MARRIED, player.uuid(), now, ""));
        player.marry(c.id(), c.name(), true, now);
        return ActionResult.ok("company_married", c.name());
    }

    /** Divorcio (de un compañero o de otro jugador). */
    public ActionResult divorce(PlayerProfile player, long now) {
        if (!player.married()) {
            return ActionResult.fail("company_not_married");
        }
        String name = player.spouseName();
        if (player.spouseNpc()) {
            Companion c = findCompanion(player.spouse());
            if (c != null && player.uuid().equals(c.spouse)) {
                c.spouse = null;
                c.spouseName = "";
                CompanyService.addHearts(c, -settings().divorceHearts);
                c.addMood(-5, now);
                c.remember(new Memory(Memory.DIVORCED, player.uuid(), now, ""));
            }
        } else {
            PlayerProfile other = state.profiles().get(player.spouse());
            if (other != null && player.uuid().equals(other.spouse())) {
                other.divorce();
            }
        }
        player.divorce();
        return ActionResult.ok("company_divorced", name);
    }

    private Companion findCompanion(UUID id) {
        for (Party party : state.parties().values()) {
            Companion c = party.company().get(id);
            if (c != null) {
                return c;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ boda entre jugadores (/marry)

    public List<MarriageRequest> requests() {
        return requests;
    }

    private void expire(long now) {
        requests.removeIf(r -> now - r.createdAt() > REQUEST_MS);
    }

    /** Petición pendiente para ese jugador, o {@code null}. */
    public MarriageRequest pendingFor(UUID player, long now) {
        expire(now);
        for (int i = requests.size() - 1; i >= 0; i--) {
            if (requests.get(i).to().equals(player)) {
                return requests.get(i);
            }
        }
        return null;
    }

    /** Pedir matrimonio a otro jugador (el anillo lo comprueba el servidor al aceptar). */
    public ActionResult requestMarriage(PlayerProfile from, PlayerProfile to, long now) {
        expire(now);
        if (from.uuid().equals(to.uuid())) {
            return ActionResult.fail("marry_self");
        }
        if (from.married()) {
            return ActionResult.fail("company_already_married", from.spouseName());
        }
        if (to.married()) {
            return ActionResult.fail("marry_other_married", to.name());
        }
        requests.removeIf(r -> r.from().equals(from.uuid()));
        requests.add(new MarriageRequest(from.uuid(), from.name(), to.uuid(), to.name(), MarriageRequest.MARRY, now));
        return ActionResult.ok("marry_sent", to.name());
    }

    /** Pedir a la pareja (jugador) tener un bebé. */
    public ActionResult requestBaby(PlayerProfile from, long now) {
        expire(now);
        if (!from.married()) {
            return ActionResult.fail("company_not_married");
        }
        if (from.spouseNpc()) {
            return ActionResult.fail("baby_npc_in_person", from.spouseName());
        }
        PlayerProfile to = state.profiles().get(from.spouse());
        if (to == null) {
            return ActionResult.fail("company_not_married");
        }
        ActionResult check = canHaveBaby(state.partyOf(from.uuid()), from.lastBabyAt(), now);
        if (check != null) {
            return check;
        }
        requests.removeIf(r -> r.from().equals(from.uuid()));
        requests.add(new MarriageRequest(from.uuid(), from.name(), to.uuid(), to.name(), MarriageRequest.BABY, now));
        return ActionResult.ok("baby_sent", to.name());
    }

    public ActionResult decline(PlayerProfile to, long now) {
        MarriageRequest request = pendingFor(to.uuid(), now);
        if (request == null) {
            return ActionResult.fail("marry_nothing");
        }
        requests.remove(request);
        return ActionResult.ok("marry_declined", request.fromName());
    }

    /**
     * Acepta la última petición recibida. Una boda casa a los dos; un bebé lo crea (en el dúo de quien lo pidió) y lo
     * deja en {@code baby[0]} para que el servidor dé el objeto.
     */
    public ActionResult accept(PlayerProfile to, long now, Random random, MarriageRequest[] accepted, Baby[] baby) {
        MarriageRequest request = pendingFor(to.uuid(), now);
        if (request == null) {
            return ActionResult.fail("marry_nothing");
        }
        PlayerProfile from = state.profiles().get(request.from());
        if (from == null) {
            requests.remove(request);
            return ActionResult.fail("marry_nothing");
        }
        if (MarriageRequest.MARRY.equals(request.kind())) {
            if (from.married() || to.married()) {
                requests.remove(request);
                return ActionResult.fail("marry_other_married", from.married() ? from.name() : to.name());
            }
            requests.remove(request);
            from.marry(to.uuid(), to.name(), false, now);
            to.marry(from.uuid(), from.name(), false, now);
            accepted[0] = request;
            return ActionResult.ok("marry_done", from.name(), to.name());
        }
        // Bebé
        if (!to.uuid().equals(from.spouse())) {
            requests.remove(request);
            return ActionResult.fail("company_not_married");
        }
        Party party = state.partyOf(from.uuid());
        ActionResult check = canHaveBaby(party, Math.max(from.lastBabyAt(), to.lastBabyAt()), now);
        if (check != null) {
            requests.remove(request);
            return check;
        }
        requests.remove(request);
        baby[0] = newBaby(party, from.uuid(), from.name(), to.uuid(), to.name(), 0, random, now);
        from.setLastBabyAt(now);
        to.setLastBabyAt(now);
        accepted[0] = request;
        return ActionResult.ok("baby_born", baby[0].name());
    }

    // ------------------------------------------------------------------ bebés

    /** {@code null} si se puede tener un bebé; si no, el motivo. */
    private ActionResult canHaveBaby(Party party, long lastBabyAt, long now) {
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        if (party.company().family() >= settings().maxChildren) {
            return ActionResult.fail("baby_family_full", settings().maxChildren);
        }
        long wait = lastBabyAt + settings().babyCooldownMinutes * 60_000L - now;
        if (lastBabyAt > 0 && wait > 0) {
            return ActionResult.fail("baby_wait", (wait + 59_999) / 60_000);
        }
        return null;
    }

    /** Bebé con la pareja compañera (en persona). */
    public ActionResult babyWithNpc(Party party, UUID companionId, PlayerProfile player, long now, Random random, Baby[] baby) {
        Companion c = party.company().get(companionId);
        if (c == null) {
            return ActionResult.fail("company_unknown");
        }
        if (!player.uuid().equals(c.spouse)) {
            return ActionResult.fail("baby_not_spouse", c.name());
        }
        ActionResult check = canHaveBaby(party, Math.max(c.lastBabyAt, player.lastBabyAt()), now);
        if (check != null) {
            return check;
        }
        baby[0] = newBaby(party, player.uuid(), player.name(), c.id(), c.name(), c.skinSeed(), random, now);
        c.lastBabyAt = now;
        player.setLastBabyAt(now);
        c.addMood(5, now);
        c.remember(new Memory(Memory.BABY, player.uuid(), now, baby[0].name()));
        return ActionResult.ok("baby_born", baby[0].name());
    }

    private Baby newBaby(Party party, UUID parentA, String nameA, UUID parentB, String nameB, long parentSeed, Random random, long now) {
        boolean female = random.nextBoolean();
        List<String> names = female ? CompanyService.FEMALE_NAMES : CompanyService.MALE_NAMES;
        String name = names.get(random.nextInt(names.size()));
        for (int i = 0; i < names.size() && taken(party, name, nameA, nameB); i++) {
            name = names.get((names.indexOf(name) + 1) % names.size());
        }
        Baby baby = new Baby(new UUID(random.nextLong(), random.nextLong()), name, female, random.nextLong(), parentA, nameA, parentB, nameB,
                parentSeed, now);
        party.company().babies.put(baby.id(), baby);
        return baby;
    }

    private static boolean taken(Party party, String name, String nameA, String nameB) {
        return name.equals(nameA) || name.equals(nameB) || party.company().companions.stream().anyMatch(c -> c.name().equals(name))
                || party.company().babies.values().stream().anyMatch(b -> b.name().equals(name));
    }

    /** Minutos que faltan para poder dejarlo en el suelo (0 = ya puede). */
    public long minutesLeft(Baby baby, long now) {
        long left = baby.readyAt(settings().babyGrowMinutes * 60_000L) - now;
        return left <= 0 ? 0 : (left + 59_999) / 60_000;
    }

    /**
     * Deja al bebé en el suelo: pasa a ser un niño de la aldea (sale en {@code child[0]}). Un bebé ya usado o que no es
     * del dúo no vale (así no se puede duplicar).
     */
    public ActionResult placeBaby(Party party, UUID babyId, long now, Companion[] child) {
        Baby baby = party == null ? null : party.company().babies.get(babyId);
        if (baby == null) {
            return ActionResult.fail("baby_unknown");
        }
        long left = minutesLeft(baby, now);
        if (left > 0) {
            return ActionResult.fail("baby_small", baby.name(), left);
        }
        party.company().babies.remove(babyId);
        Companion c = new Companion(baby.id(), baby.name(), baby.female(), baby.seed());
        c.born = true;
        c.child = true;
        c.adultAt = now + settings().childGrowMinutes * 60_000L;
        c.hearts = 60;
        c.parentSeed = baby.parentSeed();
        c.parents.add(baby.parentA());
        c.parentNames.add(baby.parentAName());
        if (baby.parentB() != null) {
            c.parents.add(baby.parentB());
            c.parentNames.add(baby.parentBName());
        }
        party.company().companions.add(c);
        child[0] = c;
        return ActionResult.ok("baby_placed", baby.name());
    }

    /** Administración: los bebés pasan a poder dejarse en el suelo y los niños, a hacerse mayores ya. */
    public void hurry(Party party, long now) {
        long grow = settings().babyGrowMinutes * 60_000L;
        party.company().babies.replaceAll((id, b) -> new Baby(b.id(), b.name(), b.female(), b.seed(), b.parentA(), b.parentAName(), b.parentB(),
                b.parentBName(), b.parentSeed(), Math.min(b.bornAt(), now - grow)));
        for (Companion c : party.company().companions) {
            if (c.child) {
                c.adultAt = Math.min(c.adultAt, now);
            }
        }
    }

    /** Los niños que ya tienen edad se hacen mayores. Devuelve quiénes. */
    public List<Companion> growUp(Party party, long now) {
        List<Companion> grown = new ArrayList<>();
        for (Companion c : party.company().companions) {
            if (c.child && c.adultAt <= now) {
                c.child = false;
                grown.add(c);
            }
        }
        return grown;
    }
}
