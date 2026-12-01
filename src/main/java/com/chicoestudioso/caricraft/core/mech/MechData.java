package com.chicoestudioso.caricraft.core.mech;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Mecanización de una herramienta: va guardada en la propia herramienta (datos del objeto) y la lee el servidor al
 * golpear, minar o disparar. Las elecciones se guardan como {@code estadística:rareza}.
 */
public final class MechData {
    /** Id único de esta herramienta mecanizada (para el hueco «una por tipo» del jugador). */
    public String id = "";
    /** Jugador que la mecanizó. */
    public String owner = "";
    public MechKind kind;
    public int level;
    /** Elecciones hechas, una por nivel. */
    public final List<String> picks = new ArrayList<>();
    /** Orbes gastados en total (infusiones y tiradas). Al desmontar se devuelve la mitad. */
    public int spent;
    /** Las 3 opciones pagadas y aún sin elegir (vacío si no hay ninguna). */
    public final List<String> pending = new ArrayList<>();
    /** Veces que se ha vuelto a tirar en esta infusión. */
    public int rerolls;

    public MechData() {
    }

    public MechData(String id, String owner, MechKind kind) {
        this.id = id;
        this.owner = owner;
        this.kind = kind;
    }

    public MechData copy() {
        MechData copy = new MechData(id, owner, kind);
        copy.level = level;
        copy.picks.addAll(picks);
        copy.spent = spent;
        copy.pending.addAll(pending);
        copy.rerolls = rerolls;
        return copy;
    }

    /** Estadística y rareza de una elección ({@code damage:rare}), o {@code null} si está mal escrita. */
    public static Pick parse(String pick) {
        if (pick == null) {
            return null;
        }
        int colon = pick.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        MechStat stat = MechStat.byId(pick.substring(0, colon));
        MechRarity rarity = MechRarity.byId(pick.substring(colon + 1));
        return stat == null || rarity == null ? null : new Pick(stat, rarity);
    }

    public record Pick(MechStat stat, MechRarity rarity) {
        public String key() {
            return stat.id() + ":" + rarity.id();
        }

        public double value() {
            return stat.value(rarity);
        }
    }

    /** Suma de las elecciones por estadística, con el tope de cada una. */
    public Map<MechStat, Double> totals() {
        Map<MechStat, Double> totals = new EnumMap<>(MechStat.class);
        for (String key : picks) {
            Pick pick = parse(key);
            if (pick != null) {
                totals.merge(pick.stat(), pick.value(), Double::sum);
            }
        }
        totals.replaceAll((stat, value) -> Math.min(stat.cap(), value));
        return totals;
    }

    public double total(MechStat stat) {
        return totals().getOrDefault(stat, 0.0);
    }
}
