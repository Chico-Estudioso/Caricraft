package com.chicoestudioso.caricraft.core.company;

import com.chicoestudioso.caricraft.core.party.Party;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * CariChat: los compañeros contestan a lo que les escribes según de qué va el mensaje ({@link ChatIntent}), su confianza,
 * su ánimo y su forma de ser, con frases propias (sin IA ni servicios externos). Lo que se dice por el chat se recuerda y
 * sale después en persona: una promesa de regalo, un insulto, un «te quiero». También pueden venir si les llamas o volver
 * a la aldea. Ver docs/COMPANY.md.
 */
public final class ChatService {
    /** Variantes de frase por respuesta. */
    static final int VARIANTS = 2;

    /** Lo que hace el compañero además de contestar. */
    public enum Effect { NONE, FOLLOW, HOME }

    /**
     * @param key  clave de la frase
     * @param args datos de la frase (números, nombres o claves)
     */
    public record Reply(String key, List<String> args, Effect effect) {
    }

    /**
     * Dónde está el compañero visto desde quien escribe.
     *
     * @param distance bloques hasta él, o -1 si está en otra dimensión o no se sabe
     */
    public record Where(int distance, boolean followingWriter, boolean inVillage) {
    }

    public static String tone(int hearts) {
        return hearts >= 30 ? "warm" : hearts >= 0 ? "neutral" : "cold";
    }

    /**
     * Respuesta a un mensaje del jugador. Aplica lo que conlleva (corazones, ánimo, recuerdos, seguirle o volver a casa).
     * Hablar por el chat da como mucho un corazón al día por jugador.
     */
    public Reply reply(Companion c, UUID player, ChatIntent intent, Where where, long now, long day, Random random) {
        String tone = tone(c.hearts);
        boolean spouse = player.equals(c.spouse);
        int n = random.nextInt(VARIANTS);
        List<String> args = new ArrayList<>();
        Effect effect = Effect.NONE;
        String variant;
        boolean friendly = false;
        switch (intent) {
            case INSULT -> {
                variant = spouse ? "spouse" : "normal";
                CompanyService.addHearts(c, -3);
                c.addMood(-2, now);
                c.remember(new Memory(Memory.INSULT, player, now, ""));
            }
            case LOVE -> {
                if (spouse) {
                    variant = "spouse";
                    c.addMood(2, now);
                    c.remember(new Memory(Memory.LOVE, player, now, ""));
                    friendly = true;
                } else if (c.spouse != null) {
                    variant = "taken";
                } else if (c.child) {
                    variant = "child";
                } else if (c.hearts >= 60) {
                    variant = "close";
                    c.addMood(1, now);
                    friendly = true;
                } else if (c.hearts >= 30) {
                    variant = "friend";
                } else {
                    variant = "stranger";
                    CompanyService.addHearts(c, -1);
                }
            }
            case THANKS, GREETING, BYE, QUESTION, UNKNOWN -> {
                variant = tone;
                friendly = intent != ChatIntent.UNKNOWN && intent != ChatIntent.QUESTION && c.hearts >= 0;
            }
            case COMPLIMENT -> {
                variant = tone;
                c.addMood(1, now);
                c.remember(new Memory(Memory.PRAISE, player, now, ""));
                friendly = true;
            }
            case PROMISE -> {
                variant = c.hearts >= 0 ? "warm" : "cold";
                if (c.hearts >= 0) {
                    c.remember(new Memory(Memory.PROMISE, player, now, ""));
                }
            }
            case HOW_ARE_YOU -> {
                int mood = c.mood(now);
                variant = c.injured(now) ? "injured" : mood <= -3 ? "bad" : mood >= 3 ? "good" : "ok";
                friendly = true;
            }
            case JOKE -> {
                Personality p = c.personality();
                variant = p == Personality.FUNNY ? "funny" : p == Personality.GRUMPY ? "grumpy" : "normal";
                friendly = p != Personality.GRUMPY;
            }
            case COME -> {
                if (c.injured(now)) {
                    variant = "injured";
                } else if (c.child) {
                    variant = "child";
                } else if (c.hearts < 10) {
                    variant = "no";
                } else {
                    variant = "yes";
                    c.following = player;
                    c.remember(new Memory(Memory.CALLED, player, now, ""));
                    effect = Effect.FOLLOW;
                }
            }
            case GO_HOME -> {
                variant = "yes";
                if (c.following != null) {
                    c.following = null;
                    effect = Effect.HOME;
                }
            }
            case WORK -> {
                if (c.injured(now)) {
                    variant = "injured";
                } else if (c.child) {
                    variant = "child";
                } else if (c.profession == Profession.NONE) {
                    variant = "none";
                } else {
                    variant = "working";
                    args.add(String.valueOf(c.workDay == day ? c.workUnits : 0));
                    args.add(c.profession.key());
                }
            }
            case WHERE -> {
                n = 0;
                if (where.followingWriter()) {
                    variant = "following";
                } else if (where.distance() < 0) {
                    variant = "far";
                } else {
                    variant = where.inVillage() ? "village" : "near";
                    args.add(String.valueOf(where.distance()));
                }
            }
            default -> variant = tone;
        }
        if (friendly) {
            Long last = c.chatHearts.get(player);
            if (last == null || last != day) {
                c.chatHearts.put(player, day);
                CompanyService.addHearts(c, 1);
            }
        }
        return new Reply("caricraft.chat.reply." + intent.id() + "." + variant + "." + n, args, effect);
    }

    /**
     * Quién contesta en el grupo de la aldea: la pareja de quien escribe (si es compañero) y alguien más al azar. Solo
     * mayores que no están heridos.
     */
    public List<Companion> groupResponders(Party party, UUID player, long now, Random random) {
        List<Companion> adults = new ArrayList<>();
        for (Companion c : party.company().companions) {
            if (!c.child && !c.injured(now)) {
                adults.add(c);
            }
        }
        List<Companion> responders = new ArrayList<>();
        for (Companion c : adults) {
            if (player.equals(c.spouse)) {
                responders.add(c);
            }
        }
        adults.removeAll(responders);
        if (!adults.isEmpty()) {
            responders.add(adults.get(random.nextInt(adults.size())));
        }
        return responders.size() > 2 ? responders.subList(0, 2) : responders;
    }

    /** Charlas entre compañeros en el grupo de la aldea. */
    public static final int BANTER_TOPICS = 10;

    /**
     * Una charla corta entre dos compañeros en el grupo: dos mensajes {quién, clave, nombre del otro}. Vacío si no hay dos
     * mayores.
     */
    public List<String[]> banter(Party party, Random random) {
        List<Companion> adults = party.company().companions.stream().filter(c -> !c.child).toList();
        if (adults.size() < 2) {
            return List.of();
        }
        Companion a = adults.get(random.nextInt(adults.size()));
        Companion b;
        do {
            b = adults.get(random.nextInt(adults.size()));
        } while (b == a);
        int topic = random.nextInt(BANTER_TOPICS);
        List<String[]> lines = new ArrayList<>();
        lines.add(new String[]{a.id().toString(), "caricraft.chat.banter." + topic + ".a", b.name()});
        lines.add(new String[]{b.id().toString(), "caricraft.chat.banter." + topic + ".b", a.name()});
        return lines;
    }
}
