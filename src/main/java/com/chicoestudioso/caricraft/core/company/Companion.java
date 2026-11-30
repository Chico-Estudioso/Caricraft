package com.chicoestudioso.caricraft.core.company;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lo que el dúo sabe de un compañero aunque su entidad no esté cargada: quién es, su aspecto, su oficio, los corazones
 * con el dúo y dónde se le vio por última vez. La entidad en el mundo lee de aquí su oficio y su aspecto.
 */
public final class Companion {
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
    /** Momento (ms) en que vuelve a la aldea si está herido, o 0 si está bien. */
    long recoversAt;
    String lastDimension = "";
    int lastX;
    int lastY;
    int lastZ;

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
}
