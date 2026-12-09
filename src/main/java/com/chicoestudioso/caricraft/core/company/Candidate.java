package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Alguien inscrito en el tablón de «Buscan aldea». Se le convence por CariChat hablándole de lo que le importa: cuando su
 * interés llega a 100, viene a vivir la noche siguiente (sin cama hasta que se le asigne). Su semilla decide su aspecto y
 * su forma de ser, igual que la del compañero en que se convierte.
 */
public final class Candidate {
    public enum State { LOOKING, COMING, GONE }

    public static final int CONVINCED = 100;

    final UUID id;
    final String name;
    final boolean female;
    final long seed;
    final Profession wish;
    final List<RecruitTopic> likes;
    final RecruitTopic dislike;
    long expiresDay;
    int interest;
    State state = State.LOOKING;
    /** Tiempo de juego del mundo (ticks) a partir del que llega: la siguiente puesta de sol tras convencerle. */
    long arriveAt;
    long talkDay = Long.MIN_VALUE;
    int talkToday;
    int hints;
    /** Día de Minecraft en que ya saludó (el saludo suma una vez al día). */
    long greetDay = Long.MIN_VALUE;
    /** Día de Minecraft en que ya le recordaste algo que le importa (suma una vez al día). */
    long remindDay = Long.MIN_VALUE;
    final Set<RecruitTopic> told = EnumSet.noneOf(RecruitTopic.class);

    public Candidate(UUID id, String name, boolean female, long seed, Profession wish, List<RecruitTopic> likes, RecruitTopic dislike,
                     long expiresDay) {
        this.id = id;
        this.name = name;
        this.female = female;
        this.seed = seed;
        this.wish = wish == null ? Profession.NONE : wish;
        this.likes = List.copyOf(likes);
        this.dislike = dislike;
        this.expiresDay = expiresDay;
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public boolean female() {
        return female;
    }

    public long seed() {
        return seed;
    }

    public Personality personality() {
        return Personality.of(seed);
    }

    public Profession wish() {
        return wish;
    }

    public List<RecruitTopic> likes() {
        return likes;
    }

    public RecruitTopic dislike() {
        return dislike;
    }

    public long expiresDay() {
        return expiresDay;
    }

    public int interest() {
        return interest;
    }

    public State state() {
        return state;
    }

    public long arriveAt() {
        return arriveAt;
    }

    public int hints() {
        return hints;
    }

    public Set<RecruitTopic> told() {
        return told;
    }

    public int talkToday(long day) {
        return talkDay == day ? talkToday : 0;
    }

    public long talkDay() {
        return talkDay;
    }

    /** Mensajes contestados el día de Minecraft {@link #talkDay()}. */
    public int talkCount() {
        return talkToday;
    }

    /** Pistas que ya ha dado (lo que le importa, en orden). */
    public List<RecruitTopic> revealed() {
        return new ArrayList<>(likes.subList(0, Math.min(hints, likes.size())));
    }

    public long greetDay() {
        return greetDay;
    }

    public long remindDay() {
        return remindDay;
    }

    /** Solo para cargar desde disco. */
    public void restore(int interest, State state, long arriveAt, long talkDay, int talkToday, int hints, Set<RecruitTopic> told,
                        long greetDay, long remindDay) {
        this.greetDay = greetDay;
        this.remindDay = remindDay;
        this.interest = interest;
        this.state = state;
        this.arriveAt = arriveAt;
        this.talkDay = talkDay;
        this.talkToday = talkToday;
        this.hints = hints;
        this.told.clear();
        this.told.addAll(told);
    }
}
