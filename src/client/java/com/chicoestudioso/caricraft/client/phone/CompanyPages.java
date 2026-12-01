package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.client.company.CompanionSkins;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * App Compañía (Caricraft & Compañía): tu familia (pareja, bebés y peticiones), la aldea del dúo, contratar compañeros y
 * la ficha de cada uno (cara, oficio, forma de ser, ánimo, corazones, pareja, dónde está) con sus botones: chatear,
 * seguir o quedarse, oficio y despedir. Lo de en persona (bromear, abrazar, pedir matrimonio…) está en su pantalla, con
 * clic derecho sobre él.
 */
final class CompanyPages {
    static final int GREEN = 0xFF2D6A4F;
    private static final int PINK = 0xFFE07AA8;
    private static final int BUTTON_H = 13;
    private static final int GAP = 3;

    private CompanyPages() {
    }

    static int company(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        PhoneSnapshot.CompanyView v = snap.company();
        if (v == null || !v.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.company.closed"), x, y, w, t.textDim());
        }
        y += family(s, snap, v, x, y, w);

        // Aldea
        PhoneSnapshot.VillageView village = v.village();
        Component villageText;
        if (village == null) {
            villageText = Component.translatable("caricraft.company.no_village");
        } else {
            Component where = village.distance() < 0 ? Component.translatable("caricraft.company.other_dimension")
                    : Component.translatable("caricraft.company.distance", village.distance());
            Component chest = Component.translatable(village.chest() ? "caricraft.company.chest_yes" : "caricraft.company.chest_no");
            villageText = Component.translatable("caricraft.company.village", Component.literal(village.name()).withStyle(ChatFormatting.BOLD),
                    where, village.radius(), chest);
        }
        int textH = ui.wrappedHeight(villageText, w - 30);
        int cardH = Math.max(24, textH + 8) + BUTTON_H + 4;
        ui.round(x, y, x + w, y + cardH, PhoneTheme.mix(GREEN, t.card(), 0.55f));
        ui.item("minecraft:bell", x + 4, y + 4);
        ui.wrapped(villageText, x + 24, y + 4, w - 30, t.text());
        Component found = Component.translatable(village == null ? "caricraft.company.found" : "caricraft.company.move");
        String name = I18n.get("caricraft.company.default_name", Minecraft.getInstance().getUser().getName());
        ui.button(x + 4, y + cardH - BUTTON_H - 4, w - 8, BUTTON_H, found, village == null ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY,
                () -> s.send(PhoneAction.COMPANY_FOUND, name));
        y += cardH + 4;

        // Contratar
        long hired = v.companions().stream().filter(c -> !c.born()).count();
        if (v.manage() != null && v.manage().recruitment()) {
            // Ya no se contrata pagando: se convence a quien busca aldea desde el tablón.
            long looking = v.manage().candidates().size();
            ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.company.board_button", looking, hired, v.max()),
                    village != null ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> {
                        s.navigate(PhonePage.MANAGE);
                        s.manageTab = "board";
                    });
        } else {
            boolean canHire = village != null && hired < v.max() && snap.balance() >= v.hireCost();
            Component hire = Component.translatable("caricraft.company.hire", PhoneText.number(v.hireCost()), hired, v.max());
            ui.button(x, y, w, BUTTON_H + 2, hire, canHire ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.COMPANY_HIRE, ""));
        }
        y += BUTTON_H + 6;
        y += ui.wrapped(Component.translatable("caricraft.company.help", v.jobHearts()), x, y, w, t.textDim()) + 4;

        for (PhoneSnapshot.CompanionView c : v.companions()) {
            y += card(s, snap, v, c, x, y, w) + 4;
        }
        return y - top;
    }

    // ---------------------------------------------------------------- familia

    private static int family(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CompanyView v, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        PhoneSnapshot.FamilyView f = v.family();
        if (f == null) {
            return 0;
        }
        boolean married = !f.spouseName().isEmpty();
        boolean pending = !f.pendingFrom().isEmpty();
        if (!married && !pending && f.babies().isEmpty()) {
            return 0;
        }
        int top = y;
        Component head = married
                ? Component.translatable(f.spouseNpc() ? "caricraft.family.married_npc" : "caricraft.family.married_player",
                Component.literal(f.spouseName()).withStyle(ChatFormatting.BOLD), PhoneText.dateTime(f.marriedAt()).split(" ")[0])
                : Component.translatable("caricraft.family.title");
        StringBuilder babies = new StringBuilder();
        for (PhoneSnapshot.BabyView baby : f.babies()) {
            babies.append(babies.isEmpty() ? "" : "\n").append(I18n.get(baby.minutesLeft() > 0 ? "caricraft.family.baby_growing"
                    : "caricraft.family.baby_ready", baby.name(), baby.minutesLeft()));
        }
        if (married && f.spouseNpc()) {
            babies.append(babies.isEmpty() ? "" : "\n").append(I18n.get("caricraft.family.baby_in_person"));
        }
        Component body = babies.isEmpty() ? Component.empty() : Component.literal(babies.toString());
        int bodyH = babies.isEmpty() ? 0 : ui.wrappedHeight(body, w - 30) + 2;
        int headH = ui.wrappedHeight(head, w - 30);
        int buttons = 0;
        if (pending) {
            buttons++;
        }
        if (married) {
            buttons++;
        }
        int h = Math.max(24, headH + bodyH + 8) + buttons * (BUTTON_H + GAP) + (buttons > 0 ? 2 : 0) + (pending ? 11 : 0);
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(PINK, t.card(), 0.3f));
        ui.item("caricraft:wedding_ring", x + 4, y + 4);
        int ty = y + 4;
        ty += ui.wrapped(head, x + 24, ty, w - 30, t.text());
        if (!babies.isEmpty()) {
            ty += ui.wrapped(body, x + 24, ty + 2, w - 30, t.textDim()) + 2;
        }
        int by = Math.max(y + 24, ty + 4);
        int bw = (w - 8 - GAP) / 2;
        if (pending) {
            ui.textClipped(Component.translatable("marry".equals(f.pendingKind()) ? "caricraft.family.pending_marry" : "caricraft.family.pending_baby",
                    f.pendingFrom()), x + 4, by, w - 8, PINK);
            by += 11;
            ui.button(x + 4, by, bw, BUTTON_H, Component.translatable("caricraft.marry.accept_button"), PhoneUi.Style.GOOD,
                    () -> s.send(PhoneAction.FAMILY_ACCEPT, ""));
            ui.button(x + 4 + bw + GAP, by, bw, BUTTON_H, Component.translatable("caricraft.marry.decline_button"), PhoneUi.Style.DANGER,
                    () -> s.send(PhoneAction.FAMILY_DECLINE, ""));
            by += BUTTON_H + GAP;
        }
        if (married) {
            boolean confirm = "divorce".equals(s.companyConfirm);
            int dx = x + 4;
            int dw = w - 8;
            if (!f.spouseNpc()) {
                boolean can = f.babyWait() <= 0 && f.familySize() < v.maxChildren();
                ui.button(x + 4, by, bw, BUTTON_H, f.babyWait() > 0 ? Component.translatable("caricraft.family.baby_wait", f.babyWait())
                                : Component.translatable("caricraft.family.ask_baby"), can ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.FAMILY_BABY, ""));
                dx = x + 4 + bw + GAP;
                dw = bw;
            }
            ui.button(dx, by, dw, BUTTON_H, Component.translatable(confirm ? "caricraft.companion_screen.divorce_confirm"
                    : "caricraft.companion_screen.divorce"), confirm ? PhoneUi.Style.DANGER : PhoneUi.Style.SECONDARY, () -> {
                if (confirm) {
                    s.companyConfirm = null;
                    s.send(PhoneAction.FAMILY_DIVORCE, "");
                } else {
                    s.companyConfirm = "divorce";
                }
            });
        }
        return h + 4;
    }

    // ---------------------------------------------------------------- ficha de cada compañero

    private static int card(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.CompanyView v, PhoneSnapshot.CompanionView c, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        boolean focused = c.id().equals(s.companyFocus);
        Profession profession = Profession.of(c.profession());
        Component status;
        if (c.injured()) {
            status = c.recoversAt() < 0
                    ? Component.translatable(PhoneText.gendered("caricraft.company.fallen", c.female()))
                    : Component.translatable(PhoneText.gendered("caricraft.company.injured", c.female()),
                    PhoneText.remaining(c.recoversAt() - snap.serverTime()));
        } else if (c.followingMe()) {
            status = Component.translatable("caricraft.company.following_me");
        } else if (c.followingOther()) {
            status = Component.translatable("caricraft.company.following_other");
        } else if (c.distance() >= 0) {
            status = Component.translatable("caricraft.company.at", c.distance());
        } else {
            status = Component.translatable("caricraft.company.far");
        }
        boolean f = c.female();
        Component role = c.child() ? Component.translatable(PhoneText.gendered("caricraft.company.child_until", f),
                PhoneText.remaining(c.adultAt() - snap.serverTime()))
                : Component.translatable(PhoneText.gendered(profession.key(), f));
        Component line = Component.translatable("caricraft.company.profession_line", role,
                Component.translatable(PhoneText.gendered("caricraft.company.personality." + c.personality(), f)));
        Component relation = !c.spouseName().isEmpty() ? Component.translatable(PhoneText.gendered(c.marriedToMe() ? "caricraft.company.married_me"
                : "caricraft.company.married_to", f), c.spouseName())
                : !c.parents().isEmpty() ? Component.translatable(PhoneText.gendered("caricraft.companion_screen.child_of", f),
                String.join(" & ", c.parents())) : null;
        int relationH = relation == null ? 0 : 10;
        int jobRows = (Profession.values().length + 2) / 3;
        int buttonsH = 2 * BUTTON_H + GAP + 3 + (focused ? jobRows * (BUTTON_H + GAP) + 2 : 0);
        int h = 6 + 10 + 10 + 7 + 10 + relationH + buttonsH + 2;
        ui.round(x, y, x + w, y + h, focused ? PhoneTheme.mix(GREEN, t.card(), 0.8f) : t.card());

        // Cara (de la propia skin) en grande
        ResourceLocation skin = CompanionSkins.texture(c.seed(), c.female(), c.child() ? Profession.NONE : profession, c.parentSeed());
        ui.round(x + 4, y + 4, x + 26, y + 26, PhoneTheme.mix(GREEN, t.card(), 0.6f));
        ui.g.blit(skin, x + 5, y + 5, 20, 20, 8, 8, 8, 8, 64, 64);
        ui.g.blit(skin, x + 5, y + 5, 20, 20, 40, 8, 8, 8, 64, 64);
        int tx = x + 31;
        String face = c.mood() >= 2 ? " ☺" : c.mood() <= -2 ? " ☹" : "";
        ui.textClipped(Component.literal(c.name() + face).withStyle(ChatFormatting.BOLD), tx, y + 5, w - 36, t.text());
        ui.textClipped(line, tx, y + 16, w - 36, t.textDim());
        // Corazones
        int barY = y + 28;
        ui.progressBar(tx, barY, w - 36 - 30, Math.max(0, c.hearts()), 100, c.hearts() < 0 ? t.bad() : 0xFFE5484D);
        ui.text(Component.literal("♥ " + c.hearts()), x + w - 32, barY - 2, c.hearts() < 0 ? t.bad() : 0xFFE5484D);
        ui.textClipped(status, tx, y + 35, w - 36, c.injured() ? t.bad() : t.textDim());
        if (relation != null) {
            ui.textClipped(relation, tx, y + 45, w - 36, PINK);
        }

        // Botones (2 × 2): chatear, seguir/quedarse, oficio, despedir
        int by = y + 47 + relationH;
        int bw = (w - 8 - GAP) / 2;
        boolean ok = !c.injured();
        ui.button(x + 4, by, bw, BUTTON_H, Component.translatable("caricraft.company.chat_button"), PhoneUi.Style.PRIMARY, () -> s.openChat(c.id()));
        ui.button(x + 4 + (bw + GAP), by, bw, BUTTON_H,
                Component.translatable(c.followingMe() ? "caricraft.company.stay_button" : "caricraft.company.follow_button"),
                ok ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.COMPANY_FOLLOW, c.id()));
        by += BUTTON_H + GAP;
        ui.button(x + 4, by, bw, BUTTON_H, Component.translatable("caricraft.company.job_button"),
                c.child() ? PhoneUi.Style.DISABLED : focused ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY,
                () -> s.companyFocus = focused ? null : c.id());
        boolean confirm = c.id().equals(s.companyConfirm);
        boolean canDismiss = !c.born() && c.spouseName().isEmpty();
        ui.button(x + 4 + (bw + GAP), by, bw, BUTTON_H,
                Component.translatable(confirm ? "caricraft.company.dismiss_confirm" : "caricraft.company.dismiss_button"),
                !canDismiss ? PhoneUi.Style.DISABLED : confirm ? PhoneUi.Style.DANGER : PhoneUi.Style.SECONDARY, () -> {
                    if (confirm) {
                        s.companyConfirm = null;
                        s.send(PhoneAction.COMPANY_DISMISS, c.id());
                    } else {
                        s.companyConfirm = c.id();
                    }
                });
        if (focused) {
            int jy = by + BUTTON_H + GAP + 2;
            Profession[] all = Profession.values();
            int jw = (w - 8 - GAP * 2) / 3;
            boolean town = v.town() != null && v.town().inaugurated();
            for (int i = 0; i < all.length; i++) {
                Profession p = all[i];
                boolean current = p == profession;
                boolean allowed = (p == Profession.NONE || c.hearts() >= v.jobHearts()) && (!p.needsTown() || town);
                ui.button(x + 4 + (i % 3) * (jw + GAP), jy + (i / 3) * (BUTTON_H + GAP), jw, BUTTON_H,
                        Component.translatable(PhoneText.gendered(p.key(), f)),
                        current ? PhoneUi.Style.GOOD : allowed && ok ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                        () -> {
                            if (!current) {
                                s.send(PhoneAction.COMPANY_JOB, c.id(), p.id());
                            }
                        });
            }
        }
        return h;
    }
}
