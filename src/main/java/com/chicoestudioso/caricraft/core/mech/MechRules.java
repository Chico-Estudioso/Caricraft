package com.chicoestudioso.caricraft.core.mech;

import com.chicoestudioso.caricraft.core.ActionResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Reglas del Infusor mecánico (al estilo Brotato): cada infusión cuesta orbes, sube un nivel (hasta el 20) y ofrece 3
 * estadísticas al azar con su rareza; el jugador elige una. Volver a tirar cuesta un orbe más cada vez. Al desmontar se
 * recupera la mitad de lo gastado. Todo lo decide el servidor; esto es Java puro para poder probarlo.
 */
public final class MechRules {
    public static final int MAX_LEVEL = 20;
    public static final int OPTIONS = 3;

    private MechRules() {
    }

    /** Orbes que cuesta subir al nivel {@code level} (1 a 20): {@code 2 + nivel + nivel²/10}. */
    public static int cost(int level) {
        int n = Math.max(1, Math.min(MAX_LEVEL, level));
        return 2 + n + n * n / 10;
    }

    /** Orbes de todas las infusiones hasta {@code level}, sin tiradas extra. */
    public static int totalCost(int level) {
        int total = 0;
        for (int n = 1; n <= Math.min(MAX_LEVEL, level); n++) {
            total += cost(n);
        }
        return total;
    }

    /** Orbes de volver a tirar: 1 la primera vez y uno más cada vez. */
    public static int rerollCost(int rerolls) {
        return 1 + Math.max(0, rerolls);
    }

    /** Orbes que se devuelven al desmontar: la mitad, redondeando hacia abajo. */
    public static int refund(int spent) {
        return Math.max(0, spent) / 2;
    }

    /**
     * Probabilidad (en tantos por mil) de cada rareza al tirar para el nivel {@code level}: común, rara, épica y legendaria.
     * Rara: 15 % + 1,5 % por nivel (máx. 40 %); épica desde el nivel 5 (+2,5 % por nivel, máx. 30 %); legendaria desde el
     * 10 (+1,4 % por nivel, máx. 15 %).
     */
    public static int[] rarityPermille(int level) {
        int n = Math.max(1, Math.min(MAX_LEVEL, level));
        int rare = Math.min(400, 150 + 15 * n);
        int epic = Math.max(0, Math.min(300, (n - 4) * 25));
        int legendary = Math.max(0, Math.min(150, (n - 9) * 14));
        int common = 1000 - rare - epic - legendary;
        return new int[]{common, rare, epic, legendary};
    }

    public static MechRarity rollRarity(Random random, int level) {
        int[] weights = rarityPermille(level);
        int roll = random.nextInt(1000);
        for (int i = 0; i < weights.length; i++) {
            if (roll < weights[i]) {
                return MechRarity.values()[i];
            }
            roll -= weights[i];
        }
        return MechRarity.COMMON;
    }

    /** Hasta 3 estadísticas distintas del tipo de la herramienta que aún no estén en su tope, con su rareza. */
    public static List<String> offer(Random random, MechData data, int level) {
        Map<MechStat, Double> totals = data.totals();
        List<MechStat> pool = new ArrayList<>();
        for (MechStat stat : MechStat.poolFor(data.kind)) {
            if (totals.getOrDefault(stat, 0.0) < stat.cap() - 1e-9) {
                pool.add(stat);
            }
        }
        List<String> options = new ArrayList<>();
        while (options.size() < OPTIONS && !pool.isEmpty()) {
            MechStat stat = pool.remove(random.nextInt(pool.size()));
            options.add(stat.id() + ":" + rollRarity(random, level).id());
        }
        return options;
    }

    /** Resultado de una acción con los orbes que hay que quitar del inventario (0 si ninguno). */
    public record Outcome(ActionResult result, int orbs) {
        static Outcome fail(String key, Object... args) {
            return new Outcome(ActionResult.fail(key, args), 0);
        }
    }

    /**
     * Pagar la siguiente infusión: se cobran los orbes y salen las 3 opciones. Si ya había opciones sin elegir, no se
     * cobra nada (hay que elegir primero).
     */
    public static Outcome infuse(MechData data, int orbs, Random random) {
        if (!data.pending.isEmpty()) {
            return Outcome.fail("mech_choose_first");
        }
        if (data.level >= MAX_LEVEL) {
            return Outcome.fail("mech_max_level", MAX_LEVEL);
        }
        int cost = cost(data.level + 1);
        if (orbs < cost) {
            return Outcome.fail("mech_no_orbs", cost, orbs);
        }
        List<String> options = offer(random, data, data.level + 1);
        if (options.isEmpty()) {
            return Outcome.fail("mech_all_capped");
        }
        data.spent += cost;
        data.rerolls = 0;
        data.pending.addAll(options);
        return new Outcome(ActionResult.ok("mech_infused", cost, data.level + 1), cost);
    }

    /** Volver a tirar las opciones pagadas. */
    public static Outcome reroll(MechData data, int orbs, Random random) {
        if (data.pending.isEmpty()) {
            return Outcome.fail("mech_nothing_to_reroll");
        }
        int cost = rerollCost(data.rerolls);
        if (orbs < cost) {
            return Outcome.fail("mech_no_orbs", cost, orbs);
        }
        List<String> options = offer(random, data, data.level + 1);
        if (options.isEmpty()) {
            return Outcome.fail("mech_all_capped");
        }
        data.spent += cost;
        data.rerolls++;
        data.pending.clear();
        data.pending.addAll(options);
        return new Outcome(ActionResult.ok("mech_rerolled", cost), cost);
    }

    /** Elegir la opción {@code index} (0 a 2): sube un nivel y se aplica. */
    public static ActionResult choose(MechData data, int index) {
        if (data.pending.isEmpty()) {
            return ActionResult.fail("mech_nothing_to_choose");
        }
        if (index < 0 || index >= data.pending.size()) {
            return ActionResult.fail("invalid_request");
        }
        MechData.Pick pick = MechData.parse(data.pending.get(index));
        if (pick == null) {
            data.pending.clear();
            return ActionResult.fail("invalid_request");
        }
        data.picks.add(pick.key());
        data.level++;
        data.pending.clear();
        data.rerolls = 0;
        return ActionResult.ok("mech_chosen", "caricraft.mech.statname." + pick.stat().id(), data.level);
    }

    /**
     * Si el jugador puede mecanizar (o seguir infusionando) esta herramienta: el hueco de su tipo está libre o es esta
     * misma.
     *
     * @param slotId id de la herramienta que ocupa ya el hueco del tipo ("" si está libre)
     * @param itemId id de mecanización de esta herramienta ("" si aún no está mecanizada)
     */
    public static boolean slotFree(String slotId, String itemId) {
        return slotId == null || slotId.isEmpty() || slotId.equals(itemId);
    }
}
