package com.chicoestudioso.caricraft.core.company;

/**
 * Lo que se puede hacer al hablar con un compañero en persona (pantalla de interacción). Cada una pide cierta confianza
 * para tener buenas opciones, da corazones si sale bien y los quita si sale mal.
 *
 * @param minHearts corazones desde los que tiene opciones normales (por debajo casi siempre sale mal)
 * @param chance    probabilidad base de que salga bien
 * @param reward    corazones si sale bien
 * @param penalty   corazones si sale mal (negativo)
 * @param romantic  coquetear y besar: solo con quien no está casado con otra persona
 */
public enum Interaction {
    CHAT("chat", -50, 0.90, 2, -1, false),
    GREET("greet", -50, 0.95, 1, -1, false),
    JOKE("joke", 0, 0.60, 3, -3, false),
    COMPLIMENT("compliment", 0, 0.70, 3, -2, false),
    HUG("hug", 30, 0.70, 4, -3, false),
    FLIRT("flirt", 20, 0.55, 5, -4, true),
    KISS("kiss", 60, 0.60, 7, -6, true);

    private final String id;
    private final int minHearts;
    private final double chance;
    private final int reward;
    private final int penalty;
    private final boolean romantic;

    Interaction(String id, int minHearts, double chance, int reward, int penalty, boolean romantic) {
        this.id = id;
        this.minHearts = minHearts;
        this.chance = chance;
        this.reward = reward;
        this.penalty = penalty;
        this.romantic = romantic;
    }

    public String id() {
        return id;
    }

    public int minHearts() {
        return minHearts;
    }

    public double chance() {
        return chance;
    }

    public int reward() {
        return reward;
    }

    public int penalty() {
        return penalty;
    }

    public boolean romantic() {
        return romantic;
    }

    /** Clave del botón («caricraft.company.interaction.joke»). */
    public String key() {
        return "caricraft.company.interaction." + id;
    }

    public static Interaction of(String id) {
        for (Interaction interaction : values()) {
            if (interaction.id.equals(id)) {
                return interaction;
            }
        }
        return null;
    }
}
