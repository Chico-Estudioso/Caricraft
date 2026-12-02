package com.chicoestudioso.caricraft.core.mech;

import java.util.EnumSet;
import java.util.Set;

/**
 * Estadísticas que da el Infusor mecánico. Cada una tiene un valor por rareza (común, rara, épica y legendaria) y un tope
 * por objeto que no se puede pasar sumando elecciones. Las de armadura cuentan mientras se lleva puesta. Las que tienen {@code attribute} van con atributos de Minecraft; el resto las
 * calcula el servidor al golpear, minar o disparar.
 */
public enum MechStat {
    /** Daño cuerpo a cuerpo (puntos). */
    DAMAGE("damage", Group.MELEE, Unit.FLAT, "attack_damage", 12, 0.5, 1.0, 1.5, 2.5),
    /** Velocidad de ataque (fracción). */
    ATTACK_SPEED("attack_speed", Group.MELEE, Unit.PERCENT, "attack_speed", 0.6, 0.03, 0.05, 0.08, 0.12),
    /** Parte de la armadura del objetivo que no cuenta. */
    ARMOR_PIERCE("armor_pierce", Group.HIT, Unit.PERCENT, null, 0.6, 0.03, 0.05, 0.08, 0.12),
    /** Probabilidad de golpe crítico mecánico (×1,5). */
    CRIT("crit", Group.HIT, Unit.PERCENT, null, 0.5, 0.02, 0.04, 0.06, 0.09),
    /** Parte del daño hecho que cura al jugador. */
    LIFESTEAL("lifesteal", Group.MELEE, Unit.PERCENT, null, 0.2, 0.01, 0.02, 0.03, 0.05),
    /** Alcance para golpear (bloques). */
    REACH("reach", Group.MELEE, Unit.FLAT, "entity_interaction_range", 2.0, 0.1, 0.2, 0.3, 0.5),
    /** Daño extra contra los mobs del Desafío Dúo. */
    CHALLENGE_DAMAGE("challenge_damage", Group.HIT, Unit.PERCENT, null, 1.0, 0.04, 0.07, 0.10, 0.15),
    /** Velocidad de minado (como Eficiencia). */
    MINING_SPEED("mining_speed", Group.TOOL, Unit.FLAT, "mining_efficiency", 40, 2, 4, 6, 10),
    /** Alcance para romper y poner bloques (bloques). */
    BLOCK_REACH("block_reach", Group.TOOL, Unit.FLAT, "block_interaction_range", 3.0, 0.25, 0.5, 0.75, 1.0),
    /** Probabilidad de no gastar durabilidad. */
    DURABILITY("durability", Group.ANY, Unit.PERCENT, null, 0.75, 0.05, 0.08, 0.12, 0.18),
    /** Probabilidad de experiencia extra al romper menas. */
    XP("xp", Group.TOOL, Unit.PERCENT, null, 1.0, 0.05, 0.08, 0.12, 0.18),
    /** Suerte (botín de pesca y de cofres). */
    LUCK("luck", Group.TOOL, Unit.FLAT, "luck", 5.0, 0.25, 0.5, 1.0, 1.5),
    /** Daño de las flechas y virotes. */
    ARROW_DAMAGE("arrow_damage", Group.RANGED, Unit.PERCENT, null, 1.0, 0.05, 0.08, 0.12, 0.18),
    /** Probabilidad de no gastar flecha. */
    ARROW_SAVE("arrow_save", Group.RANGED, Unit.PERCENT, null, 0.75, 0.05, 0.10, 0.15, 0.25),
    // Armaduras (cuentan mientras se llevan puestas; los topes son por pieza y las defensas del servidor tienen además
    // un tope para el conjunto, ver SET_CAPS).
    /** Puntos de armadura extra. */
    ARMOR("armor", Group.ARMOR, Unit.FLAT, "armor", 3.0, 0.5, 0.75, 1.0, 1.5),
    /** Dureza de armadura extra. */
    TOUGHNESS("toughness", Group.ARMOR, Unit.FLAT, "armor_toughness", 2.0, 0.25, 0.5, 0.75, 1.0),
    /** Vida máxima extra (puntos: 2 = un corazón). */
    MAX_HEALTH("max_health", Group.ARMOR, Unit.FLAT, "max_health", 4.0, 0.5, 1.0, 1.5, 2.0),
    /** Resistencia al empuje. */
    KNOCKBACK_RESISTANCE("knockback_resistance", Group.ARMOR, Unit.PERCENT, "knockback_resistance", 0.25, 0.02, 0.04, 0.06, 0.08),
    /** Menos daño de los mobs del Desafío Dúo. */
    CHALLENGE_DEFENSE("challenge_defense", Group.ARMOR, Unit.PERCENT, null, 0.15, 0.01, 0.02, 0.03, 0.05),
    /** Parte del daño cuerpo a cuerpo recibido que vuelve al atacante. */
    REFLECT("reflect", Group.ARMOR, Unit.PERCENT, null, 0.15, 0.01, 0.02, 0.03, 0.05),
    /** Velocidad al andar (solo botas). */
    MOVE_SPEED("move_speed", Group.FEET, Unit.PERCENT, "movement_speed", 0.3, 0.02, 0.03, 0.05, 0.07);

    /** Tope del conjunto de armadura para las defensas que calcula el servidor (las de atributo ya tienen el de Minecraft). */
    public static final java.util.Map<MechStat, Double> SET_CAPS = java.util.Map.of(CHALLENGE_DEFENSE, 0.5, REFLECT, 0.4);

    /** A qué tipos de herramienta se puede ofrecer. */
    public enum Group {
        /** Armas cuerpo a cuerpo. */
        MELEE,
        /** Herramientas de minar, talar y cavar. */
        TOOL,
        /** Arcos y ballestas. */
        RANGED,
        /** Cualquier cosa que golpee (cuerpo a cuerpo o a distancia). */
        HIT,
        /** Piezas de armadura. */
        ARMOR,
        /** Solo botas. */
        FEET,
        /** Todo. */
        ANY
    }

    /** Cómo se muestra: puntos o porcentaje. */
    public enum Unit {
        FLAT,
        PERCENT
    }

    private final String id;
    private final Group group;
    private final Unit unit;
    private final String attribute;
    private final double cap;
    private final double[] values;

    MechStat(String id, Group group, Unit unit, String attribute, double cap, double... values) {
        this.id = id;
        this.group = group;
        this.unit = unit;
        this.attribute = attribute;
        this.cap = cap;
        this.values = values;
    }

    public String id() {
        return id;
    }

    public Group group() {
        return group;
    }

    public Unit unit() {
        return unit;
    }

    /** Atributo vanilla ({@code minecraft:<id>}) o {@code null} si lo calcula el servidor. */
    public String attribute() {
        return attribute;
    }

    public double cap() {
        return cap;
    }

    public double value(MechRarity rarity) {
        return values[rarity.ordinal()];
    }

    /** Si esta estadística puede salir en un tipo de herramienta. */
    public boolean fits(MechKind kind) {
        Set<Group> groups = kind.groups();
        return switch (group) {
            case ANY -> true;
            case HIT -> groups.contains(Group.MELEE) || groups.contains(Group.RANGED);
            default -> groups.contains(group);
        };
    }

    public static Set<MechStat> poolFor(MechKind kind) {
        Set<MechStat> pool = EnumSet.noneOf(MechStat.class);
        for (MechStat stat : values()) {
            if (stat.fits(kind)) {
                pool.add(stat);
            }
        }
        return pool;
    }

    public static MechStat byId(String id) {
        for (MechStat stat : values()) {
            if (stat.id.equals(id)) {
                return stat;
            }
        }
        return null;
    }
}
