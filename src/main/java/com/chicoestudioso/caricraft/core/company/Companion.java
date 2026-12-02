package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lo que el dúo sabe de un compañero aunque su entidad no esté cargada: quién es, su aspecto, su forma de ser, su oficio,
 * los corazones con el dúo, su ánimo, lo que recuerda, su pareja y su familia, y dónde se le vio por última vez. La
 * entidad en el mundo lee de aquí lo que necesita.
 */
public final class Companion {
    /** Recuerdos que se guardan como mucho (los más recientes). */
    public static final int MAX_MEMORIES = 16;
    /** El ánimo vuelve un punto hacia 0 cada media hora. */
    public static final long MOOD_DECAY_MS = 30 * 60_000L;
    public static final int MAX_MOOD = 10;

    private final UUID id;
    private final String name;
    private final boolean female;
    private final long skinSeed;
    Profession profession = Profession.NONE;
    int hearts;
    /** Jugador al que sigue, o {@code null} si se queda en la aldea. */
    UUID following;
    /** Último día en que cada jugador habló con él (un «hablar» que da corazones al día). */
    final Map<UUID, Long> lastTalk = new HashMap<>();
    /** Regalos de hoy por jugador: «día:cuántos». */
    final Map<UUID, long[]> gifts = new HashMap<>();
    /** Interacciones de hoy por jugador: {día, cuántas, corazones ganados}. */
    final Map<UUID, long[]> interactions = new HashMap<>();
    /** Último día en que el chat dio corazones, por jugador. */
    final Map<UUID, Long> chatHearts = new HashMap<>();
    /** Momento (ms) en que vuelve a la aldea si está herido, o 0 si está bien. */
    long recoversAt;
    String lastDimension = "";
    int lastX;
    int lastY;
    int lastZ;
    /** Ánimo de -10 a 10 en el momento {@code moodAt}; con el tiempo vuelve a 0. */
    int mood;
    long moodAt;
    final List<Memory> memories = new ArrayList<>();
    /** Jugador con quien está casado, o {@code null}. */
    UUID spouse;
    String spouseName = "";
    /** Nació en el dúo (no se contrató). */
    boolean born;
    /** Aún es un niño: no trabaja; se hace mayor en {@code adultAt}. */
    boolean child;
    long adultAt;
    /** Padres (jugadores o compañeros) y sus nombres. */
    final List<UUID> parents = new ArrayList<>();
    final List<String> parentNames = new ArrayList<>();
    /** Semilla del padre o madre compañero, para parecerse (0 = ninguno). */
    long parentSeed;
    /** Último bebé con su pareja (ms). */
    long lastBabyAt;
    /** Trabajo hecho el día {@code workDay} (para el sueldo). */
    long workDay = Long.MIN_VALUE;
    int workUnits;
    /** Último sueldo cobrado. */
    long lastWage;
    /** Cama asignada («dimensión|x|y|z» de la cabecera), o "" si no tiene casa. */
    String home = "";
    /** Su ritmo de trabajo, para producir cuando no está cargado. */
    final WorkRecord work = new WorkRecord();

    public WorkRecord work() {
        return work;
    }

    public Companion(UUID id, String name, boolean female, long skinSeed) {
        this.id = id;
        this.name = name;
        this.female = female;
        this.skinSeed = skinSeed;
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

    public long skinSeed() {
        return skinSeed;
    }

    public Personality personality() {
        return Personality.of(skinSeed);
    }

    public Profession profession() {
        return profession;
    }

    public int hearts() {
        return hearts;
    }

    public UUID following() {
        return following;
    }

    public long recoversAt() {
        return recoversAt;
    }

    public boolean injured(long now) {
        return recoversAt > now;
    }

    /** Murió y espera en su lápida a que lo revivan (con un tótem mecanizado II, en el cementerio). */
    public boolean fallen() {
        return recoversAt == Long.MAX_VALUE;
    }

    /** Muere: queda «herido para siempre» hasta que lo revivan, y se apunta dónde. */
    public void fall(String dimension, int x, int y, int z) {
        recoversAt = Long.MAX_VALUE;
        following = null;
        lastDimension = dimension == null ? "" : dimension;
        lastX = x;
        lastY = y;
        lastZ = z;
    }

    /** Vuelve a la vida. */
    public void revive() {
        recoversAt = 0;
    }

    public String home() {
        return home;
    }

    public void setHome(String home) {
        this.home = home == null ? "" : home;
    }

    public String lastDimension() {
        return lastDimension;
    }

    public int lastX() {
        return lastX;
    }

    public int lastY() {
        return lastY;
    }

    public int lastZ() {
        return lastZ;
    }

    public Map<UUID, Long> lastTalk() {
        return lastTalk;
    }

    public Map<UUID, long[]> interactions() {
        return interactions;
    }

    public Map<UUID, Long> chatHearts() {
        return chatHearts;
    }

    public List<Memory> memories() {
        return memories;
    }

    public UUID spouse() {
        return spouse;
    }

    public String spouseName() {
        return spouseName;
    }

    public boolean married() {
        return spouse != null;
    }

    public boolean born() {
        return born;
    }

    public boolean child() {
        return child;
    }

    public long adultAt() {
        return adultAt;
    }

    public List<UUID> parents() {
        return parents;
    }

    public List<String> parentNames() {
        return parentNames;
    }

    public long parentSeed() {
        return parentSeed;
    }

    public long lastBabyAt() {
        return lastBabyAt;
    }

    public long workDay() {
        return workDay;
    }

    public int workUnits() {
        return workUnits;
    }

    public long lastWage() {
        return lastWage;
    }

    /** Ánimo ahora: el guardado, que vuelve hacia 0 un punto cada media hora. */
    public int mood(long now) {
        long steps = moodAt <= 0 || now <= moodAt ? 0 : (now - moodAt) / MOOD_DECAY_MS;
        if (steps >= Math.abs(mood)) {
            return 0;
        }
        return mood > 0 ? (int) (mood - steps) : (int) (mood + steps);
    }

    /** Ánimo guardado (sin la vuelta a 0 con el tiempo) y su momento; para guardar en disco. */
    public int rawMood() {
        return mood;
    }

    public long moodAt() {
        return moodAt;
    }

    /** Sube o baja el ánimo (de -10 a 10). */
    public void addMood(int delta, long now) {
        mood = Math.max(-MAX_MOOD, Math.min(MAX_MOOD, mood(now) + delta));
        moodAt = now;
    }

    /** Guarda un recuerdo (y olvida el más viejo si ya tiene muchos). */
    public void remember(Memory memory) {
        memories.add(memory);
        while (memories.size() > MAX_MEMORIES) {
            memories.remove(0);
        }
    }

    /** El recuerdo más reciente de ese tipo con ese jugador desde {@code since}, o {@code null}. */
    public Memory recall(String type, UUID player, long since) {
        for (int i = memories.size() - 1; i >= 0; i--) {
            Memory memory = memories.get(i);
            if (memory.type().equals(type) && memory.time() >= since && (player == null || player.equals(memory.player()))) {
                return memory;
            }
        }
        return null;
    }

    /** Olvida los recuerdos de ese tipo con ese jugador (una promesa cumplida, por ejemplo). */
    public void forget(String type, UUID player) {
        memories.removeIf(memory -> memory.type().equals(type) && (player == null || player.equals(memory.player())));
    }

    /** Dónde está (lo actualiza la entidad de vez en cuando). */
    public void seenAt(String dimension, int x, int y, int z) {
        this.lastDimension = dimension == null ? "" : dimension;
        this.lastX = x;
        this.lastY = y;
        this.lastZ = z;
    }

    /** Solo para cargar desde disco. */
    public void restore(Profession profession, int hearts, UUID following, long recoversAt) {
        this.profession = profession == null ? Profession.NONE : profession;
        this.hearts = hearts;
        this.following = following;
        this.recoversAt = recoversAt;
    }

    /** Solo para cargar desde disco: ánimo, pareja, familia y trabajo. */
    public void restoreLife(int mood, long moodAt, UUID spouse, String spouseName, boolean born, boolean child, long adultAt,
                            List<UUID> parents, List<String> parentNames, long parentSeed, long lastBabyAt, long workDay, int workUnits,
                            long lastWage) {
        this.mood = mood;
        this.moodAt = moodAt;
        this.spouse = spouse;
        this.spouseName = spouseName == null ? "" : spouseName;
        this.born = born;
        this.child = child;
        this.adultAt = adultAt;
        this.parents.clear();
        this.parents.addAll(parents);
        this.parentNames.clear();
        this.parentNames.addAll(parentNames);
        this.parentSeed = parentSeed;
        this.lastBabyAt = lastBabyAt;
        this.workDay = workDay;
        this.workUnits = workUnits;
        this.lastWage = lastWage;
    }
}
