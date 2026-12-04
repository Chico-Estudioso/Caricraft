package com.chicoestudioso.caricraft.core.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * App Aldea: inaugurar la aldea y ser su alcalde, el nivel de la aldea, los sueldos de los trabajadores, los impuestos
 * en Carins, el comerciante y la sucursal del banco (tesorería y préstamos). Cada día (a las 00:00 del servidor) se
 * pagan los sueldos del día anterior y el impuesto va a la tesorería; el alcalde la recauda al monedero del dúo.
 * Ver docs/COMPANY.md.
 */
public final class TownService {
    /** Nombres de los niveles: aldea, pueblo, villa y ciudad. */
    public static final int MAX_LEVEL = 4;

    private final CaricraftConfig config;
    private final EconomyService economy;
    private final ModMaterials materials;

    public TownService(CaricraftConfig config, EconomyService economy) {
        this(config, economy, new ModMaterials());
    }

    public TownService(CaricraftConfig config, EconomyService economy, ModMaterials materials) {
        this.config = config;
        this.economy = economy;
        this.materials = materials;
    }

    private CaricraftConfig.CompanyConfig settings() {
        return config.company;
    }

    // ------------------------------------------------------------------ nivel

    /** Adultos que viven en la aldea (sin contar a quien está herido ni a los niños). */
    public static int adults(CompanyState state) {
        return (int) state.companions.stream().filter(c -> !c.child).count();
    }

    public static boolean hasBanker(CompanyState state, long now) {
        return state.companions.stream().anyMatch(c -> c.profession == Profession.BANKER && !c.child && !c.injured(now));
    }

    /** Banco abierto: la construcción del banco está en pie y hay un banquero sano trabajando (da el extra sobre las ganancias). */
    public static boolean bankOpen(CompanyState state, long now) {
        return hasBanker(state, now) && state.town().defense.buildings.stream().anyMatch(b -> b.ok() && b.kind() == BuildingType.BANK);
    }

    /**
     * Nivel de la aldea: 1 aldea, 2 pueblo (3 vecinos y 3 camas), 3 villa (6 y 6) y 4 ciudad (10 y 10, con banco). Los
     * niños cuentan como vecinos; las camas son las casas.
     */
    public static int level(CompanyState state, long now) {
        int people = state.companions.size();
        int beds = state.town.beds;
        if (people >= 10 && beds >= 10 && hasBanker(state, now)) {
            return 4;
        }
        if (people >= 6 && beds >= 6) {
            return 3;
        }
        if (people >= 3 && beds >= 3) {
            return 2;
        }
        return 1;
    }

    /** Impuesto máximo según el nivel: 10, 15, 20 y el de la configuración (30). */
    public int maxTax(int level) {
        int[] caps = {10, 15, 20, settings().maxTaxRate};
        return Math.min(settings().maxTaxRate, caps[Math.max(1, Math.min(MAX_LEVEL, level)) - 1]);
    }

    /** Lo que cabe en la tesorería: poco sin banco, mucho más con él. */
    public long treasuryCap(CompanyState state, long now) {
        return hasBanker(state, now) ? settings().bankTreasuryPerLevel * level(state, now) : settings().treasuryCap;
    }

    public long maxLoan(CompanyState state, long now) {
        return hasBanker(state, now) ? settings().loanPerLevel * level(state, now) : 0;
    }

    public long merchantCap(CompanyState state, long now) {
        return settings().merchantCapPerLevel * level(state, now);
    }

    // ------------------------------------------------------------------ alcalde

    /** Inaugura la aldea (hace falta fundarla antes): quien la inaugura es el alcalde. Se le puede cambiar el nombre. */
    public ActionResult inaugurate(Party party, UUID player, String playerName, String name, long now) {
        CompanyState state = party.company();
        if (state.village == null) {
            return ActionResult.fail("company_no_village");
        }
        if (state.town.inaugurated()) {
            return ActionResult.fail("town_already", state.village.name(), state.town.mayorName);
        }
        if (name != null && !name.isBlank()) {
            String clean = name.strip();
            state.village = state.village.withName(clean.length() > 32 ? clean.substring(0, 32) : clean);
        }
        state.town.mayor = player;
        state.town.mayorName = playerName;
        state.town.inauguratedAt = Math.max(1, now);
        return ActionResult.ok("town_inaugurated", state.village.name(), playerName);
    }

    private static ActionResult mayorOnly(CompanyState state, UUID player) {
        if (!state.town.inaugurated()) {
            return ActionResult.fail("town_not_inaugurated");
        }
        if (!player.equals(state.town.mayor)) {
            return ActionResult.fail("town_mayor_only", state.town.mayorName);
        }
        return null;
    }

    /** El alcalde cede la alcaldía (al otro miembro del dúo). */
    public ActionResult transferMayor(Party party, UUID player, UUID to, String toName) {
        CompanyState state = party.company();
        ActionResult check = mayorOnly(state, player);
        if (check != null) {
            return check;
        }
        if (to == null || to.equals(player) || !party.members().contains(to)) {
            return ActionResult.fail("town_mayor_member");
        }
        state.town.mayor = to;
        state.town.mayorName = toName;
        return ActionResult.ok("town_new_mayor", toName);
    }

    /** Cambia el impuesto (de 5 en 5, hasta el máximo del nivel). Subirlo enfada a los trabajadores. */
    public ActionResult setTax(Party party, UUID player, int rate, long now) {
        CompanyState state = party.company();
        ActionResult check = mayorOnly(state, player);
        if (check != null) {
            return check;
        }
        int max = maxTax(level(state, now));
        if (rate < 0 || rate > max || rate % 5 != 0) {
            return ActionResult.fail("town_tax_range", max);
        }
        int old = state.town.taxRate;
        state.town.taxRate = rate;
        if (rate != old) {
            for (Companion c : state.companions) {
                if (!c.child && c.profession != Profession.NONE) {
                    c.addMood(rate > old ? -2 : 1, now);
                    c.remember(new Memory(rate > old ? Memory.TAX_UP : Memory.TAX_DOWN, player, now, String.valueOf(rate)));
                }
            }
        }
        return ActionResult.ok("town_tax_set", rate);
    }

    /** El alcalde pasa la tesorería al monedero del dúo. */
    public ActionResult collect(Party party, UUID player) {
        CompanyState state = party.company();
        ActionResult check = mayorOnly(state, player);
        if (check != null) {
            return check;
        }
        long amount = state.town.treasury;
        if (amount <= 0) {
            return ActionResult.fail("town_treasury_empty");
        }
        if (economy.credit(party.wallet(), amount, "village_taxes", state.village == null ? "" : state.village.name(), null)
                != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        state.town.treasury = 0;
        return ActionResult.ok("town_collected", amount);
    }

    /** Préstamo del banco (hace falta banquero y no deber nada): el dinero va al monedero y se devuelve con comisión. */
    public ActionResult loan(Party party, UUID player, long amount, long now) {
        CompanyState state = party.company();
        ActionResult check = mayorOnly(state, player);
        if (check != null) {
            return check;
        }
        if (!hasBanker(state, now)) {
            return ActionResult.fail("town_no_bank");
        }
        if (state.town.debt > 0) {
            return ActionResult.fail("town_in_debt", state.town.debt);
        }
        long max = maxLoan(state, now);
        if (amount <= 0 || amount > max) {
            return ActionResult.fail("town_loan_range", max);
        }
        if (economy.credit(party.wallet(), amount, "village_loan", "", null) != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        long due = amount + Math.round(amount * settings().loanFee);
        state.town.debt = due;
        return ActionResult.ok("town_loan", amount, due);
    }

    /** Devolver al banco desde el monedero ({@code amount} = -1 para todo lo que se pueda). */
    public ActionResult repay(Party party, UUID player, long amount) {
        CompanyState state = party.company();
        if (state.town.debt <= 0) {
            return ActionResult.fail("town_no_debt");
        }
        long pay = amount < 0 ? Math.min(state.town.debt, party.wallet().balance()) : Math.min(amount, state.town.debt);
        if (pay <= 0) {
            return ActionResult.fail("insufficient_funds", state.town.debt);
        }
        EconomyService.Result paid = economy.debit(party.wallet(), pay, "village_repay", "");
        if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", pay - party.wallet().balance());
        }
        if (paid != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        state.town.debt -= pay;
        return ActionResult.ok("town_repaid", pay, state.town.debt);
    }

    // ------------------------------------------------------------------ trabajo, sueldos e impuestos

    /** Apunta trabajo hecho hoy (una cosecha, un tronco, una pieza pescada…). */
    public static void recordWork(Companion c, long day, int units) {
        if (c.workDay != day) {
            c.workDay = day;
            c.workUnits = 0;
        }
        c.workUnits += Math.max(0, units);
    }

    /**
     * Sueldo de un día según el oficio y el trabajo hecho: 3 Carins y uno más por cada 6 tareas, hasta {@code wageCap}.
     * El guardia cobra 8 y 2 más por monstruo; el banquero y el comerciante, 10 fijos. Sin oficio o de niño, nada.
     */
    public int wage(Companion c, int units) {
        if (c.child || c.profession == Profession.NONE) {
            return 0;
        }
        int wage = switch (c.profession) {
            case GUARD -> 8 + units * 2;
            case BANKER, MERCHANT -> 10;
            default -> units <= 0 ? 0 : 3 + units / 6;
        };
        return Math.min(settings().wageCap, wage);
    }

    /** Sueldos (e impuestos) activados en la configuración: solo cuentan desde {@code wagesMinLevel} (3, villa). */
    public boolean wagesEnabled() {
        return settings().wages;
    }

    public boolean wagesActive(CompanyState state, long now) {
        return settings().wages && level(state, now) >= settings().wagesMinLevel;
    }

    /** Lo que deja un día cerrado. */
    public record Payday(long day, long wages, long taxes, long sales, long repaid, boolean closed) {
        static Payday none() {
            return new Payday(0, 0, 0, 0, 0, false);
        }
    }

    /**
     * Cierra el día anterior si ha cambiado el día: paga sueldos, cobra el impuesto a la tesorería (con su tope), devuelve
     * al banco la mitad de lo recaudado si hay deuda y apunta el resumen. Con impuestos altos, los trabajadores pierden
     * ánimo (y algo de corazón si pasan del 20 %); sin impuestos, ganan ánimo.
     */
    public Payday payday(Party party, long day, long now) {
        CompanyState state = party.company();
        Town town = state.town;
        if (town.payday == Long.MIN_VALUE || town.payday > day) {
            town.payday = day;
            return Payday.none();
        }
        if (town.payday == day) {
            return Payday.none();
        }
        long closing = town.payday;
        long wages = 0;
        long taxes = 0;
        boolean paying = wagesActive(state, now);
        for (Companion c : state.companions) {
            int units = c.workDay == closing ? c.workUnits : 0;
            int wage = paying ? wage(c, units) : 0;
            c.lastWage = wage;
            wages += wage;
            if (town.inaugurated()) {
                taxes += wage * (long) town.taxRate / 100;
                if (wage > 0) {
                    if (town.taxRate == 0) {
                        c.addMood(1, now);
                    } else if (town.taxRate > 20) {
                        c.addMood(-2, now);
                        CompanyService.addHearts(c, -1);
                    } else if (town.taxRate > 10) {
                        c.addMood(-1, now);
                    }
                }
            }
            if (c.workDay != day) {
                c.workDay = day;
                c.workUnits = 0;
            }
        }
        long sales = town.salesDay == closing ? town.salesToday : 0;
        long repaid = 0;
        if (town.debt > 0 && taxes > 0) {
            repaid = Math.min(town.debt, taxes / 2);
            town.debt -= repaid;
        }
        long income = taxes - repaid;
        long cap = treasuryCap(state, now);
        town.treasury = Math.min(Math.max(cap, town.treasury), town.treasury + income);
        town.totalTaxes += taxes;
        town.log.add(new Town.DayLog(closing, wages, taxes, sales, repaid));
        while (town.log.size() > Town.LOG_DAYS) {
            town.log.remove(0);
        }
        town.payday = day;
        return new Payday(closing, wages, taxes, sales, repaid, true);
    }

    // ------------------------------------------------------------------ comerciante

    /**
     * Precio (en Carins, con decimales) de {@code count} unidades de un objeto, o 0 si el comerciante no lo compra. Además de
     * su tabla compra los minerales de otros mods ({@link ModMaterials}).
     */
    public double price(String itemId, int count) {
        Double per64 = materials.villagePer64(itemId, settings());
        return per64 == null ? 0 : per64 * count / 64.0;
    }

    /** Lo que puede vender aún hoy el comerciante (en Carins). */
    public long merchantRoom(Party party, long day, long now) {
        Town town = party.company().town;
        long sold = town.salesDay == day ? town.salesToday : 0;
        return Math.max(0, merchantCap(party.company(), now) - sold);
    }

    /** Apunta una venta del comerciante: el dinero va entero a la tesorería (con su tope). */
    public long recordSale(Party party, long day, long carins, long now) {
        CompanyState state = party.company();
        Town town = state.town;
        if (town.salesDay != day) {
            town.salesDay = day;
            town.salesToday = 0;
        }
        long room = merchantRoom(party, day, now);
        long amount = Math.max(0, Math.min(room, carins));
        town.salesToday += amount;
        long cap = treasuryCap(state, now);
        town.treasury = Math.min(Math.max(cap, town.treasury), town.treasury + amount);
        return amount;
    }

    /** Resumen de sueldos de hoy por oficio (para la app): {oficio, trabajadores, tareas}. */
    public static List<String[]> jobs(CompanyState state, long day) {
        List<String[]> rows = new ArrayList<>();
        for (Profession profession : Profession.values()) {
            if (profession == Profession.NONE) {
                continue;
            }
            int workers = 0;
            int units = 0;
            for (Companion c : state.companions) {
                if (c.profession == profession && !c.child) {
                    workers++;
                    units += c.workDay == day ? c.workUnits : 0;
                }
            }
            if (workers > 0) {
                rows.add(new String[]{profession.id(), String.valueOf(workers), String.valueOf(units)});
            }
        }
        return rows;
    }
}
