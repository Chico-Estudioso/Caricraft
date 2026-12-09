package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.client.company.TownPlanClient;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.network.TownPlanPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Obras de la aldea: el planificador de construcciones (requisitos en vivo, dónde está cada cosa, el máximo de la
 * capacidad y declarar), las construcciones declaradas (verlas, comprobarlas y ampliarlas) y los tipos que se pueden
 * planificar. Está en la app Aldea (Obras) y en Cari &amp; Company (Edificios). El servidor lo comprueba todo.
 */
final class PlanPages {
    private static final int BUTTON_H = 13;
    private static final int GAP = 3;

    private PlanPages() {
    }

    static int builds(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ManageView m, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        TownPlanPayload plan = TownPlanClient.current();
        if (plan.active()) {
            y += plan(s, snap, m, plan, x, y, w) + 6;
        } else {
            y += ui.wrapped(Component.translatable("caricraft.plan.intro"), x, y, w, t.textDim()) + 5;
        }
        y += places(s, snap, m, plan, x, y, w);
        y += 4;
        ui.text(Component.translatable("caricraft.plan.new").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        int cols = 2;
        int bw = (w - GAP) / cols;
        for (int i = 0; i < m.types().size(); i++) {
            String type = m.types().get(i);
            boolean current = plan.active() && plan.key().isEmpty() && type.equals(plan.building());
            ui.button(x + (i % cols) * (bw + GAP), y + (i / cols) * (BUTTON_H + 3), bw, BUTTON_H,
                    Component.translatable("caricraft.building." + type), current ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY,
                    () -> s.send(PhoneAction.TOWN_PLAN, "start", type));
        }
        y += ((m.types().size() + cols - 1) / cols) * (BUTTON_H + 3) + 4;
        y += ui.wrapped(Component.translatable("caricraft.plan.help"), x, y, w, t.textDim());
        return y - top;
    }

    /** La tarjeta del plan abierto. */
    private static int plan(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ManageView m, TownPlanPayload plan, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        BuildingType type = BuildingType.byId(plan.building());
        if (type == null) {
            return 0;
        }
        Minecraft mc = Minecraft.getInstance();
        BlockPos from = mc.player == null ? plan.center() : mc.player.blockPosition();
        boolean existing = !plan.key().isEmpty();
        boolean ready = plan.has(TownPlanPayload.READY) && plan.has(TownPlanPayload.IN_VILLAGE) && plan.has(TownPlanPayload.LOADED)
                && !plan.has(TownPlanPayload.NO_COBBLEMON);
        int inner = w - 10;
        Component title = Component.translatable(existing ? "caricraft.plan.title_existing" : "caricraft.plan.title",
                Component.translatable("caricraft.building." + plan.building()), plan.size(), type.radius(plan.size())).withStyle(ChatFormatting.BOLD);
        BlockPos c = plan.center();
        Component where = Component.translatable(existing ? "caricraft.plan.center_existing"
                        : plan.following() ? "caricraft.plan.center_follow" : "caricraft.plan.center_fixed",
                c.getX() + ", " + c.getY() + ", " + c.getZ());
        // Alto: título, estado, centro, aviso, requisitos, capacidad y botones.
        int h = 4 + 11 + ui.wrappedHeight(TownPlanClient.status(plan, false), inner) + ui.wrappedHeight(where, inner) + 2;
        if (plan.has(TownPlanPayload.REPLACES)) {
            h += ui.wrappedHeight(Component.translatable("caricraft.plan.replaces"), inner);
        }
        for (TownPlanPayload.Need need : plan.needs()) {
            h += ui.wrappedHeight(TownPlanClient.needLine(plan, need, from, false), inner - 8) + 1;
        }
        h += ui.wrappedHeight(TownPlanClient.capacityLine(plan, false), inner) + 4 + BUTTON_H + 5;

        int accent = ready || existing && plan.has(TownPlanPayload.READY) ? t.good() : t.warn();
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(t.card(), accent, 0.12f));
        ui.round(x, y, x + 3, y + h, accent);
        int ty = y + 4;
        // Cerrar: la ✕ de la esquina.
        Component close = Component.literal("✕");
        int cw = ui.buttonWidth(close);
        ui.button(x + w - cw - 3, y + 3, cw, BUTTON_H - 2, close, PhoneUi.Style.SECONDARY, () -> s.send(PhoneAction.TOWN_PLAN, "stop", ""));
        ui.textClipped(title, x + 6, ty, inner - cw - 4, t.text());
        ty += 11;
        ty += ui.wrapped(TownPlanClient.status(plan, false), x + 6, ty, inner, t.text());
        ty += ui.wrapped(where, x + 6, ty, inner, t.textDim());
        if (plan.has(TownPlanPayload.REPLACES)) {
            ty += ui.wrapped(Component.translatable("caricraft.plan.replaces"), x + 6, ty, inner, t.warn());
        }
        ty += 2;
        for (TownPlanPayload.Need need : plan.needs()) {
            int swatch = 0xFF000000 | TownPlanClient.colorOf(need.group());
            ui.round(x + 6, ty + 1, x + 11, ty + 7, swatch);
            ty += ui.wrapped(TownPlanClient.needLine(plan, need, from, false), x + 14, ty, inner - 8, t.text()) + 1;
        }
        ty += ui.wrapped(TownPlanClient.capacityLine(plan, false), x + 6, ty, inner, t.text()) + 4;

        int bw = (inner - GAP) / 2;
        int bx = x + 6;
        if (existing) {
            PhoneSnapshot.PlaceView place = m.places().stream().filter(p -> p.key().equals(plan.key())).findFirst().orElse(null);
            ui.button(bx, ty, bw, BUTTON_H, Component.translatable("caricraft.plan.check"), PhoneUi.Style.SECONDARY,
                    () -> s.send(PhoneAction.TOWN_PLAN, "check", ""));
            long cost = place == null ? 0 : place.expandCost();
            Component expand = cost > 0 ? Component.translatable("caricraft.manage.expand", PhoneText.number(cost))
                    : Component.translatable("caricraft.manage.expand_max");
            ui.button(bx + bw + GAP, ty, bw, BUTTON_H, expand, cost > 0 && snap.balance() >= cost ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.TOWN_EXPAND, plan.key(), ""));
        } else {
            ui.button(bx, ty, bw, BUTTON_H, Component.translatable(plan.following() ? "caricraft.plan.fix" : "caricraft.plan.follow"),
                    PhoneUi.Style.SECONDARY, () -> s.send(PhoneAction.TOWN_PLAN, plan.following() ? "fix" : "follow", ""));
            ui.button(bx + bw + GAP, ty, bw, BUTTON_H, Component.translatable("caricraft.plan.declare"),
                    ready ? PhoneUi.Style.GOOD : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.TOWN_PLAN, "declare", ""));
        }
        return h;
    }

    /** Las construcciones declaradas. */
    private static int places(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ManageView m, TownPlanPayload plan, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        ui.text(Component.translatable("caricraft.plan.declared", m.places().size()).withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        if (m.places().isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.manage.no_places"), x, y, w, t.textDim()) + 4;
        }
        for (PhoneSnapshot.PlaceView p : m.places()) {
            Component name = Component.translatable("caricraft.building." + p.type()).withStyle(ChatFormatting.BOLD);
            var kind = BuildingType.byId(p.type());
            boolean hasWorkers = kind != null && kind.worker() != null;
            int cap = kind == null ? -1 : kind.capacityCap(p.size());
            Component capacity = cap >= 0 ? Component.translatable("caricraft.plan.place_capacity", p.capacity(), cap)
                    : Component.literal(String.valueOf(p.capacity()));
            Component line = Component.translatable(hasWorkers ? "caricraft.manage.place_line" : "caricraft.manage.place_line_plain",
                    p.x() + ", " + p.y() + ", " + p.z(), p.size(), p.radius(), capacity,
                    Component.translatable("caricraft.manage.capacity." + p.type()), p.workers());
            boolean viewing = plan.active() && p.key().equals(plan.key());
            Component view = Component.translatable(viewing ? "caricraft.plan.viewing" : "caricraft.plan.view");
            Component expand = p.expandCost() > 0 ? Component.translatable("caricraft.manage.expand", PhoneText.number(p.expandCost()))
                    : Component.translatable("caricraft.manage.expand_max");
            int bw = Math.max(ui.buttonWidth(view), ui.buttonWidth(expand));
            int tw = w - bw - 12;
            int h = Math.max(2 * BUTTON_H + 8, ui.wrappedHeight(line, tw) + 16);
            ui.round(x, y, x + w, y + h, p.ok() ? t.card() : PhoneTheme.mix(t.bad(), t.card(), 0.2f));
            ui.textClipped(name, x + 4, y + 4, tw, t.text());
            ui.wrapped(p.ok() ? line : Component.translatable("caricraft.manage.ruined").append(" · ").append(line), x + 4, y + 14, tw,
                    p.ok() ? t.textDim() : t.bad());
            ui.button(x + w - bw - 4, y + 3, bw, BUTTON_H, view, viewing ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY,
                    () -> s.send(PhoneAction.TOWN_PLAN, "view", p.key()));
            ui.button(x + w - bw - 4, y + 5 + BUTTON_H, bw, BUTTON_H, expand,
                    p.expandCost() > 0 && snap.balance() >= p.expandCost() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.TOWN_EXPAND, p.key(), ""));
            y += h + 3;
        }
        return y - top;
    }
}
