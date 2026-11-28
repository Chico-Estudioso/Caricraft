package com.chicoestudioso.caricraft.core.quests;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

/**
 * Abona los Carins de las misiones del libro. El monedero es del grupo, así que cada misión paga una
 * sola vez por dúo aunque los dos la completen (en FTB Quests cada jugador puede ir por su cuenta).
 */
public final class QuestRewardService {
    /** Tope por misión, para que un comando mal escrito no rompa la economía. */
    public static final long MAX_PER_QUEST = 10_000;
    public static final String REASON = "quest";

    public enum Outcome { PAID, ALREADY_CLAIMED, INVALID }

    public record Claim(Outcome outcome, long amount) {
    }

    private final CaricraftConfig config;
    private final EconomyService economy;

    public QuestRewardService(CaricraftConfig config, EconomyService economy) {
        this.config = config;
        this.economy = economy;
    }

    public static boolean validKey(String questKey) {
        return questKey != null && questKey.length() <= 96 && questKey.matches("[a-z0-9_]+\\.[a-z0-9_]+");
    }

    public Claim claim(Party party, String questKey, long baseAmount) {
        if (!validKey(questKey) || baseAmount <= 0 || baseAmount > MAX_PER_QUEST) {
            return new Claim(Outcome.INVALID, 0);
        }
        if (party.questRewards().contains(questKey)) {
            return new Claim(Outcome.ALREADY_CLAIMED, 0);
        }
        long amount = Math.max(0, Math.round(baseAmount * config.quests.rewardMultiplier));
        party.questRewards().add(questKey);
        if (amount > 0) {
            EconomyService.Result result = economy.credit(party.wallet(), amount, REASON, questKey,
                    "quest:" + party.id() + ":" + questKey);
            if (result == EconomyService.Result.DUPLICATE) {
                return new Claim(Outcome.ALREADY_CLAIMED, 0);
            }
            if (result != EconomyService.Result.OK) {
                party.questRewards().remove(questKey);
                return new Claim(Outcome.INVALID, 0);
            }
        }
        return new Claim(Outcome.PAID, amount);
    }
}
