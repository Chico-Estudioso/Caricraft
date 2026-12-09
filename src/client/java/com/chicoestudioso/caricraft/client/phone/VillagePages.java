package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * App Aldea: el gobierno de la aldea del dúo. Se inaugura (y quien lo hace es el alcalde), sube de nivel con vecinos y
 * casas, cobra impuestos sobre los sueldos de los trabajadores, el comerciante vende lo que sobra y, con un banquero,
 * abre la sucursal del banco con préstamos en Carins. En Obras está el planificador de construcciones ({@link PlanPages}).
 */
final class VillagePages {
    static final int PURPLE = 0xFF6A4C93;
    private static final int GOLD = 0xFFE9C46A;
    private static final int BUTTON_H = 13;
    private static final int GAP = 3;
    private static final List<String> TABS = List.of("summary", "builds", "commerce", "defense", "bank", "jobs");
    private static final List<String> TABS_WAGES = List.of("summary", "builds", "commerce", "defense", "taxes", "bank", "jobs");

    private VillagePages() {
    }

    static int village(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        PhoneSnapshot.CompanyView company = snap.company();
        if (company == null || !company.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.company.closed"), x, y, w, t.textDim());
        }
        PhoneSnapshot.TownView town = company.town();
        int top = y;
        if (!town.inaugurated()) {
            Component text = Component.translatable(company.village() == null ? "caricraft.town.not_founded" : "caricraft.town.not_inaugurated",
                    company.village() == null ? "" : company.village().name());
            int h = ui.wrappedHeight(text, w - 30) + 8;
            ui.round(x, y, x + w, y + Math.max(24, h), PhoneTheme.mix(PURPLE, t.card(), 0.3f));
            ui.item("minecraft:lectern", x + 4, y + 4);
            ui.wrapped(text, x + 24, y + 4, w - 30, t.text());
            y += Math.max(24, h) + 4;
            y += ui.wrapped(Component.translatable("caricraft.town.why"), x, y, w, t.textDim());
            if (company.village() != null && company.manage() != null) {
                // Las casas y los puestos se pueden planificar y declarar antes de inaugurarla.
                y += 6;
                ui.text(Component.translatable("caricraft.town.tab.builds").withStyle(ChatFormatting.BOLD), x + 1, y, t.text());
                y += 12;
                y += PlanPages.builds(s, snap, company.manage(), x, y, w);
            }
            return y - top;
        }
        // Pestañas (Tasas solo con los sueldos activados); con más de 5, en dos filas.
        boolean wages = company.commerce() != null && company.commerce().wages();
        List<String> tabs = wages ? TABS_WAGES : TABS;
        if (!tabs.contains(s.townTab)) {
            s.townTab = "summary";
        }
        int perRow = tabs.size() > 6 ? 4 : tabs.size() > 4 ? 3 : tabs.size();
        int tabW = (w - GAP * (perRow - 1)) / perRow;
        for (int i = 0; i < tabs.size(); i++) {
            String tab = tabs.get(i);
            ui.button(x + (i % perRow) * (tabW + GAP), y + (i / perRow) * (BUTTON_H + 2 + GAP), tabW, BUTTON_H + 2,
                    Component.translatable("caricraft.town.tab." + tab),
                    tab.equals(s.townTab) ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> {
                        s.townTab = tab;
                        s.townConfirm = null;
                    });
        }
        y += ((tabs.size() + perRow - 1) / perRow) * (BUTTON_H + 2 + GAP) + 4;
        y += switch (s.townTab) {
            case "commerce" -> CommercePages.commerce(s, snap, company, town, x, y, w);
            case "builds" -> company.manage() == null ? 0 : PlanPages.builds(s, snap, company.manage(), x, y, w);
            case "taxes" -> taxes(s, snap, company, town, x, y, w);
            case "bank" -> bank(s, snap, town, x, y, w);
            case "jobs" -> jobs(s, company, town, x, y, w);
            case "defense" -> defense(s, snap, company, x, y, w);
            default -> summary(s, snap, company, town, x, y, w);
        };
        return y - top;
    }

    private static Component levelName(int level) {
        return Component.translatable("caricraft.town.level." + level);
    }

    private static int card(PhoneUi ui, int x, int y, int w, String icon, Component text, int tint) {
        int h = Math.max(24, ui.wrappedHeight(text, w - 30) + 8);
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(tint, ui.theme.card(), 0.25f));
        ui.item(icon, x + 4, y + 4);
        ui.wrapped(text, x + 24, y + 4, w - 30, ui.theme.text());
        return h + 4;
    }

    private static int summary(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CompanyView company, PhoneSnapshot.TownView town, int x,
                               int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        String name = company.village() == null ? "" : company.village().name();
        ui.round(x, y, x + w, y + 30, PhoneTheme.mix(PURPLE, t.card(), 0.55f));
        ui.item("minecraft:bell", x + 4, y + 7);
        ui.textClipped(Component.literal(name).withStyle(ChatFormatting.BOLD), x + 24, y + 4, w - 28, 0xFFFFFFFF);
        ui.textClipped(Component.translatable("caricraft.town.level_line", levelName(town.level()), "★".repeat(town.level())),
                x + 24, y + 16, w - 28, GOLD);
        y += 34;
        Component info = Component.translatable("caricraft.town.summary", town.mayorName(), PhoneText.dateTime(town.inauguratedAt()).split(" ")[0],
                town.population(), town.adults(), town.beds(), PhoneText.number(town.treasury()), PhoneText.number(town.treasuryCap()));
        y += card(ui, x, y, w, "minecraft:emerald", info, PURPLE);
        PhoneSnapshot.StoreView store = town.store();
        if (store != null) {
            Component text = Component.translatable("caricraft.town.communal", PhoneText.number(store.total()), store.types(), store.percent());
            if (store.offlineWork() && store.offlineDay() != Long.MIN_VALUE) {
                text = text.copy().append("\n").append(Component.translatable("caricraft.town.offline",
                        PhoneText.number(store.offlineCommunal() + store.offlineMarket()), PhoneText.number(store.offlineCommunal()),
                        PhoneText.number(store.offlineMarket())));
            }
            if (store.pending() > 0) {
                text = text.copy().append("\n").append(Component.translatable("caricraft.town.offline_pending", PhoneText.number(store.pending())));
            }
            y += card(ui, x, y, w, "caricraft:communal_chest", text, 0xFFE0B040);
        }
        if (town.level() < 4) {
            y += ui.wrapped(Component.translatable("caricraft.town.next." + (town.level() + 1)), x, y, w, t.textDim()) + 4;
        }
        if (town.mayorIsMe() && !town.partnerName().isEmpty()) {
            boolean confirm = "mayor".equals(s.townConfirm);
            ui.button(x, y, w, BUTTON_H + 2, Component.translatable(confirm ? "caricraft.town.mayor_confirm" : "caricraft.town.mayor_give",
                    town.partnerName()), confirm ? PhoneUi.Style.DANGER : PhoneUi.Style.SECONDARY, () -> {
                if (confirm) {
                    s.townConfirm = null;
                    s.send(PhoneAction.TOWN_MAYOR, "");
                } else {
                    s.townConfirm = "mayor";
                }
            });
            y += BUTTON_H + 6;
        }
        y += ui.wrapped(Component.translatable("caricraft.town.summary_help"), x, y, w, t.textDim());
        return y - top;
    }

    private static int taxes(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CompanyView company, PhoneSnapshot.TownView town, int x, int y,
                             int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        // Impuesto con − y +
        ui.round(x, y, x + w, y + 32, t.card());
        ui.textCentered(Component.literal(town.taxRate() + " %").withStyle(ChatFormatting.BOLD), x + w / 2, y + 5, t.text());
        ui.textCentered(Component.translatable("caricraft.town.tax_max", town.maxTax(), levelName(town.level())), x + w / 2, y + 18, t.textDim());
        boolean mayor = town.mayorIsMe();
        ui.button(x + 4, y + 8, 22, 16, Component.literal("−"), mayor && town.taxRate() > 0 ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                () -> s.send(PhoneAction.TOWN_TAX, String.valueOf(town.taxRate() - 5)));
        ui.button(x + w - 26, y + 8, 22, 16, Component.literal("+"), mayor && town.taxRate() < town.maxTax() ? PhoneUi.Style.SECONDARY
                : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.TOWN_TAX, String.valueOf(town.taxRate() + 5)));
        y += 36;
        Component money = Component.translatable("caricraft.town.treasury_line", PhoneText.number(town.treasury()),
                PhoneText.number(town.treasuryCap()), PhoneText.number(town.estimatedTaxes()));
        y += card(ui, x, y, w, "minecraft:gold_ingot", money, GOLD);
        long can = company.commerce() == null ? town.treasury() : Math.min(town.treasury(), company.commerce().withdrawRoom());
        ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.town.collect", PhoneText.number(can)),
                mayor && can > 0 ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.TOWN_COLLECT, ""));
        y += BUTTON_H + 6;
        if (!mayor) {
            y += ui.wrapped(Component.translatable("caricraft.town.only_mayor", town.mayorName()), x, y, w, t.textDim()) + 4;
        }
        y += ui.wrapped(Component.translatable("caricraft.town.tax_help"), x, y, w, t.textDim()) + 4;
        // Últimos días
        if (!town.log().isEmpty()) {
            ui.text(Component.translatable("caricraft.town.history").withStyle(ChatFormatting.BOLD), x, y, t.text());
            y += 11;
            List<PhoneSnapshot.DayLogView> log = town.log();
            for (int i = log.size() - 1; i >= 0; i--) {
                PhoneSnapshot.DayLogView day = log.get(i);
                Component row = Component.translatable("caricraft.town.history_row", PhoneText.dateTime(day.day() * 86_400_000L).split(" ")[0],
                        day.taxes(), day.wages(), day.sales());
                ui.textClipped(row, x, y, w, t.textDim());
                y += 10;
            }
        }
        return y - top;
    }

    private static int bank(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.TownView town, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        if (!town.bank()) {
            y += card(ui, x, y, w, "minecraft:book", Component.translatable("caricraft.town.bank_closed"), PURPLE);
            return y - top;
        }
        Component status = Component.translatable("caricraft.town.bank_open", PhoneText.number(town.treasury()), PhoneText.number(town.treasuryCap()),
                PhoneText.number(town.maxLoan()), Math.round(town.loanFee() * 100));
        y += card(ui, x, y, w, "minecraft:emerald_block", status, GOLD);
        boolean mayor = town.mayorIsMe();
        if (town.debt() > 0) {
            y += card(ui, x, y, w, "minecraft:paper", Component.translatable("caricraft.town.debt", PhoneText.number(town.debt())), t.bad());
            int bw = (w - GAP) / 2;
            ui.button(x, y, bw, BUTTON_H + 2, Component.translatable("caricraft.town.repay", 100), snap.balance() > 0 ? PhoneUi.Style.SECONDARY
                    : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.TOWN_REPAY, "100"));
            ui.button(x + bw + GAP, y, bw, BUTTON_H + 2, Component.translatable("caricraft.town.repay_all"), snap.balance() > 0
                    ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.TOWN_REPAY, "all"));
            y += BUTTON_H + 6;
        } else {
            ui.text(Component.translatable("caricraft.town.loan_title").withStyle(ChatFormatting.BOLD), x, y, t.text());
            y += 11;
            long[] amounts = {100, 250, 500, 1000, 2000};
            int bw = (w - GAP) / 2;
            int i = 0;
            for (long amount : amounts) {
                if (amount > town.maxLoan()) {
                    continue;
                }
                long due = amount + Math.round(amount * town.loanFee());
                ui.button(x + (i % 2) * (bw + GAP), y + (i / 2) * (BUTTON_H + GAP), bw, BUTTON_H,
                        Component.translatable("caricraft.town.loan", PhoneText.number(amount), PhoneText.number(due)),
                        mayor ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.TOWN_LOAN, String.valueOf(amount)));
                i++;
            }
            y += ((i + 1) / 2) * (BUTTON_H + GAP) + 3;
        }
        y += ui.wrapped(Component.translatable("caricraft.town.bank_help"), x, y, w, t.textDim());
        return y - top;
    }

    private static int jobs(PhoneScreen s, PhoneSnapshot.CompanyView company, PhoneSnapshot.TownView town, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        if (town.jobs().isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.town.no_jobs"), x, y, w, t.textDim()) + 4;
        }
        for (PhoneSnapshot.JobView job : town.jobs()) {
            Profession p = Profession.of(job.profession());
            ui.round(x, y, x + w, y + 22, t.card());
            ui.item(icon(p), x + 3, y + 3);
            ui.textClipped(Component.translatable(p.key()).withStyle(ChatFormatting.BOLD), x + 23, y + 3, w - 26, t.text());
            ui.textClipped(Component.translatable("caricraft.town.job_row", job.workers(), job.units()), x + 23, y + 12, w - 26, t.textDim());
            y += 25;
        }
        y += 2;
        y += card(ui, x, y, w, "minecraft:emerald", Component.translatable("caricraft.town.merchant_line", PhoneText.number(town.salesToday()),
                PhoneText.number(town.merchantCap())), GOLD);
        y += ui.wrapped(Component.translatable("caricraft.town.jobs_help"), x, y, w, t.textDim());
        return y - top;
    }

    static String icon(Profession p) {
        return switch (p) {
            case FARMER -> "minecraft:wheat";
            case LUMBERJACK -> "minecraft:iron_axe";
            case GATHERER -> "minecraft:bundle";
            case FISHER -> "minecraft:fishing_rod";
            case GUARD -> "minecraft:iron_sword";
            case MINER -> "minecraft:iron_pickaxe";
            case MERCHANT -> "minecraft:emerald";
            case BANKER -> "minecraft:book";
            case MILLER -> "caricraft:village_mill";
            case QUARRYMAN -> "minecraft:cobblestone";
            case NURSERY -> "cobblemon:poke_ball";
            case HUNTER -> "minecraft:bow";
            case APRICORN -> "cobblemon:red_apricorn";
            case CROUPIER -> "caricraft:club_terminal";
            case NONE -> "minecraft:bread";
        };
    }

    // ------------------------------------------------------------------ defensa

    private static int defense(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CompanyView company, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        PhoneSnapshot.DefenseView d = company.defense();
        if (d == null) {
            return 0;
        }
        int red = 0xFFB5179E;
        Component raid = d.raidActive() ? Component.translatable("caricraft.defense.raid_now", d.raidWaves(), d.raidDeaths())
                : d.raidNext() ? Component.translatable("caricraft.defense.raid_next")
                : Component.translatable("caricraft.defense.raid_in", d.nightsUntilRaid());
        y += card(ui, x, y, w, "minecraft:bell", raid, d.raidActive() || d.raidNext() ? red : PURPLE);
        if (d.lastRaidDay() >= 0) {
            y += ui.wrapped(Component.translatable(d.lastRaidWon() ? (d.lastRaidFlawless() ? "caricraft.defense.last_flawless"
                    : "caricraft.defense.last_won") : "caricraft.defense.last_lost"), x, y, w, d.lastRaidWon() ? t.good() : t.bad()) + 4;
        }
        // Curar a todos
        Component heal = d.healCost() > 0 ? Component.translatable("caricraft.defense.heal", PhoneText.number(d.healCost()))
                : Component.translatable("caricraft.defense.heal_none");
        ui.button(x, y, w, BUTTON_H + 2, heal, d.healCost() > 0 && snap.balance() >= d.healCost() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                () -> s.send(PhoneAction.TOWN_HEAL, ""));
        y += BUTTON_H + 6;
        // Aldeanos: vida, equipo y caídos
        ui.text(Component.translatable("caricraft.defense.villagers").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        for (PhoneSnapshot.DefenderView v : d.defenders()) {
            Component status = v.fallen() ? Component.translatable(PhoneText.gendered("caricraft.defense.fallen", v.female()), v.where())
                    : !v.loaded() ? Component.translatable("caricraft.defense.far")
                    : Component.translatable(v.defending() ? "caricraft.defense.defending" : v.equipped() ? "caricraft.defense.equipped"
                    : "caricraft.defense.unequipped");
            int h = 22;
            ui.round(x, y, x + w, y + h, v.fallen() ? PhoneTheme.mix(t.bad(), t.card(), 0.2f) : t.card());
            ui.textClipped(Component.literal(v.name()).withStyle(ChatFormatting.BOLD), x + 4, y + 3, w / 2, t.text());
            ui.textClipped(status, x + 4, y + 12, w - 8, v.fallen() ? t.bad() : v.equipped() ? t.good() : t.textDim());
            if (v.loaded() && !v.fallen() && v.maxHp() > 0) {
                ui.progressBar(x + w / 2 + 4, y + 5, w / 2 - 10, Math.round(v.hp()), Math.round(v.maxHp()),
                        v.hp() <= 2 ? t.bad() : v.hp() < v.maxHp() / 2 ? t.warn() : t.good());
            }
            y += h + 2;
        }
        y += 4;
        // Construcciones: cementerio
        ui.text(Component.translatable("caricraft.defense.buildings").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        for (PhoneSnapshot.BuildingView b : d.buildings()) {
            Component line = Component.translatable(b.ok() ? "caricraft.defense.building_ok" : "caricraft.defense.building_ruined",
                    Component.translatable("caricraft.building." + b.type()), b.x() + ", " + b.y() + ", " + b.z());
            y += ui.wrapped(line, x + 4, y, w - 8, b.ok() ? t.text() : t.bad()) + 2;
        }
        ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.defense.declare_graveyard"), PhoneUi.Style.SECONDARY,
                () -> {
                    s.townTab = "builds";
                    s.send(PhoneAction.TOWN_PLAN, "start", "graveyard");
                });
        y += BUTTON_H + 5;
        y += ui.wrapped(Component.translatable("caricraft.defense.help"), x, y, w, t.textDim());
        return y - top;
    }
}
