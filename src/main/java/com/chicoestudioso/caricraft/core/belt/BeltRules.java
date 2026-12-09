package com.chicoestudioso.caricraft.core.belt;

/**
 * Reglas del cinturón de herramientas, sin Minecraft: cuántos huecos tiene, qué cabe en él, qué pasa al cambiar la mano por
 * un hueco y qué hueco del menú radial señala el ratón.
 */
public final class BeltRules {
    /** Huecos de un cinturón recién fabricado. */
    public static final int MIN_SLOTS = 2;
    /** Huecos de un cinturón con todas las bolsas. */
    public static final int MAX_SLOTS = 9;

    private BeltRules() {
    }

    /** Huecos válidos (lo que venga de fuera, como un comando o un objeto editado, se lleva al rango 2-9). */
    public static int clampSlots(int slots) {
        return Math.max(MIN_SLOTS, Math.min(MAX_SLOTS, slots));
    }

    /** Si a un cinturón con esos huecos aún le cabe una bolsa más. */
    public static boolean canUpgrade(int slots) {
        return clampSlots(slots) < MAX_SLOTS;
    }

    /**
     * Si un objeto cabe en el cinturón: herramientas y demás objetos que no se apilan, o los de la lista de permitidos; nunca
     * otro cinturón ni los de la lista de prohibidos (cajas de shulker, saquitos, mochilas…).
     *
     * @param maxStackSize tamaño máximo del montón de ese objeto
     * @param belt         si es un cinturón
     * @param denied       si está prohibido (etiqueta o tipo que guarda otros objetos)
     * @param allowed      si está en la lista de permitidos aunque se apile
     */
    public static boolean fits(int maxStackSize, boolean belt, boolean denied, boolean allowed) {
        if (belt || denied) {
            return false;
        }
        return maxStackSize == 1 || allowed;
    }

    /** Qué pasa al elegir un hueco del cinturón con lo que llevas en la mano. */
    public enum Move {
        /** Mano y hueco vacíos. */
        NOTHING,
        /** Lo de la mano entra en el hueco vacío. */
        STORE,
        /** Lo del hueco pasa a la mano vacía. */
        TAKE,
        /** Se intercambian. */
        SWAP,
        /** Lo de la mano no cabe en el cinturón: se aparta al inventario y lo del hueco pasa a la mano. */
        STASH_AND_TAKE,
        /** Lo de la mano no cabe en el cinturón y el hueco está vacío. */
        REFUSE_NOT_ALLOWED,
        /** Lo de la mano no cabe en el cinturón y no hay sitio en el inventario para apartarlo. */
        REFUSE_NO_ROOM
    }

    /**
     * Decide el movimiento al elegir un hueco.
     *
     * @param handEmpty        si la mano está vacía
     * @param handFits         si lo de la mano cabe en el cinturón
     * @param slotEmpty        si el hueco elegido está vacío
     * @param inventoryHasRoom si hay un hueco libre en el inventario (sin contar la mano)
     */
    public static Move plan(boolean handEmpty, boolean handFits, boolean slotEmpty, boolean inventoryHasRoom) {
        if (handEmpty) {
            return slotEmpty ? Move.NOTHING : Move.TAKE;
        }
        if (handFits) {
            return slotEmpty ? Move.STORE : Move.SWAP;
        }
        if (slotEmpty) {
            return Move.REFUSE_NOT_ALLOWED;
        }
        return inventoryHasRoom ? Move.STASH_AND_TAKE : Move.REFUSE_NO_ROOM;
    }

    /**
     * Hueco del menú radial que señala el ratón: el 0 arriba y los demás en el sentido de las agujas del reloj, cada uno con
     * su porción del círculo. Cerca del centro no se señala ninguno.
     *
     * @param dx       distancia horizontal del ratón al centro (positiva a la derecha)
     * @param dy       distancia vertical del ratón al centro (positiva hacia abajo, como en pantalla)
     * @param sectors  número de huecos
     * @param deadZone radio del centro en el que no se elige nada
     * @return el hueco, o -1 si no señala ninguno
     */
    public static int sectorAt(double dx, double dy, int sectors, double deadZone) {
        if (sectors <= 0 || dx * dx + dy * dy < deadZone * deadZone) {
            return -1;
        }
        double angle = Math.atan2(dx, -dy);
        if (angle < 0) {
            angle += Math.PI * 2;
        }
        double width = Math.PI * 2 / sectors;
        return (int) Math.floor((angle + width / 2) / width) % sectors;
    }

    /** Ángulo (radianes, 0 arriba, sentido horario) del centro de ese hueco del menú radial. */
    public static double sectorAngle(int sector, int sectors) {
        return sectors <= 0 ? 0 : Math.PI * 2 * sector / sectors;
    }
}
