package com.chicoestudioso.caricraft.server.xp;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.xp.XpBank;
import com.chicoestudioso.caricraft.core.xp.XpMath;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Servidor del banco de experiencia: quita experiencia al jugador y la guarda en el banco del dúo, o al revés. Se cuenta en
 * puntos, así que no se pierde nada (guardar a nivel 50 y sacar a nivel 0 da los mismos puntos).
 */
public final class XpBankManager {
    /** Lo más que puede llegar a tener un jugador (el juego guarda los puntos en un {@code int}). */
    private static final long PLAYER_CAP = XpMath.pointsForLevel(XpMath.MAX_LEVEL);

    private XpBankManager() {
    }

    /** Puntos totales del jugador según su nivel y su barra. */
    public static long points(ServerPlayer player) {
        return XpMath.total(player.experienceLevel, player.experienceProgress);
    }

    /** Pone al jugador con esos puntos totales (nivel y barra). */
    static void setPoints(ServerPlayer player, long total) {
        long clamped = Math.max(0, Math.min(PLAYER_CAP, total));
        int level = XpMath.levelOf(clamped);
        player.setExperienceLevels(level);
        player.setExperiencePoints((int) (clamped - XpMath.pointsForLevel(level)));
        player.totalExperience = (int) Math.min(Integer.MAX_VALUE, clamped);
    }

    public static PhoneSnapshot.XpBankView view(CaricraftServer mod, ServerPlayer player, Party party) {
        CaricraftConfig.XpBankConfig config = mod.core().config().xpBank;
        if (party == null || !config.enabled) {
            return new PhoneSnapshot.XpBankView(false, 0, 0, 0, 0, 0, 0, 0);
        }
        XpBank bank = party.xpBank();
        return new PhoneSnapshot.XpBankView(true, bank.points(), XpMath.levelOf(bank.points()), player.experienceLevel, points(player),
                config.maxPoints, bank.deposited(), bank.withdrawn());
    }

    private static ActionResult closed(CaricraftServer mod, Party party) {
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        return mod.core().config().xpBank.enabled ? null : ActionResult.fail("xp_bank_closed");
    }

    public static ActionResult deposit(CaricraftServer mod, ServerPlayer player, String amount) {
        Party party = mod.core().partyOf(player.getUUID());
        ActionResult closed = closed(mod, party);
        if (closed != null) {
            return closed;
        }
        XpBank bank = party.xpBank();
        long have = points(player);
        long take = bank.depositAmount(have, amount, mod.core().config().xpBank.maxPoints);
        if (take <= 0) {
            return ActionResult.fail(have <= 0 ? "xp_bank_no_xp" : "xp_bank_full");
        }
        setPoints(player, have - take);
        bank.deposit(take);
        mod.markDirty();
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_BOTTLE_THROW, SoundSource.PLAYERS, 0.5f, 1.2f);
        return ActionResult.ok("xp_bank_deposited", take, XpMath.levelOf(bank.points()));
    }

    public static ActionResult withdraw(CaricraftServer mod, ServerPlayer player, String amount) {
        Party party = mod.core().partyOf(player.getUUID());
        ActionResult closed = closed(mod, party);
        if (closed != null) {
            return closed;
        }
        XpBank bank = party.xpBank();
        long have = points(player);
        long give = bank.withdrawAmount(have, amount, PLAYER_CAP);
        if (give <= 0) {
            return ActionResult.fail(bank.points() <= 0 ? "xp_bank_empty" : "xp_bank_nothing");
        }
        give = bank.withdraw(give);
        setPoints(player, have + give);
        mod.markDirty();
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.0f);
        return ActionResult.ok("xp_bank_withdrawn", give, player.experienceLevel);
    }
}
