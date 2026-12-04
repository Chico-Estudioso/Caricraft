package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.client.ClientPhoneState;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.network.PhoneSnapshot.CobbleverseView;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

/**
 * Pestaña Liga del CobbleCentro: la categoría del jugador (nivel máximo, acceso por level cap y campeones), los entrenadores
 * de la semana, qué Pokémon de su equipo valen, la clasificación, los premios por cobrar y la tabla de recompensas.
 */
final class CobbleLeaguePages {
    private static final int[] TIER_COLORS = {0xFFB07A45, 0xFFB8C2CC, 0xFFE6B422, 0xFF7FD1D9, 0xFFB46CFF, 0xFFFF6B6B};
    private static final List<String> TIERS = List.of("bronze", "silver", "gold", "platinum", "master", "champion");

    private final CobbleCentroScreen s;
    boolean showTable;

    CobbleLeaguePages(CobbleCentroScreen screen) {
        this.s = screen;
    }

    static int tierColor(String tier) {
        int i = TIERS.indexOf(tier);
        return TIER_COLORS[Math.max(0, i)];
    }

    private static Component tierName(String tier) {
        return Component.translatable("caricraft.league.tier." + tier);
    }

    static Component reward(PhoneSnapshot.LeagueRewardView r) {
        MutableComponent out = Component.empty();
        if (r.carins() > 0) {
            out.append(Component.translatable("caricraft.league.carins", PhoneText.number(r.carins())));
        }
        if (r.dollars() > 0) {
            if (!out.getString().isEmpty()) {
                out.append(" · ");
            }
            out.append(CobbleCentroScreen.money(r.dollars()));
        }
        for (String item : r.items()) {
            String[] parts = item.split("\\*");
            if (!out.getString().isEmpty()) {
                out.append(" · ");
            }
            out.append(Component.literal((parts.length > 1 ? parts[1] : "1") + "× ")).append(PhoneText.idName(parts[0]));
        }
        return out.getString().isEmpty() ? Component.literal("—") : out;
    }

    int league(CobbleverseView cv, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = CobbleCentroScreen.THEME;
        int top = y;
        PhoneSnapshot.LeagueView l = cv.league();
        y += s.sectionTitle(Component.translatable("caricraft.cc.tab.league"), Component.translatable("caricraft.league.weekly"), x, y, w);
        if (l == null) {
            return y - top + ui.wrapped(Component.translatable("caricraft.league.unavailable"), x, y, w, t.textDim());
        }
        int color = tierColor(l.tier());
        // Categoría
        Component title = tierName(l.tier()).copy().withStyle(ChatFormatting.BOLD)
                .append(Component.translatable("caricraft.league.max_level", l.maxLevel()).withStyle(ChatFormatting.RESET));
        Component status = l.lock().isEmpty()
                ? Component.translatable("caricraft.league.status", l.points(), l.position() == 0 ? "—" : "#" + l.position(), l.battlesLeft())
                : PhoneText.format(ClientPhoneState.snapshot(), l.lock().startsWith("caricraft.") ? l.lock() : "caricraft.result." + l.lock(),
                l.lockArgs());
        int h = Math.max(36, ui.wrappedHeight(status, w - 12) + 22);
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(color, t.card(), 0.3f));
        ui.g.fill(x, y, x + 3, y + h, color);
        ui.text(title, x + 8, y + 5, t.text());
        ui.wrapped(status, x + 8, y + 17, w - 14, l.lock().isEmpty() ? t.textDim() : t.bad());
        y += h + 6;
        // Premios por cobrar
        boolean pending = l.pending().carins() > 0 || l.pending().dollars() > 0 || !l.pending().items().isEmpty();
        if (pending) {
            Component label = Component.translatable("caricraft.league.pending", reward(l.pending()));
            int ph = Math.max(22, ui.wrappedHeight(label, w - 80) + 8);
            ui.round(x, y, x + w, y + ph, PhoneTheme.mix(t.good(), t.card(), 0.25f));
            ui.wrapped(label, x + 6, y + 4, w - 80, t.text());
            ui.button(x + w - 70, y + (ph - 16) / 2, 66, 16, Component.translatable("caricraft.league.claim"), PhoneUi.Style.PRIMARY,
                    () -> s.send(PhoneAction.CV_LEAGUE_CLAIM, ""));
            y += ph + 6;
        }
        // Entrenadores de la semana
        ui.text(Component.translatable("caricraft.league.trainers").withStyle(ChatFormatting.BOLD), x, y, t.text());
        y += 12;
        if (l.winPurse() != null && l.lossPurse() != null) {
            y += ui.wrapped(Component.translatable("caricraft.league.purse", reward(l.winPurse()), reward(l.lossPurse())), x, y, w,
                    CobbleCentroScreen.GOLD) + 3;
        }
        boolean canFight = l.lock().isEmpty() && l.battlesLeft() > 0;
        for (PhoneSnapshot.LeagueTrainerView tr : l.trainers()) {
            y += trainerCard(tr, color, Component.translatable(tr.beaten() ? "caricraft.league.rematch" : "caricraft.league.challenge"),
                    canFight ? (tr.beaten() ? PhoneUi.Style.SECONDARY : PhoneUi.Style.PRIMARY) : PhoneUi.Style.DISABLED,
                    PhoneAction.CV_LEAGUE_CHALLENGE, x, y, w) + 3;
        }
        y += 4;
        // Zona de entrenamiento: sin clasificación, contra todos los de tu categoría
        if (l.training() && l.trainingTrainers() != null && !l.trainingTrainers().isEmpty()) {
            ui.text(Component.translatable("caricraft.league.training").withStyle(ChatFormatting.BOLD), x, y, t.text());
            ui.textRight(Component.translatable("caricraft.league.training_paid", l.trainingPaidLeft(), l.trainingPaidPerDay()), x + w, y,
                    l.trainingPaidLeft() > 0 ? t.textDim() : t.bad());
            y += 12;
            y += ui.wrapped(Component.translatable("caricraft.league.training_help", reward(l.trainingWin()), reward(l.trainingLoss())), x, y,
                    w, t.textDim()) + 4;
            boolean canTrain = l.lock().isEmpty();
            for (PhoneSnapshot.LeagueTrainerView tr : l.trainingTrainers()) {
                y += trainerCard(tr, color, Component.translatable("caricraft.league.train"),
                        canTrain ? PhoneUi.Style.GOOD : PhoneUi.Style.DISABLED, PhoneAction.CV_LEAGUE_TRAIN, x, y, w) + 3;
            }
            y += 4;
        }
        // Tu equipo para esta categoría
        long valid = l.team().stream().filter(PhoneSnapshot.LeagueMonView::eligible).count();
        ui.text(Component.translatable("caricraft.league.team", valid, l.minTeam()).withStyle(ChatFormatting.BOLD), x, y, t.text());
        y += 12;
        for (PhoneSnapshot.LeagueMonView mon : l.team()) {
            Component line = mon.eligible()
                    ? Component.translatable(mon.battleLevel() < mon.level() ? "caricraft.league.mon_scaled" : "caricraft.league.mon_ok",
                    PhoneText.idName(mon.species()), mon.level(), mon.battleLevel())
                    : Component.translatable("caricraft.league.mon_stage", PhoneText.idName(mon.species()), mon.stageMinLevel());
            ui.textClipped(line, x + 4, y, w - 8, mon.eligible() ? t.text() : t.bad());
            y += 11;
        }
        y += 6;
        // Clasificación
        ui.text(Component.translatable("caricraft.league.standings").withStyle(ChatFormatting.BOLD), x, y, t.text());
        y += 12;
        if (l.standings().isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.league.no_standings"), x, y, w, t.textDim()) + 2;
        }
        for (PhoneSnapshot.LeagueStandingView st : l.standings()) {
            ui.round(x, y, x + w, y + 14, st.me() ? PhoneTheme.mix(color, t.card(), 0.35f) : t.card());
            ui.text(Component.literal("#" + st.position() + "  " + st.name()), x + 5, y + 3, st.position() <= 4 ? color : t.text());
            ui.textRight(Component.translatable("caricraft.league.points_wins", st.points(), st.wins()), x + w - 5, y + 3, t.textDim());
            y += 16;
        }
        y += 6;
        // Tabla de recompensas
        ui.button(x, y, w, 16, Component.translatable(showTable ? "caricraft.league.hide_table" : "caricraft.league.show_table"),
                PhoneUi.Style.SECONDARY, () -> showTable = !showTable);
        y += 20;
        if (showTable) {
            for (PhoneSnapshot.LeagueTierView row : l.table()) {
                y += tierRewards(row, row.tier().equals(l.tier()), x, y, w) + 4;
            }
        }
        y += ui.wrapped(Component.translatable("caricraft.league.help", l.minTeam()), x, y, w, t.textDim());
        return y - top;
    }

    /** Tarjeta de un entrenador con su equipo y un botón. */
    private int trainerCard(PhoneSnapshot.LeagueTrainerView tr, int color, Component label, PhoneUi.Style style, PhoneAction action,
                            int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = CobbleCentroScreen.THEME;
        int th = 34;
        ui.round(x, y, x + w, y + th, tr.beaten() && action == PhoneAction.CV_LEAGUE_CHALLENGE ? PhoneTheme.mix(t.good(), t.card(), 0.2f) : t.card());
        ui.textClipped(Component.literal(tr.name()).withStyle(ChatFormatting.BOLD), x + 6, y + 4, w - 84, t.text());
        int ix = x + 6;
        int limit = x + w - 80; // lo que queda a la izquierda del botón
        for (int i = 0; i < tr.team().size(); i++) {
            Component sp = PhoneText.idName(tr.team().get(i));
            int width = 4 + ui.font.width(sp);
            if (ix + width > limit) {
                ui.text(Component.literal("+" + (tr.team().size() - i)), ix, y + 18, t.textDim());
                break;
            }
            ui.text(Component.literal("•"), ix, y + 18, color);
            ui.text(sp, ix + 4, y + 18, t.textDim());
            ix += width + 4;
        }
        String id = tr.id();
        ui.button(x + w - 74, y + 9, 70, 16, label, style, () -> {
            if (style != PhoneUi.Style.DISABLED) {
                s.send(action, id);
            }
        });
        return th;
    }

    private int tierRewards(PhoneSnapshot.LeagueTierView row, boolean mine, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = CobbleCentroScreen.THEME;
        int color = tierColor(row.tier());
        int top = y;
        ui.round(x, y, x + w, y + 14, PhoneTheme.mix(color, t.card(), mine ? 0.45f : 0.25f));
        ui.text(tierName(row.tier()).copy().withStyle(ChatFormatting.BOLD)
                .append(Component.translatable("caricraft.league.max_level", row.maxLevel()).withStyle(ChatFormatting.RESET)), x + 5, y + 3, t.text());
        y += 16;
        y += ui.wrapped(Component.translatable("caricraft.league.table_win", reward(row.win())), x + 4, y, w - 8, t.text()) + 1;
        for (int i = 0; i < row.podium().size(); i++) {
            y += ui.wrapped(Component.translatable("caricraft.league.table_place", i + 1, reward(row.podium().get(i))), x + 4, y, w - 8,
                    i == 0 ? color : t.textDim()) + 1;
        }
        if (!row.tier().equals("bronze")) {
            y += ui.wrapped(Component.translatable("caricraft.league.table_promotion", reward(row.promotion())), x + 4, y, w - 8, t.textDim()) + 1;
        }
        return y - top;
    }
}
