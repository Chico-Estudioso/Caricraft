package com.chicoestudioso.caricraft.client.phone;

import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.battles.InBattleMove;
import com.cobblemon.mod.common.battles.MoveActionResponse;
import com.cobblemon.mod.common.battles.ShowdownPokemon;
import com.cobblemon.mod.common.battles.SwitchActionResponse;
import com.cobblemon.mod.common.battles.Targetable;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.battle.ClientBattle;
import com.cobblemon.mod.common.client.battle.SingleActionRequest;

/**
 * Solo QA: juega los combates de Cobblemon del cliente de pruebas. En cada turno usa el movimiento con más potencia que le
 * quede y, si tiene que cambiar, saca el primer Pokémon que siga en pie. Así se puede probar un combate entero sin manos.
 */
final class QaAutoBattle {
    static int turns;
    static boolean seenBattle;

    private QaAutoBattle() {
    }

    static boolean inBattle() {
        return CobblemonClient.INSTANCE.getBattle() != null;
    }

    static void tick() {
        ClientBattle battle = CobblemonClient.INSTANCE.getBattle();
        if (battle == null) {
            return;
        }
        seenBattle = true;
        if (!battle.getMustChoose()) {
            return;
        }
        SingleActionRequest request = battle.getFirstUnansweredRequest();
        if (request == null) {
            return;
        }
        if (request.getForceSwitch() || request.getMoveSet() == null) {
            ShowdownPokemon next = request.getSide().getPokemon().stream()
                    .filter(p -> !p.getActive() && !p.getCondition().contains("fnt"))
                    .findFirst().orElse(null);
            if (next == null) {
                return;
            }
            request.setResponse(new SwitchActionResponse(next.getUuid()));
        } else {
            InBattleMove best = null;
            double bestPower = -1;
            for (InBattleMove move : request.getMoveSet().getMoves()) {
                if (move.getDisabled() || move.getPp() <= 0) {
                    continue;
                }
                MoveTemplate template = Moves.getByName(move.getId());
                double power = template == null ? 0 : template.getPower();
                if (power > bestPower) {
                    bestPower = power;
                    best = move;
                }
            }
            if (best == null) {
                best = request.getMoveSet().getMoves().get(0); // Forcejeo
            }
            String target = null;
            try {
                Targetable opponent = request.getActivePokemon().getOppositeOpponent();
                target = opponent == null ? null : opponent.getPNX();
            } catch (RuntimeException ignored) {
                // movimientos sin objetivo
            }
            request.setResponse(new MoveActionResponse(best.getId(), target, null));
        }
        turns++;
        battle.checkForFinishedChoosing();
    }
}
