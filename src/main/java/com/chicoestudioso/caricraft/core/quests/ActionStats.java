package com.chicoestudioso.caricraft.core.quests;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.Map;

/**
 * Contadores del dúo que salen del resultado de una acción del CariPhone: si la acción salió bien y su clave está aquí, la
 * estadística sube en uno. Así el libro de misiones puede seguir el Taller, el Infusor mecánico, el comercio de la aldea o
 * los pases del Desafío sin tocar cada servicio. Las claves de las estadísticas son las de {@link QuestStats}.
 */
public final class ActionStats {
    /** Clave del resultado (sin {@code caricraft.result.}) → estadística que sube. */
    public static final Map<String, String> COUNTED = Map.of(
            "workshop_infused", "enchant_infusions",
            "workshop_disenchanted", "disenchants",
            "mech_infused", "mech_infusions",
            "goods_bought", "goods_bought",
            "black_bought", "black_market",
            "challenge_skipped", "challenge_passes",
            "club_bet_won", "club_bets_won",
            "club_trained", "club_trainings");

    private ActionStats() {
    }

    /** Sube la estadística que toque. Devuelve la clave de la estadística, o {@code null} si no cuenta. */
    public static String count(Party party, ActionResult result) {
        if (party == null || result == null || !result.success()) {
            return null;
        }
        String key = result.key();
        String bare = key.startsWith("caricraft.result.") ? key.substring("caricraft.result.".length()) : key;
        String stat = COUNTED.get(bare);
        if (stat != null) {
            party.incrementStat(stat, 1);
        }
        return stat;
    }
}
