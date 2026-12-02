package com.chicoestudioso.caricraft.core.economy;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.Clock;

/**
 * Operaciones sobre Carins. Todas las mutaciones deben ejecutarse en el hilo del servidor; los métodos
 * además están sincronizados para que el servicio sea seguro aunque se llame desde otro hilo.
 */
public final class EconomyService {
    /** Tope de saldo para evitar desbordamientos. Un ingreso que lo supere se rechaza entero. */
    public static final long MAX_BALANCE = 1_000_000_000L;

    public enum Result { OK, DUPLICATE, INSUFFICIENT_FUNDS, INVALID_AMOUNT }

    /** Motivo del ingreso extra del banquero en el historial. */
    public static final String BANK_BONUS = "bank_bonus";
    /** Ingresos que no son ganancias (movimientos internos, compras de Carins, devoluciones…): no llevan el extra del banco. */
    private static final java.util.Set<String> NOT_INCOME = java.util.Set.of("starting_balance", "admin_give", "savings_withdraw",
            "village_loan", "exchange", "party_merge", "party_split", "foreign_sell", BANK_BONUS);

    /** Extra sobre los ingresos de una cartera (el banquero de la aldea): 0,02 = +2 %. */
    public interface IncomeBonus {
        double rate(Wallet wallet);
    }

    private IncomeBonus incomeBonus = wallet -> 0;

    public void setIncomeBonus(IncomeBonus bonus) {
        this.incomeBonus = bonus == null ? wallet -> 0 : bonus;
    }

    /** Si un ingreso es una ganancia (cuenta para el extra del banco). */
    public static boolean isIncome(String reason) {
        return reason != null && !NOT_INCOME.contains(reason) && !reason.endsWith("_refund") && !reason.endsWith("_revert");
    }

    /** Extra del banco para un ingreso (redondeado; 0 si no hay banco o no es una ganancia). */
    public long bonusFor(Wallet wallet, long amount, String reason) {
        if (!isIncome(reason)) {
            return 0;
        }
        double rate = incomeBonus.rate(wallet);
        return rate <= 0 ? 0 : Math.round(amount * rate);
    }

    private final CaricraftConfig config;
    private final Clock clock;

    public EconomyService(CaricraftConfig config, Clock clock) {
        this.config = config;
        this.clock = clock;
    }

    /**
     * Ingresa Carins. Si {@code idempotencyKey} no es nulo y ya se procesó, no hace nada y devuelve
     * {@link Result#DUPLICATE}.
     */
    public synchronized Result credit(Wallet wallet, long amount, String reason, String detail, String idempotencyKey) {
        if (amount <= 0 || amount > MAX_BALANCE) {
            return Result.INVALID_AMOUNT;
        }
        if (idempotencyKey != null && wallet.processedKeys().contains(idempotencyKey)) {
            return Result.DUPLICATE;
        }
        if (wallet.balance() > MAX_BALANCE - amount) {
            return Result.INVALID_AMOUNT;
        }
        long newBalance = wallet.balance() + amount;
        if (idempotencyKey != null) {
            wallet.markProcessed(idempotencyKey);
        }
        wallet.setBalance(newBalance);
        wallet.record(new LedgerEntry(clock.now(), amount, newBalance, reason, detail), config.ledgerSize);
        if (isIncome(reason)) {
            double rate = incomeBonus.rate(wallet);
            long bonus = rate <= 0 ? 0 : Math.round(amount * rate);
            if (bonus > 0) {
                // El detalle es el porcentaje; si no cabe por el tope de saldo, no pasa nada.
                credit(wallet, bonus, BANK_BONUS, String.valueOf(Math.round(rate * 100)), null);
            }
        }
        return Result.OK;
    }

    /** Cobra Carins. Nunca deja el saldo en negativo. */
    public synchronized Result debit(Wallet wallet, long amount, String reason, String detail) {
        if (amount <= 0 || amount > MAX_BALANCE) {
            return Result.INVALID_AMOUNT;
        }
        if (wallet.balance() < amount) {
            return Result.INSUFFICIENT_FUNDS;
        }
        long newBalance = wallet.balance() - amount;
        wallet.setBalance(newBalance);
        wallet.record(new LedgerEntry(clock.now(), -amount, newBalance, reason, detail), config.ledgerSize);
        return Result.OK;
    }

    /** Fija el saldo (administración). */
    public synchronized Result set(Wallet wallet, long amount, String reason, String detail) {
        if (amount < 0 || amount > MAX_BALANCE) {
            return Result.INVALID_AMOUNT;
        }
        long delta = amount - wallet.balance();
        wallet.setBalance(amount);
        wallet.record(new LedgerEntry(clock.now(), delta, amount, reason, detail), config.ledgerSize);
        return Result.OK;
    }

    /** Mueve Carins entre carteras de forma atómica. */
    public synchronized Result transfer(Wallet from, Wallet to, long amount, String reason, String detail) {
        if (amount == 0) {
            return Result.OK;
        }
        Result debit = debit(from, amount, reason, detail);
        if (debit != Result.OK) {
            return debit;
        }
        Result credit = credit(to, amount, reason, detail, null);
        if (credit != Result.OK) {
            // Revertir: devolver lo cobrado sin dejar rastro inconsistente.
            from.setBalance(from.balance() + amount);
            from.record(new LedgerEntry(clock.now(), amount, from.balance(), reason + "_revert", detail), config.ledgerSize);
        }
        return credit;
    }
}
