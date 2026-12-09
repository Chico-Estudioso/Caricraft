package com.chicoestudioso.caricraft.core.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Reclutamiento: los aldeanos no aparecen solos. En el tablón «Buscan aldea» hay gente que busca dónde vivir; se le
 * escribe por CariChat y se le convence hablándole de lo que le importa (palabras clave, sin IA). Si la aldea respalda lo
 * que se le promete (una cama libre, su puesto de trabajo, guardias…), su interés sube; al llegar a 100 se muda la noche
 * siguiente, sin cama hasta que se le asigne una. Ver docs/COMPANY.md.
 */
public final class RecruitService {
    /** Candidatos a la vez en el tablón. */
    public static final int BOARD_SIZE = 3;
    /** Días que siguen en el tablón si nadie les escribe. */
    public static final int STAY_DAYS = 3;
    /** Mensajes que contesta cada candidato por día de Minecraft (no por día real). */
    public static final int TALKS_PER_DAY = 6;
    static final int BACKED = 45;
    static final int NEUTRAL = 8;
    static final int GREET = 5;
    /** Lo que suma, una vez por día de Minecraft, recordarle algo que le importa y la aldea respalda. */
    public static final int REMIND = 10;
    static final int DISLIKE = 15;
    /** Corazones extra con los que llega quien se deja convencer (ya os conoce). */
    public static final int ARRIVAL_HEARTS = 5;
    private static final long DAY_TICKS = 24000L;
    private static final long NIGHTFALL = 13000L;

    private final CaricraftConfig config;
    private final EconomyService economy;

    public RecruitService(CaricraftConfig config, EconomyService economy) {
        this.config = config;
        this.economy = economy;
    }

    /** Con el reclutamiento activado (por defecto), no se contrata pagando: se convence desde el tablón. */
    public boolean enabled() {
        return config.company.enabled && config.company.recruitment;
    }

    /**
     * Lo que la aldea puede respaldar de lo que se le promete a un candidato.
     *
     * @param wishPlace hay una construcción en buen estado para el oficio que busca (o busca cualquiera y hay alguna)
     * @param safe      hay guardias, un cuartel o se ha ganado algún asedio
     * @param rich      la aldea es pueblo o más, o tiene banco
     * @param nature    hay granja, muelle, aserradero o bonguriera
     * @param pokemon   hay guardería, puesto de caza o bonguriera
     */
    public record Facts(boolean freeBed, boolean wishPlace, boolean safe, boolean rich, int adults, boolean nature, boolean pokemon) {
        public boolean backs(RecruitTopic topic) {
            return switch (topic) {
                case HOME -> freeBed;
                case WORK -> wishPlace;
                case SAFETY -> safe;
                case MONEY -> rich;
                case FRIENDS -> adults >= 3;
                case NATURE -> nature;
                case POKEMON -> pokemon;
            };
        }
    }

    /**
     * Respuesta del candidato.
     *
     * @param key   frase ({@code caricraft.recruit.reply.<key>})
     * @param delta lo que ha cambiado su interés
     */
    public record Reply(String key, List<String> args, int delta) {
    }

    public static Candidate find(CompanyState state, UUID id) {
        for (Candidate c : state.candidates) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        return null;
    }

    /** Huecos para gente nueva: el máximo menos los contratados y los que ya vienen de camino. */
    public int room(CompanyState state) {
        long coming = state.candidates.stream().filter(c -> c.state == Candidate.State.COMING).count();
        return (int) Math.max(0, config.company.maxCompanions - state.hired() - coming);
    }

    /**
     * Se van los que llevan demasiado tiempo sin que nadie les convenza (o se ofendieron) y, una vez al día, se apunta gente
     * nueva hasta llenar el tablón (si cabe más gente en la aldea). Devuelve los que se han ido (para borrar sus
     * conversaciones).
     */
    public List<Candidate> refreshBoard(Party party, long day, boolean cobblemon, Random random) {
        CompanyState state = party.company();
        List<Candidate> gone = new ArrayList<>();
        if (!enabled() || state.village == null) {
            return gone;
        }
        state.candidates.removeIf(c -> {
            boolean leave = c.state == Candidate.State.GONE || c.state == Candidate.State.LOOKING && c.expiresDay < day;
            if (leave) {
                gone.add(c);
            }
            return leave;
        });
        if (state.boardDay == day) {
            return gone;
        }
        state.boardDay = day;
        int room = room(state);
        long looking = state.candidates.stream().filter(c -> c.state == Candidate.State.LOOKING).count();
        while (looking < Math.min(BOARD_SIZE, room)) {
            state.candidates.add(generate(state, day, cobblemon, random));
            looking++;
        }
        return gone;
    }

    /** Precio del anuncio en el tablón: el mismo que contratar antes (sube con cada vecino). */
    public long adCost(Party party) {
        return config.company.hireCost + config.company.hireCostStep * party.company().hired();
    }

    /**
     * Pone un anuncio: cambia a quien aún no ha hablado con nadie por gente nueva. Cuesta {@link #adCost}. Devuelve el
     * resultado y, en {@code gone}, los que se han quitado del tablón.
     */
    public ActionResult postAd(Party party, long day, boolean cobblemon, Random random, List<Candidate> gone) {
        CompanyState state = party.company();
        if (!enabled()) {
            return ActionResult.fail("company_closed");
        }
        if (state.village == null) {
            return ActionResult.fail("company_no_village");
        }
        int room = room(state);
        if (room <= 0) {
            return ActionResult.fail("company_full", config.company.maxCompanions);
        }
        List<Candidate> fresh = state.candidates.stream()
                .filter(c -> c.state == Candidate.State.LOOKING && c.talkDay == Long.MIN_VALUE).toList();
        long busy = state.candidates.stream().filter(c -> c.state == Candidate.State.LOOKING).count() - fresh.size();
        if (busy >= Math.min(BOARD_SIZE, room)) {
            return ActionResult.fail("recruit_board_busy");
        }
        long cost = adCost(party);
        EconomyService.Result paid = economy.debit(party.wallet(), cost, "recruit_ad", "");
        if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
        }
        if (paid != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        state.candidates.removeAll(fresh);
        gone.addAll(fresh);
        long looking = busy;
        while (looking < Math.min(BOARD_SIZE, room)) {
            state.candidates.add(generate(state, day, cobblemon, random));
            looking++;
        }
        return ActionResult.ok("recruit_ad_posted", cost);
    }

    Candidate generate(CompanyState state, long day, boolean cobblemon, Random random) {
        boolean female = random.nextBoolean();
        List<String> names = female ? CompanyService.FEMALE_NAMES : CompanyService.MALE_NAMES;
        String name = names.get(random.nextInt(names.size()));
        for (int i = 0; i < names.size() && taken(state, name); i++) {
            name = names.get((names.indexOf(name) + 1) % names.size());
        }
        List<Profession> jobs = new ArrayList<>();
        for (Profession p : Profession.values()) {
            if (p != Profession.BANKER && p != Profession.MERCHANT && (cobblemon || !p.cobblemon())) {
                jobs.add(p);
            }
        }
        Profession wish = jobs.get(random.nextInt(jobs.size()));
        List<RecruitTopic> topics = new ArrayList<>();
        for (RecruitTopic t : RecruitTopic.values()) {
            if (cobblemon || t != RecruitTopic.POKEMON) {
                topics.add(t);
            }
        }
        java.util.Collections.shuffle(topics, random);
        List<RecruitTopic> likes = List.of(topics.get(0), topics.get(1));
        RecruitTopic dislike = null;
        for (int i = 2; i < topics.size(); i++) {
            if (topics.get(i) != RecruitTopic.HOME) {
                dislike = topics.get(i);
                break;
            }
        }
        return new Candidate(new UUID(random.nextLong(), random.nextLong()), name, female, random.nextLong(), wish, likes, dislike,
                day + STAY_DAYS - 1);
    }

    private static boolean taken(CompanyState state, String name) {
        return state.companions.stream().anyMatch(c -> c.name().equals(name)) || state.candidates.stream().anyMatch(c -> c.name.equals(name));
    }

    private static double factor(Personality personality) {
        return switch (personality) {
            case FRIENDLY -> 1.2;
            case FUNNY -> 1.1;
            case SHY -> 0.9;
            case GRUMPY -> 0.85;
            default -> 1.0;
        };
    }

    /**
     * Mensaje del jugador a un candidato. Lo que le importa y la aldea respalda le convence mucho; si le importa pero la
     * aldea no lo tiene, lo dice (para que se arregle); lo que le disgusta resta; un insulto le echa. Sin temas, da una
     * pista de lo que le importa. Repetir lo que ya le contaste no vuelve a sumar lo mismo, pero nunca deja la conversación
     * en un callejón: contesta con lo que aún le falta oír (desvelando lo que le importa) y, una vez por día de Minecraft,
     * recordarle algo que le importa y la aldea respalda suma {@link #REMIND}. Un saludo suma {@link #GREET} una vez por
     * día de Minecraft. Al llegar a 100 viene la noche siguiente ({@code gameTime} y {@code dayTime} del mundo).
     * El límite de {@link #TALKS_PER_DAY} mensajes cuenta por día de Minecraft ({@link #worldDay(long)} de {@code dayTime}):
     * se reinicia cada amanecer, también al dormir. {@code day} (día real) solo marca cuánto sigue en el tablón.
     */
    public Reply pitch(Party party, Candidate c, String text, Facts facts, long day, long gameTime, long dayTime) {
        if (c.state == Candidate.State.COMING) {
            return new Reply("coming", List.of(), 0);
        }
        if (c.state == Candidate.State.GONE) {
            return new Reply("gone", List.of(), 0);
        }
        long talkDay = worldDay(dayTime);
        if (c.talkDay != talkDay) {
            c.talkDay = talkDay;
            c.talkToday = 0;
        }
        if (c.talkToday >= TALKS_PER_DAY) {
            return new Reply("tired", List.of(), 0);
        }
        c.talkToday++;
        ChatIntent intent = ChatIntent.detect(text);
        if (intent == ChatIntent.INSULT) {
            c.state = Candidate.State.GONE;
            int lost = c.interest;
            c.interest = 0;
            return new Reply("insulted", List.of(), -lost);
        }
        Set<RecruitTopic> topics = RecruitTopic.detect(text);
        int delta = 0;
        String key;
        List<String> args = new ArrayList<>();
        if (topics.isEmpty()) {
            boolean friendly = intent == ChatIntent.GREETING || intent == ChatIntent.HOW_ARE_YOU || intent == ChatIntent.THANKS
                    || intent == ChatIntent.COMPLIMENT || intent == ChatIntent.JOKE;
            if (friendly && c.greetDay != talkDay) {
                c.greetDay = talkDay;
                delta = GREET;
                key = "greet";
            } else if (c.hints < c.likes.size()) {
                key = "hint_" + c.likes.get(c.hints).id();
                c.hints++;
            } else {
                key = "listening";
                args.add("caricraft.recruit.topic." + c.likes.get(0).id());
                args.add("caricraft.recruit.topic." + c.likes.get(1).id());
            }
        } else {
            String backed = null;
            String doubt = null;
            String neutral = null;
            boolean again = false;
            boolean cherished = false;
            boolean disliked = topics.contains(c.dislike);
            Set<RecruitTopic> fresh = EnumSet.noneOf(RecruitTopic.class);
            for (RecruitTopic t : topics) {
                if (t == c.dislike) {
                    continue;
                }
                if (c.told.contains(t)) {
                    again = true;
                    cherished |= c.likes.contains(t) && facts.backs(t);
                    continue;
                }
                if (c.likes.contains(t)) {
                    if (facts.backs(t)) {
                        delta += BACKED;
                        backed = backed == null ? t.id() : backed;
                        fresh.add(t);
                    } else {
                        doubt = doubt == null ? t.id() : doubt;
                    }
                } else {
                    delta += NEUTRAL;
                    neutral = neutral == null ? t.id() : neutral;
                    fresh.add(t);
                }
            }
            c.told.addAll(fresh);
            if (delta > 0) {
                delta = (int) Math.round(delta * factor(c.personality()));
            }
            boolean reminded = false;
            if (delta == 0 && cherished && !disliked && doubt == null && c.remindDay != talkDay) {
                c.remindDay = talkDay;
                delta = REMIND;
                reminded = true;
            }
            if (disliked) {
                delta -= DISLIKE;
            }
            if (disliked) {
                key = "dislike_" + c.dislike.id();
            } else if (backed != null) {
                key = "backed_" + backed;
                if (doubt != null) {
                    args.add("caricraft.recruit.topic." + doubt);
                }
            } else if (doubt != null) {
                key = "doubt_" + doubt;
            } else if (neutral != null) {
                RecruitTopic like = nextLike(c, topics);
                key = like == null ? "neutral" : "neutral_like";
                if (like != null) {
                    args.add("caricraft.recruit.topic." + like.id());
                }
            } else {
                key = (reminded ? "remind" : again ? "again" : "neutral") + guidance(c, topics, args);
            }
        }
        int before = c.interest;
        c.interest = Math.max(0, Math.min(Candidate.CONVINCED, c.interest + delta));
        if (c.interest > before) {
            c.expiresDay = Math.max(c.expiresDay, day + 2);
        }
        if (c.interest >= Candidate.CONVINCED) {
            c.state = Candidate.State.COMING;
            c.arriveAt = nextNightfall(gameTime, dayTime);
            return new Reply("convinced", List.of(), c.interest - before);
        }
        return new Reply(key, args, c.interest - before);
    }

    /**
     * Lo que aún le importa y no le has contado (o la aldea aún no respalda), empezando por lo que no ha desvelado; lo
     * desvela para que salga en el tablón. {@code null} si ya le has contado todo lo que le importa.
     */
    private static RecruitTopic nextLike(Candidate c, Set<RecruitTopic> mentioned) {
        RecruitTopic pick = null;
        for (int i = 0; i < c.likes.size(); i++) {
            RecruitTopic like = c.likes.get(i);
            if (c.told.contains(like) || mentioned.contains(like)) {
                continue;
            }
            if (pick == null || i >= c.hints) {
                pick = like;
                if (i >= c.hints) {
                    c.hints = i + 1;
                    break;
                }
            }
        }
        return pick;
    }

    /**
     * Qué contestar cuando solo le repites lo que ya sabe: el sufijo de la frase ({@code _like} con lo que le importa y aún
     * no le has contado, {@code _other} con otro tema que todavía puede sumar, o {@code _done} si ya se lo has contado todo y
     * solo queda recordárselo otro día) y su argumento en {@code args}.
     */
    private static String guidance(Candidate c, Set<RecruitTopic> mentioned, List<String> args) {
        RecruitTopic like = nextLike(c, mentioned);
        if (like != null) {
            args.add("caricraft.recruit.topic." + like.id());
            return "_like";
        }
        boolean pokemon = c.likes.contains(RecruitTopic.POKEMON) || c.dislike == RecruitTopic.POKEMON;
        for (RecruitTopic t : RecruitTopic.values()) {
            if (t != c.dislike && !c.told.contains(t) && !mentioned.contains(t) && (pokemon || t != RecruitTopic.POKEMON)) {
                args.add("caricraft.recruit.topic." + t.id());
                return "_other";
            }
        }
        return "_done";
    }

    /** Día de Minecraft para el límite de mensajes: cambia con cada amanecer, como lo ve el jugador (dormir lo adelanta). */
    public static long worldDay(long dayTime) {
        return Math.floorDiv(dayTime, DAY_TICKS);
    }

    /** Tiempo de juego de la siguiente puesta de sol (las 13000 del día; si ya es de noche, la de mañana). */
    public static long nextNightfall(long gameTime, long dayTime) {
        long time = Math.floorMod(dayTime, DAY_TICKS);
        return time < NIGHTFALL ? gameTime + (NIGHTFALL - time) : gameTime + (DAY_TICKS - time) + NIGHTFALL;
    }

    /** Si ya es hora de que llegue (y sigue habiendo sitio). */
    public boolean due(Candidate c, long gameTime) {
        return c.state == Candidate.State.COMING && gameTime >= c.arriveAt;
    }

    /** Llega a la aldea: pasa a ser un compañero (con su mismo aspecto y forma de ser), sin oficio y sin cama. */
    public Companion arrive(Party party, Candidate c) {
        CompanyState state = party.company();
        state.candidates.remove(c);
        Companion companion = new Companion(c.id, c.name, c.female, c.seed);
        companion.hearts = config.company.startHearts + ARRIVAL_HEARTS;
        state.companions.add(companion);
        return companion;
    }
}
