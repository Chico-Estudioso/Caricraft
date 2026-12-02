package com.chicoestudioso.caricraft.core.challenge;

/** Estado del Desafío Dúo de un grupo. Los "días" son índices de noche (ver {@link ChallengeService}). */
public final class ChallengeState {
    public static final long UNSET = Long.MIN_VALUE;
    public static final long NONE = -1;

    /** Día de la última noche de desafío completada, o {@link #UNSET} si el grupo aún no ha jugado. */
    long lastChallengeDay = UNSET;
    /** Día cuya noche será (o es) de desafío, o {@link #NONE}. */
    long scheduledDay = NONE;
    /** Si el desafío programado lo impuso la regla de "cada N noches" (y no el dúo). */
    boolean forced;
    boolean active;
    int nightsCompleted;
    long totalKills;
    long totalCarins;
    int nightKills;
    long nightCarins;
    /** Experiencia de desafío acumulada: decide el nivel. */
    long xp;
    /** Guardado antes de que existiera la experiencia: su nivel sale de las noches superadas (una sola vez). */
    boolean legacyLevel;
    /** Pases para saltar una noche obligatoria, noches superadas hacia el siguiente y noches saltadas en total. */
    int passes;
    int passProgress;
    int skipped;
    /** Categoría alcanzada (nunca baja). */
    ChallengeTier tier = ChallengeTier.OVERWORLD;
    /** Día en que el grupo empezó a jugar (para los días de gracia), o {@link #UNSET}. */
    long startDay = UNSET;
    /** Último día visto por el servidor (no se guarda: se rellena en la primera actualización). */
    long currentDay = UNSET;
    /** Jefes derrotados, del primero al último. */
    final java.util.List<BossRecord> bosses = new java.util.ArrayList<>();
    /**
     * Ajuste de dificultad que el dúo ha ido pidiendo al valorar las noches (de {@link ChallengeService#MIN_ADJUST} a
     * {@link ChallengeService#MAX_ADJUST}): se suma al nivel con el que salen los mobs.
     */
    int adjust;
    /** Noche que falta por valorar ({@link #NONE} si ninguna). */
    long ratePendingDay = NONE;
    /** Última valoración (muy_facil, facil, normal, dificil, muy_dificil) y quién la dio. */
    String lastRating = "";
    String ratedBy = "";

    public int adjust() {
        return adjust;
    }

    public long ratePendingDay() {
        return ratePendingDay;
    }

    public String lastRating() {
        return lastRating;
    }

    public String ratedBy() {
        return ratedBy;
    }

    /** Solo para cargar desde disco. */
    public void restoreRating(int adjust, long ratePendingDay, String lastRating, String ratedBy) {
        this.adjust = Math.max(ChallengeService.MIN_ADJUST, Math.min(ChallengeService.MAX_ADJUST, adjust));
        this.ratePendingDay = ratePendingDay;
        this.lastRating = lastRating == null ? "" : lastRating;
        this.ratedBy = ratedBy == null ? "" : ratedBy;
    }

    /**
     * Un jefe del desafío derrotado.
     *
     * @param level   nivel del desafío del jefe (5, 10, 15…)
     * @param boss    id del jefe
     * @param players quién estaba en el combate
     */
    public record BossRecord(int level, String boss, long time, String players) {
    }

    public java.util.List<BossRecord> bosses() {
        return bosses;
    }

    public boolean bossDefeated(int level) {
        return bosses.stream().anyMatch(b -> b.level() == level);
    }

    /** Solo para cargar desde disco. */
    public int passes() {
        return passes;
    }

    public int passProgress() {
        return passProgress;
    }

    public int skipped() {
        return skipped;
    }

    /** Solo para cargar desde disco. */
    public void restorePasses(int passes, int progress, int skipped) {
        this.passes = Math.max(0, passes);
        this.passProgress = Math.max(0, progress);
        this.skipped = Math.max(0, skipped);
    }

    public void restoreBosses(java.util.List<BossRecord> records) {
        bosses.clear();
        bosses.addAll(records);
    }

    public long lastChallengeDay() {
        return lastChallengeDay;
    }

    public long scheduledDay() {
        return scheduledDay;
    }

    public boolean forced() {
        return forced;
    }

    public boolean active() {
        return active;
    }

    public int nightsCompleted() {
        return nightsCompleted;
    }

    public long totalKills() {
        return totalKills;
    }

    public long totalCarins() {
        return totalCarins;
    }

    public int nightKills() {
        return nightKills;
    }

    public long nightCarins() {
        return nightCarins;
    }

    public long xp() {
        return xp;
    }

    public ChallengeTier tier() {
        return tier;
    }

    public long startDay() {
        return startDay;
    }

    public long currentDay() {
        return currentDay;
    }

    /** Solo para cargar desde disco. */
    public void restoreTier(ChallengeTier tier, long startDay) {
        this.tier = tier == null ? ChallengeTier.OVERWORLD : tier;
        this.startDay = startDay;
    }

    /** Solo para cargar desde disco. {@code legacy}: datos de antes de la experiencia. */
    public void restoreXp(long xp, boolean legacy) {
        this.xp = Math.max(0, xp);
        this.legacyLevel = legacy;
    }

    /** Solo para cargar desde disco. */
    public void restore(long lastChallengeDay, long scheduledDay, boolean forced, boolean active, int nightsCompleted,
                        long totalKills, long totalCarins, int nightKills, long nightCarins) {
        this.lastChallengeDay = lastChallengeDay;
        this.scheduledDay = scheduledDay;
        this.forced = forced;
        this.active = active;
        this.nightsCompleted = Math.max(0, nightsCompleted);
        this.totalKills = Math.max(0, totalKills);
        this.totalCarins = Math.max(0, totalCarins);
        this.nightKills = Math.max(0, nightKills);
        this.nightCarins = Math.max(0, nightCarins);
    }

    /** Al unirse un dúo: la categoría más alta de los dos y el comienzo más antiguo (para la gracia). */
    public void mergeProgress(ChallengeState other) {
        if (other.tier.ordinal() > tier.ordinal()) {
            tier = other.tier;
        }
        if (other.startDay != UNSET && (startDay == UNSET || other.startDay < startDay)) {
            startDay = other.startDay;
        }
    }

    /** Copia los contadores al separar un dúo. */
    public void copyFrom(ChallengeState other) {
        restore(other.lastChallengeDay, NONE, false, false, other.nightsCompleted, other.totalKills, other.totalCarins, 0, 0);
        this.xp = other.xp;
        this.tier = other.tier;
        this.startDay = other.startDay;
        restoreBosses(other.bosses);
    }
}
