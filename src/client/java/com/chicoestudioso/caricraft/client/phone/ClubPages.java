package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.client.club.ClubBattleScreen;
import com.chicoestudioso.caricraft.client.club.ClubText;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

/**
 * App Club (casino de la aldea): la cartelera del día con sus cuotas y apuestas, los entrenadores del club (equipo,
 * entrenamiento y recomendaciones) y los vecinos que se pueden apuntar. El servidor decide todo; aquí solo se pinta.
 */
final class ClubPages {
    private static final int RED = 0xFF7F1D1D;
    private static final int GOLD = 0xFFD4A017;
    private static final int BUTTON_H = 13;
    private static final int GAP = 4;
    private static final List<String> TABS = List.of("card", "trainers", "join");

    private ClubPages() {
    }

    static int club(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        PhoneSnapshot.ClubView v = snap.club();
        if (v == null || "disabled".equals(v.status())) {
            return ui.wrapped(Component.translatable("caricraft.club.disabled"), x, y, w, t.textDim());
        }
        // Un combate nuevo: se abre el visor (solo si lo ha pedido este teléfono).
        if (v.last() != null && s.clubAwaitReplay && v.last().id() != s.clubSeenReplay) {
            s.clubAwaitReplay = false;
            s.clubSeenReplay = v.last().id();
            Minecraft.getInstance().setScreen(new ClubBattleScreen(s, v.last()));
        }
        if (v.last() != null && s.clubSeenReplay < 0) {
            s.clubSeenReplay = v.last().id();
        }

        // Cabecera: estado del casino
        boolean open = "open".equals(v.status());
        Component head = open ? Component.translatable("caricraft.club.open", PhoneText.number(v.minBet()), PhoneText.number(v.maxBet()))
                : Component.translatable("caricraft.club.closed." + v.status(), v.minLevel(), v.townLevel());
        int hh = Math.max(26, ui.wrappedHeight(head, w - 30) + 8);
        ui.round(x, y, x + w, y + hh, PhoneTheme.mix(open ? RED : 0xFF555555, t.card(), 0.45f));
        ui.item("caricraft:club_terminal", x + 4, y + 4);
        ui.wrapped(head, x + 24, y + 4, w - 30, t.text());
        y += hh + 4;
        if (!open) {
            y += ui.wrapped(Component.translatable("caricraft.club.how"), x, y, w, t.textDim()) + 4;
            return y - top;
        }
        if (v.battles() > 0) {
            Component totals = Component.translatable("caricraft.club.totals", v.battles(), PhoneText.number(v.totalBet()),
                    PhoneText.number(v.totalWon()));
            y += ui.wrapped(totals, x, y, w, t.textDim()) + 4;
        }

        // Pestañas
        int tabW = (w - GAP * (TABS.size() - 1)) / TABS.size();
        for (int i = 0; i < TABS.size(); i++) {
            String tab = TABS.get(i);
            ui.button(x + i * (tabW + GAP), y, tabW, BUTTON_H + 2, Component.translatable("caricraft.club.tab." + tab),
                    tab.equals(s.clubTab) ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> {
                        s.clubTab = tab;
                        s.clubBetMatch = -1;
                        s.clubPickTrainer = null;
                    });
        }
        y += BUTTON_H + 2 + 6;
        y += switch (s.clubTab) {
            case "trainers" -> trainers(s, snap, v, x, y, w);
            case "join" -> join(s, v, x, y, w);
            default -> card(s, snap, v, x, y, w);
        };
        return y - top;
    }

    // ------------------------------------------------------------------ cartelera

    private static int card(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ClubView v, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        if (v.card().isEmpty()) {
            Component why = Component.translatable(v.trainers().isEmpty() ? "caricraft.club.card.no_trainers" : "caricraft.club.card.no_teams");
            return ui.wrapped(why, x, y, w, t.textDim());
        }
        y += ui.wrapped(Component.translatable("caricraft.club.card.help"), x, y, w, t.textDim()) + 4;
        if (v.last() != null) {
            ui.button(x, y, w, BUTTON_H, Component.translatable("caricraft.club.replay"), PhoneUi.Style.SECONDARY,
                    () -> Minecraft.getInstance().setScreen(new ClubBattleScreen(s, v.last())));
            y += BUTTON_H + 5;
        }
        for (PhoneSnapshot.ClubMatchView m : v.card()) {
            y += match(s, snap, v, m, x, y, w) + 4;
        }
        return y - top;
    }

    private static int match(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ClubView v, PhoneSnapshot.ClubMatchView m, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        int inner = w - 8;
        // Calcula el alto pintando en dos pasadas: primero se mide.
        MutableComponent home = Component.literal(m.trainerName()).withStyle(ChatFormatting.BOLD)
                .append(Component.translatable("caricraft.club.level", m.trainerLevel()).withStyle(ChatFormatting.GRAY));
        MutableComponent away = Component.literal(m.rivalName()).withStyle(ChatFormatting.BOLD)
                .append(Component.literal(" · ").append(Component.translatable("caricraft.club.rival_club." + m.rivalClub()))
                        .withStyle(ChatFormatting.GRAY))
                .append(Component.translatable("caricraft.club.level", m.rivalLevel()).withStyle(ChatFormatting.GRAY));
        Component homeTeam = ClubText.team(m.home());
        Component awayTeam = ClubText.team(m.away());
        int h = 4 + ui.wrappedHeight(home, inner) + ui.wrappedHeight(homeTeam, inner) + 12 + ui.wrappedHeight(away, inner)
                + ui.wrappedHeight(awayTeam, inner) + 4;
        boolean betting = s.clubBetMatch == m.index() && m.winner() < 0;
        h += m.winner() >= 0 ? 14 : betting ? 2 * (BUTTON_H + 3) + 12 : BUTTON_H + 4;
        ui.round(x, y, x + w, y + h, t.card());
        int cy = y + 4;
        cy += ui.wrapped(home, x + 4, cy, inner, t.text());
        cy += ui.wrapped(homeTeam, x + 4, cy, inner, t.textDim());
        Component vs = Component.translatable("caricraft.club.vs").withStyle(ChatFormatting.BOLD);
        ui.text(vs, x + 4, cy + 2, GOLD);
        ui.text(Component.translatable("caricraft.club.odds", ClubText.odds(m.oddsHome()), ClubText.odds(m.oddsAway())),
                x + 10 + ui.font.width(vs), cy + 2, t.textDim());
        cy += 12;
        cy += ui.wrapped(away, x + 4, cy, inner, t.text());
        cy += ui.wrapped(awayTeam, x + 4, cy, inner, t.textDim());
        cy += 3;
        if (m.winner() >= 0) {
            String winner = m.winner() == 0 ? m.trainerName() : m.rivalName();
            Component result = m.bet() <= 0 ? Component.translatable("caricraft.club.result.watched", winner)
                    : m.payout() > 0 ? Component.translatable("caricraft.club.result.won", winner, PhoneText.number(m.payout()))
                    : Component.translatable("caricraft.club.result.lost", winner, PhoneText.number(m.bet()));
            ui.text(result, x + 4, cy, m.payout() > 0 ? 0xFF2E9E5B : m.bet() > 0 ? 0xFFC0392B : t.textDim());
        } else if (betting) {
            bet(s, snap, v, m, x + 4, cy, inner);
        } else {
            int bw = (inner - 2 * GAP) / 3;
            ui.button(x + 4, cy, bw, BUTTON_H, Component.translatable("caricraft.club.bet_home"), PhoneUi.Style.PRIMARY, () -> {
                s.clubBetMatch = m.index();
                s.clubBetSide = "home";
                s.clubBetAmount = Math.max(v.minBet(), Math.min(100, v.maxBet()));
            });
            ui.button(x + 4 + bw + GAP, cy, bw, BUTTON_H, Component.translatable("caricraft.club.bet_away"), PhoneUi.Style.SECONDARY, () -> {
                s.clubBetMatch = m.index();
                s.clubBetSide = "away";
                s.clubBetAmount = Math.max(v.minBet(), Math.min(100, v.maxBet()));
            });
            ui.button(x + 4 + 2 * (bw + GAP), cy, bw, BUTTON_H, Component.translatable("caricraft.club.watch"), PhoneUi.Style.SECONDARY, () -> {
                s.clubAwaitReplay = true;
                s.send(PhoneAction.CLUB_PLAY, String.valueOf(m.index()), "");
            });
        }
        return h;
    }

    /** Selector de la apuesta: cantidad y confirmar. */
    private static void bet(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ClubView v, PhoneSnapshot.ClubMatchView m, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        boolean home = "home".equals(s.clubBetSide);
        int odds = home ? m.oddsHome() : m.oddsAway();
        long amount = Math.max(v.minBet(), Math.min(v.maxBet(), s.clubBetAmount));
        s.clubBetAmount = amount;
        Component line = Component.translatable("caricraft.club.bet_line", home ? m.trainerName() : m.rivalName(), PhoneText.number(amount),
                PhoneText.number(amount * odds / 100));
        ui.text(line, x, y, t.text());
        y += 12;
        long[] steps = {-100, -10, 10, 100};
        int bw = (w - GAP * 4) / 5;
        for (int i = 0; i < steps.length; i++) {
            long step = steps[i];
            ui.button(x + i * (bw + GAP), y, bw, BUTTON_H, Component.literal((step > 0 ? "+" : "") + step), PhoneUi.Style.SECONDARY,
                    () -> s.clubBetAmount = Math.max(v.minBet(), Math.min(v.maxBet(), s.clubBetAmount + step)));
        }
        ui.button(x + 4 * (bw + GAP), y, bw, BUTTON_H, Component.translatable("caricraft.club.max"), PhoneUi.Style.SECONDARY,
                () -> s.clubBetAmount = Math.min(v.maxBet(), Math.max(v.minBet(), snap.balance())));
        y += BUTTON_H + 3;
        int half = (w - GAP) / 2;
        boolean afford = snap.balance() >= amount;
        ui.button(x, y, half, BUTTON_H, Component.translatable("caricraft.club.confirm_bet"), afford ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                () -> {
                    s.clubAwaitReplay = true;
                    s.clubBetMatch = -1;
                    s.send(PhoneAction.CLUB_PLAY, String.valueOf(m.index()), s.clubBetSide + ":" + s.clubBetAmount + ":" + odds);
                });
        ui.button(x + half + GAP, y, half, BUTTON_H, Component.translatable("gui.cancel"), PhoneUi.Style.SECONDARY, () -> s.clubBetMatch = -1);
    }

    // ------------------------------------------------------------------ entrenadores

    private static int trainers(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ClubView v, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        if (v.trainers().isEmpty()) {
            return ui.wrapped(Component.translatable("caricraft.club.no_trainers"), x, y, w, t.textDim());
        }
        y += ui.wrapped(Component.translatable("caricraft.club.trainers.help"), x, y, w, t.textDim()) + 4;
        for (PhoneSnapshot.ClubTrainerView tr : v.trainers()) {
            if (tr.id().equals(s.clubPickTrainer)) {
                y += picker(s, v, tr, x, y, w) + 4;
                continue;
            }
            int inner = w - 8;
            Component name = Component.literal(tr.name()).withStyle(ChatFormatting.BOLD)
                    .append(Component.translatable("caricraft.club.level", tr.level()).withStyle(ChatFormatting.GRAY))
                    .append(Component.translatable("caricraft.club.record", tr.wins(), tr.losses()).withStyle(ChatFormatting.GRAY));
            int rows = 3;
            int h = 4 + ui.wrappedHeight(name, inner) + rows * (BUTTON_H + 2) + 4 + BUTTON_H + 4;
            ui.round(x, y, x + w, y + h, t.card());
            int cy = y + 4;
            cy += ui.wrapped(name, x + 4, cy, inner, t.text());
            for (int slot = 0; slot < rows; slot++) {
                PhoneSnapshot.ClubMonView mon = slot < tr.team().size() ? tr.team().get(slot) : null;
                Component label = mon == null ? Component.translatable("caricraft.club.empty_slot") : ClubText.mon(mon);
                final int pick = slot;
                ui.button(x + 4, cy, inner, BUTTON_H, label, mon == null ? PhoneUi.Style.SECONDARY : PhoneUi.Style.GOOD, () -> {
                    s.clubPickTrainer = tr.id();
                    s.clubPickSlot = Math.min(pick, tr.team().size());
                });
                cy += BUTTON_H + 2;
            }
            cy += 2;
            int bw = (inner - GAP) / 2;
            Component train = tr.trainedToday() ? Component.translatable("caricraft.club.trained_today")
                    : Component.translatable("caricraft.club.train", PhoneText.number(tr.trainCost()));
            ui.button(x + 4, cy, bw, BUTTON_H, train, tr.trainedToday() || snap.balance() < tr.trainCost() ? PhoneUi.Style.DISABLED
                    : PhoneUi.Style.PRIMARY, () -> s.send(PhoneAction.CLUB_TRAIN, tr.id()));
            ui.button(x + 4 + bw + GAP, cy, bw, BUTTON_H, Component.translatable("caricraft.club.leave"), PhoneUi.Style.DANGER,
                    () -> s.send(PhoneAction.CLUB_LEAVE, tr.id()));
            y += h + 4;
        }
        return y - top;
    }

    /** Lista de especies capturadas por el dúo para recomendar en un hueco del equipo. */
    private static int picker(PhoneScreen s, PhoneSnapshot.ClubView v, PhoneSnapshot.ClubTrainerView tr, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        ui.round(x, y, x + w, y + 18, PhoneTheme.mix(RED, t.card(), 0.3f));
        ui.text(Component.translatable("caricraft.club.recommend_for", tr.name(), s.clubPickSlot + 1).withStyle(ChatFormatting.BOLD), x + 4,
                y + 5, t.text());
        y += 22;
        int half = (w - GAP) / 2;
        boolean filled = s.clubPickSlot < tr.team().size();
        ui.button(x, y, half, BUTTON_H, Component.translatable("caricraft.club.remove"), filled ? PhoneUi.Style.DANGER : PhoneUi.Style.DISABLED,
                () -> {
                    s.send(PhoneAction.CLUB_RECOMMEND, tr.id(), s.clubPickSlot + ":");
                    s.clubPickTrainer = null;
                });
        ui.button(x + half + GAP, y, half, BUTTON_H, Component.translatable("gui.back"), PhoneUi.Style.SECONDARY, () -> s.clubPickTrainer = null);
        y += BUTTON_H + 4;
        if (v.known().isEmpty()) {
            return y - top + ui.wrapped(Component.translatable("caricraft.club.no_known"), x, y, w, t.textDim());
        }
        y += ui.wrapped(Component.translatable("caricraft.club.recommend_help"), x, y, w, t.textDim()) + 3;
        int cols = 2;
        int bw = (w - GAP) / cols;
        int i = 0;
        for (String species : v.known()) {
            boolean inTeam = tr.team().stream().anyMatch(m -> bare(m.species()).equals(bare(species)));
            int bx = x + (i % cols) * (bw + GAP);
            int by = y + (i / cols) * (BUTTON_H + 2);
            ui.button(bx, by, bw, BUTTON_H, PhoneText.idName(species), inTeam ? PhoneUi.Style.DISABLED : PhoneUi.Style.SECONDARY, () -> {
                s.send(PhoneAction.CLUB_RECOMMEND, tr.id(), s.clubPickSlot + ":" + species);
                s.clubPickTrainer = null;
            });
            i++;
        }
        y += ((i + cols - 1) / cols) * (BUTTON_H + 2);
        return y - top;
    }

    private static String bare(String species) {
        return species.startsWith("cobblemon:") ? species.substring("cobblemon:".length()) : species;
    }

    // ------------------------------------------------------------------ apuntarse

    private static int join(PhoneScreen s, PhoneSnapshot.ClubView v, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += ui.wrapped(Component.translatable("caricraft.club.join.help", v.trainers().size(), v.maxTrainers()), x, y, w, t.textDim()) + 4;
        if (v.candidates().isEmpty()) {
            return y - top + ui.wrapped(Component.translatable("caricraft.club.join.none"), x, y, w, t.textDim());
        }
        boolean full = v.trainers().size() >= v.maxTrainers();
        for (PhoneSnapshot.ClubCandidateView c : v.candidates()) {
            Component join = Component.translatable("caricraft.club.join");
            int bw = ui.buttonWidth(join);
            ui.round(x, y, x + w, y + 18, t.card());
            ui.text(Component.literal(c.name()), x + 4, y + 5, t.text());
            ui.button(x + w - bw - 4, y + 2, bw, BUTTON_H, join, full ? PhoneUi.Style.DISABLED : PhoneUi.Style.PRIMARY,
                    () -> s.send(PhoneAction.CLUB_ENROLL, c.id()));
            y += 21;
        }
        return y - top;
    }
}
