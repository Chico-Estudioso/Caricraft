package com.chicoestudioso.caricraft.core.mech;

import com.chicoestudioso.caricraft.core.mech.MechStat.Group;

import java.util.EnumSet;
import java.util.Set;

/**
 * Tipos de herramienta y de armadura que se pueden mecanizar. Cada jugador puede tener <b>una</b> mecanizada de cada tipo.
 * El tipo se saca del id del objeto ({@code *_sword}, {@code *_pickaxe}, {@code *_chestplate}…), así que valen también las
 * herramientas y armaduras de otros mods que sigan ese nombre.
 */
public enum MechKind {
    SWORD("sword", EnumSet.of(Group.MELEE)),
    AXE("axe", EnumSet.of(Group.MELEE, Group.TOOL)),
    PICKAXE("pickaxe", EnumSet.of(Group.TOOL)),
    SHOVEL("shovel", EnumSet.of(Group.TOOL)),
    HOE("hoe", EnumSet.of(Group.TOOL)),
    BOW("bow", EnumSet.of(Group.RANGED)),
    CROSSBOW("crossbow", EnumSet.of(Group.RANGED)),
    TRIDENT("trident", EnumSet.of(Group.MELEE, Group.RANGED)),
    MACE("mace", EnumSet.of(Group.MELEE)),
    /** Armaduras: dan defensa mientras se llevan puestas (no en la mano). */
    HELMET("helmet", EnumSet.of(Group.ARMOR)),
    CHESTPLATE("chestplate", EnumSet.of(Group.ARMOR)),
    LEGGINGS("leggings", EnumSet.of(Group.ARMOR)),
    BOOTS("boots", EnumSet.of(Group.ARMOR, Group.FEET));

    private final String id;
    private final Set<Group> groups;

    MechKind(String id, Set<Group> groups) {
        this.id = id;
        this.groups = groups;
    }

    public String id() {
        return id;
    }

    public Set<Group> groups() {
        return groups;
    }

    /** Si es una pieza de armadura (sus estadísticas cuentan puesta, no en la mano). */
    public boolean armor() {
        return groups.contains(Group.ARMOR);
    }

    public static MechKind byId(String id) {
        for (MechKind kind : values()) {
            if (kind.id.equals(id)) {
                return kind;
            }
        }
        return null;
    }

    /**
     * Tipo de un objeto por su id ({@code minecraft:iron_sword} → espada), o {@code null} si no se puede mecanizar. Se mira
     * la ruta: termina en {@code _sword}, {@code _axe} (sin ser {@code _pickaxe}), {@code _pickaxe}, {@code _shovel},
     * {@code _hoe}, {@code _helmet}, {@code _chestplate}, {@code _leggings} o {@code _boots}, o es {@code bow},
     * {@code crossbow}, {@code trident} o {@code mace}.
     */
    public static MechKind ofItem(String itemId) {
        if (itemId == null) {
            return null;
        }
        String path = itemId.contains(":") ? itemId.substring(itemId.indexOf(':') + 1) : itemId;
        if (path.endsWith("_pickaxe")) {
            return PICKAXE;
        }
        if (path.endsWith("_sword")) {
            return SWORD;
        }
        if (path.endsWith("_axe")) {
            return AXE;
        }
        if (path.endsWith("_shovel")) {
            return SHOVEL;
        }
        if (path.endsWith("_hoe")) {
            return HOE;
        }
        if (path.endsWith("_helmet")) {
            return HELMET;
        }
        if (path.endsWith("_chestplate")) {
            return CHESTPLATE;
        }
        if (path.endsWith("_leggings")) {
            return LEGGINGS;
        }
        if (path.endsWith("_boots")) {
            return BOOTS;
        }
        return switch (path) {
            case "bow" -> BOW;
            case "crossbow" -> CROSSBOW;
            case "trident" -> TRIDENT;
            case "mace" -> MACE;
            default -> null;
        };
    }
}
