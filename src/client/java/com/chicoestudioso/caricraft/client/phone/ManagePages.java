package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * App Cari &amp; Company: la gestión de la aldea. Vecinos (oficio con su puesto, herramienta, casa, convocar y equipo) y
 * construcciones (declararlas donde estás, ampliarlas, su capacidad y quién trabaja en ellas). El servidor lo comprueba
 * todo.
 */
final class ManagePages {
    static final int BROWN = 0xFF8D6E63;
    private static final int BUTTON_H = 13;
    private static final int GAP = 3;

    private ManagePages() {
    }

    static int manage(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        PhoneSnapshot.CompanyView company = snap.company();
        if (company == null || !company.enabled() || company.manage() == null) {
            return ui.wrapped(Component.translatable("caricraft.company.closed"), x, y, w, t.textDim());
        }
        int top = y;
        if (company.village() == null) {
            // Sin aldea solo está el mercader extranjero: es la forma de sacar Carins con lo que se mina desde el principio.
            y += ForeignPages.merchant(s, snap, x, y, w);
            y += ui.wrapped(Component.translatable("caricraft.manage.no_village_merchant"), x, y + 2, w, t.textDim()) + 6;
            return y - top;
        }
        PhoneSnapshot.ManageView m = company.manage();
        List<String> tabs = m.recruitment() ? List.of("residents", "places", "board", "merchant") : List.of("residents", "places", "merchant");
        int tabW = (w - GAP * (tabs.size() - 1)) / tabs.size();
        for (int i = 0; i < tabs.size(); i++) {
            String tab = tabs.get(i);
            ui.button(x + i * (tabW + GAP), y, tabW, BUTTON_H + 2, Component.translatable("caricraft.manage.tab." + tab),
                    tab.equals(s.manageTab) ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> {
                        s.manageTab = tab;
                        s.manageFocus = null;
                    });
        }
        y += BUTTON_H + 7;
        y += switch (s.manageTab) {
            case "places" -> places(s, snap, m, x, y, w);
            case "board" -> board(s, snap, m, x, y, w);
            case "merchant" -> ForeignPages.merchant(s, snap, x, y, w);
            default -> residents(s, snap, m, x, y, w);
        };
        return y - top;
    }

    // ------------------------------------------------------------------ tablón «Buscan aldea»

    private static int board(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ManageView m, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += ui.wrapped(Component.translatable("caricraft.manage.board_help"), x, y, w, t.textDim()) + 5;
        if (m.candidates().isEmpty()) {
            y += ui.wrapped(Component.translatable(m.room() <= 0 ? "caricraft.manage.board_full" : "caricraft.manage.board_empty"), x, y, w,
                    t.textDim()) + 5;
        }
        for (PhoneSnapshot.CandidateView c : m.candidates()) {
            boolean coming = "coming".equals(c.state());
            Component wish = "none".equals(c.wish()) ? Component.translatable("caricraft.manage.wish_any")
                    : Component.translatable("caricraft.manage.wish", Component.translatable(PhoneText.gendered(Profession.of(c.wish()).key(), c.female())));
            Component likes = c.revealed().isEmpty() ? Component.translatable("caricraft.manage.likes_unknown")
                    : Component.translatable("caricraft.manage.likes", String.join(", ", c.revealed().stream()
                    .map(id -> Component.translatable("caricraft.recruit.topic." + id).getString()).toList()));
            Component status = coming ? Component.translatable("caricraft.manage.coming", PhoneText.remaining(c.arriveIn() * 50))
                    : Component.translatable("caricraft.manage.candidate_status", c.talksLeft(), c.daysLeft());
            int h = 60;
            Component write = Component.translatable("caricraft.manage.write");
            int bw = ui.buttonWidth(write);
            ui.round(x, y, x + w, y + h, coming ? PhoneTheme.mix(t.good(), t.card(), 0.25f) : t.card());
            face(ui, c.seed(), c.female(), x + 4, y + 4, 20);
            ui.textClipped(Component.literal(c.name()).withStyle(ChatFormatting.BOLD).append(" · ")
                    .append(Component.translatable(PhoneText.gendered("caricraft.company.personality." + c.personality(), c.female()))),
                    x + 28, y + 4, w - 36 - bw, t.text());
            ui.textClipped(wish, x + 28, y + 14, w - 36 - bw, t.textDim());
            ui.button(x + w - bw - 4, y + 5, bw, BUTTON_H + 2, write, PhoneUi.Style.PRIMARY, () -> {
                s.navigate(PhonePage.CARICHAT);
                s.selectChat(c.id());
            });
            ui.textClipped(likes, x + 4, y + 28, w - 8, c.revealed().isEmpty() ? t.textDim() : t.text());
            ui.progressBar(x + 4, y + 40, w - 34, c.interest(), 100, coming ? t.good() : BROWN);
            ui.textRight(Component.literal(c.interest() + "%"), x + w - 4, y + 38, t.textDim());
            ui.textClipped(status, x + 4, y + 48, w - 8, coming ? t.good() : t.textDim());
            y += h + 3;
        }
        y += 3;
        ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.manage.ad", PhoneText.number(m.adCost())),
                m.room() > 0 && snap.balance() >= m.adCost() ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                () -> s.send(PhoneAction.RECRUIT_AD, ""));
        y += BUTTON_H + 5;
        y += ui.wrapped(Component.translatable("caricraft.manage.ad_help", m.room()), x, y, w, t.textDim());
        return y - top;
    }

    /** Cara de la skin de un vecino o candidato. */
    static void face(PhoneUi ui, long seed, boolean female, int x, int y, int size) {
        ui.round(x - 1, y - 1, x + size + 1, y + size + 1, PhoneTheme.mix(BROWN, ui.theme.card(), 0.5f));
        net.minecraft.resources.ResourceLocation skin = com.chicoestudioso.caricraft.client.company.CompanionSkins.texture(seed, female,
                Profession.NONE, 0);
        ui.g.blit(skin, x, y, size, size, 8, 8, 8, 8, 64, 64);
        ui.g.blit(skin, x, y, size, size, 40, 8, 8, 8, 64, 64);
    }

    // ------------------------------------------------------------------ vecinos

    private static int residents(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ManageView m, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        if (m.residents().isEmpty()) {
            return ui.wrapped(Component.translatable("caricraft.manage.no_residents"), x, y, w, t.textDim());
        }
        for (PhoneSnapshot.ResidentView r : m.residents()) {
            boolean open = r.id().equals(s.manageFocus);
            Profession p = Profession.of(r.profession());
            Component job = Component.translatable(PhoneText.gendered(p.key(), r.female()));
            Component place = r.workplace().isEmpty() ? Component.empty()
                    : Component.translatable(r.workplaceOk() ? "caricraft.manage.place_ok" : "caricraft.manage.place_missing",
                    Component.translatable("caricraft.building." + r.workplace()));
            Component tool = switch (r.toolState()) {
                case "ok" -> Component.translatable("caricraft.manage.tool_ok", Component.translatable("caricraft.manage.toolkind." + r.tool()));
                case "missing" -> Component.translatable("caricraft.manage.tool_missing", Component.translatable("caricraft.manage.toolkind." + r.tool()));
                case "unknown" -> Component.translatable("caricraft.manage.tool_unknown");
                default -> Component.empty();
            };
            Component home = Component.translatable(r.home().isEmpty() ? "caricraft.manage.homeless" : "caricraft.manage.has_home");
            Component work = place.copy().append(place.getString().isEmpty() || tool.getString().isEmpty() ? "" : " · ").append(tool);
            boolean workLine = !work.getString().isEmpty();
            int h = workLine ? 34 : 24;
            ui.round(x, y, x + w, y + h, open ? PhoneTheme.mix(BROWN, t.card(), 0.35f) : t.card());
            ui.item(VillagePages.icon(p), x + 4, y + 4);
            ui.textClipped(Component.literal(r.name()).withStyle(ChatFormatting.BOLD).append(" · ").append(job), x + 24, y + 4, w - 28, t.text());
            if (workLine) {
                ui.textClipped(work, x + 24, y + 14, w - 28,
                        !r.workplaceOk() && !r.workplace().isEmpty() || "missing".equals(r.toolState()) ? t.bad() : t.textDim());
            }
            ui.textClipped(home, x + 24, y + h - 10, w - 28, r.home().isEmpty() ? t.warn() : t.good());
            ui.hit(x, y, x + w, y + h, () -> s.manageFocus = open ? null : r.id());
            y += h + 3;
            if (open) {
                y += detail(s, m, r, x, y, w) + 4;
            }
        }
        return y - top;
    }

    private static int detail(PhoneScreen s, PhoneSnapshot.ManageView m, PhoneSnapshot.ResidentView r, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        // Oficio: solo los que tienen su construcción declarada (y los de CobbleCari, con Cobblemon).
        ui.text(Component.translatable("caricraft.manage.job").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        int cols = 2;
        int bw = (w - GAP) / cols;
        int i = 0;
        for (Profession p : Profession.values()) {
            if (p.cobblemon() && !m.cobblemon()) {
                continue;
            }
            var place = com.chicoestudioso.caricraft.core.company.BuildingType.workplaceOf(p);
            boolean available = place == null || m.places().stream().anyMatch(b -> b.ok() && b.type().equals(place.id()));
            boolean current = p.id().equals(r.profession());
            int bx = x + (i % cols) * (bw + GAP);
            int by = y + (i / cols) * (BUTTON_H + 3);
            ui.button(bx, by, bw, BUTTON_H, Component.translatable(PhoneText.gendered(p.key(), r.female())),
                    current ? PhoneUi.Style.GOOD : available ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.COMPANY_JOB, r.id(), p.id()));
            i++;
        }
        y += ((i + cols - 1) / cols) * (BUTTON_H + 3) + 2;
        y += ui.wrapped(Component.translatable("caricraft.manage.job_help"), x, y, w, t.textDim()) + 4;
        // Casa
        ui.text(Component.translatable("caricraft.manage.home").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        if (m.beds().isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.manage.no_beds"), x, y, w, t.textDim()) + 4;
        }
        for (PhoneSnapshot.BedView bed : m.beds()) {
            boolean mine = bed.key().equals(r.home());
            boolean taken = !bed.owner().isEmpty() && !mine;
            Component label = Component.translatable(mine ? "caricraft.manage.bed_mine" : taken ? "caricraft.manage.bed_taken" : "caricraft.manage.bed_free",
                    bed.x() + ", " + bed.y() + ", " + bed.z(), bed.owner());
            ui.button(x, y, w, BUTTON_H, label, mine ? PhoneUi.Style.GOOD : taken ? PhoneUi.Style.DISABLED : PhoneUi.Style.SECONDARY,
                    () -> s.send(PhoneAction.COMPANY_HOME, r.id(), mine ? "" : bed.key()));
            y += BUTTON_H + 3;
        }
        y += 3;
        int half = (w - GAP) / 2;
        ui.button(x, y, half, BUTTON_H + 2, Component.translatable("caricraft.manage.summon"), r.loaded() && !r.injured()
                ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.COMPANY_SUMMON, r.id(), ""));
        ui.button(x + half + GAP, y, w - half - GAP, BUTTON_H + 2, Component.translatable("caricraft.manage.equipment"),
                r.loaded() && !r.injured() ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.COMPANY_EQUIP, r.id(), ""));
        y += BUTTON_H + 6;
        return y - top;
    }

    // ------------------------------------------------------------------ construcciones

    private static int places(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ManageView m, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        if (m.places().isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.manage.no_places"), x, y, w, t.textDim()) + 4;
        }
        for (PhoneSnapshot.PlaceView p : m.places()) {
            Component name = Component.translatable("caricraft.building." + p.type()).withStyle(ChatFormatting.BOLD);
            var kind = com.chicoestudioso.caricraft.core.company.BuildingType.byId(p.type());
            boolean hasWorkers = kind != null && kind.worker() != null;
            Component line = Component.translatable(hasWorkers ? "caricraft.manage.place_line" : "caricraft.manage.place_line_plain",
                    p.x() + ", " + p.y() + ", " + p.z(), p.size(), p.radius(), p.capacity(),
                    Component.translatable("caricraft.manage.capacity." + p.type()), p.workers());
            Component expand = p.expandCost() > 0 ? Component.translatable("caricraft.manage.expand", PhoneText.number(p.expandCost()))
                    : Component.translatable("caricraft.manage.expand_max");
            int bw = ui.buttonWidth(expand);
            int tw = w - bw - 12;
            int h = Math.max(26, ui.wrappedHeight(line, tw) + 16);
            ui.round(x, y, x + w, y + h, p.ok() ? t.card() : PhoneTheme.mix(t.bad(), t.card(), 0.2f));
            ui.textClipped(name, x + 4, y + 4, tw, t.text());
            ui.wrapped(p.ok() ? line : Component.translatable("caricraft.manage.ruined").append(" · ").append(line), x + 4, y + 14, tw,
                    p.ok() ? t.textDim() : t.bad());
            ui.button(x + w - bw - 4, y + (h - BUTTON_H) / 2, bw, BUTTON_H, expand,
                    p.expandCost() > 0 && snap.balance() >= p.expandCost() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.TOWN_EXPAND, p.key(), ""));
            y += h + 3;
        }
        y += 4;
        ui.text(Component.translatable("caricraft.manage.declare").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        y += ui.wrapped(Component.translatable("caricraft.manage.declare_help"), x, y, w, t.textDim()) + 4;
        int cols = 2;
        int bw = (w - GAP) / cols;
        for (int i = 0; i < m.types().size(); i++) {
            String type = m.types().get(i);
            ui.button(x + (i % cols) * (bw + GAP), y + (i / cols) * (BUTTON_H + 3), bw, BUTTON_H,
                    Component.translatable("caricraft.building." + type), PhoneUi.Style.SECONDARY, () -> s.send(PhoneAction.TOWN_BUILD, type, ""));
        }
        y += ((m.types().size() + cols - 1) / cols) * (BUTTON_H + 3) + 4;
        y += ui.wrapped(Component.translatable("caricraft.manage.needs_help"), x, y, w, t.textDim());
        return y - top;
    }
}
