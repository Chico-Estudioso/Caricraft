package com.chicoestudioso.caricraft.client.company;

import com.chicoestudioso.caricraft.client.ClientPhoneState;
import com.chicoestudioso.caricraft.client.phone.PhoneText;
import com.chicoestudioso.caricraft.client.phone.PhoneTheme;
import com.chicoestudioso.caricraft.client.phone.PhoneUi;
import com.chicoestudioso.caricraft.client.phone.PhoneUi.Style;
import com.chicoestudioso.caricraft.core.company.Interaction;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.entity.CompanionEntity;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

/**
 * Pantalla de interacción con un compañero, al estilo de Minecraft Comes Alive (con código y diseño propios): el
 * compañero en grande a la izquierda con su ficha (corazones, ánimo, forma de ser, pareja y familia) y, a la derecha,
 * las pestañas con todo lo que se puede hacer: interactuar, órdenes, trabajo, familia e información. Lo que contesta sale
 * en un bocadillo. Todo lo decide el servidor; la pantalla solo envía la petición.
 */
public class CompanionScreen extends Screen {
    private static final PhoneTheme THEME = new PhoneTheme(0xFF14201A, 0xFF0B120E, 0xFF1A2A22, 0xFF2D6A4F, 0xFFFFFFFF,
            0xFFFFB703, 0xFF1A2A22, 0xFFEFF6F1, 0xFF95AFA2, 0xFF243B30, 0xFF2E4A3C, 0xFF2EC27E, 0xFFE5484D,
            0xFFFFB703, 0xFF35574A);
    private static final int HEART = 0xFFE5484D;
    private static final long BUBBLE_MS = 7000;

    enum Tab {
        INTERACT("interact", "minecraft:poppy"),
        COMMANDS("commands", "minecraft:lead"),
        WORK("work", "minecraft:iron_hoe"),
        FAMILY("family", "caricraft:wedding_ring"),
        INFO("info", "minecraft:book");

        final String id;
        final String icon;

        Tab(String id, String icon) {
            this.id = id;
            this.icon = icon;
        }
    }

    private static Tab lastTab = Tab.INTERACT;

    private final UUID id;
    private final PhoneUi ui = new PhoneUi();
    private Tab tab = lastTab;
    private long lastActionAt;
    private int ticks;
    private boolean confirmDivorce;

    public CompanionScreen(UUID id) {
        super(Component.translatable("caricraft.companion_screen.title"));
        this.id = id;
    }

    /** Cambia de pestaña (para el guion de QA). */
    public void selectTab(String id) {
        for (Tab t : Tab.values()) {
            if (t.id.equals(id)) {
                tab = t;
                lastTab = t;
            }
        }
    }

    public static void open(UUID id) {
        net.minecraft.client.Minecraft.getInstance().setScreen(new CompanionScreen(id));
    }

    @Override
    protected void init() {
        com.chicoestudioso.caricraft.client.ClientPhoneState.requestSnapshot("company");
    }

    @Override
    public void removed() {
        super.removed();
        com.chicoestudioso.caricraft.client.ClientPhoneState.requestSnapshot("closed");
    }

    @Override
    public void tick() {
        if (++ticks % 40 == 0) {
            com.chicoestudioso.caricraft.client.ClientPhoneState.requestSnapshot("company");
        }
        CompanionEntity entity = entity();
        if (minecraft != null && minecraft.player != null && (entity == null || entity.distanceToSqr(minecraft.player) > 14 * 14)) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void send(PhoneAction action, String arg1, String arg2, boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - lastActionAt < 350) {
            return;
        }
        lastActionAt = now;
        if (ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
            ClientPlayNetworking.send(new PhoneActionPayload(action, arg1, arg2));
        }
    }

    private void act(PhoneAction action, String arg2) {
        send(action, id.toString(), arg2, false);
    }

    private CompanionEntity entity() {
        if (minecraft == null || minecraft.level == null) {
            return null;
        }
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof CompanionEntity companion && entity.getUUID().equals(id)) {
                return companion;
            }
        }
        return null;
    }

    private static PhoneSnapshot.CompanionView view(PhoneSnapshot snap, UUID id) {
        if (snap == null || snap.company() == null) {
            return null;
        }
        for (PhoneSnapshot.CompanionView c : snap.company().companions()) {
            if (c.id().equals(id.toString())) {
                return c;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && ui.click(mouseX, mouseY)) {
            if (minecraft != null) {
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.4f));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, width, height, 0xB0081009, 0xD0050806);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        ui.begin(g, font, THEME, mouseX, mouseY);
        PhoneSnapshot snap = ClientPhoneState.snapshot();
        PhoneSnapshot.CompanionView c = view(snap, id);
        CompanionEntity entity = entity();
        int panelW = Math.min(width - 20, 460);
        int panelH = Math.min(height - 20, 250);
        int x0 = (width - panelW) / 2;
        int y0 = (height - panelH) / 2;
        ui.round(x0 - 1, y0 - 1, x0 + panelW + 1, y0 + panelH + 1, 0xFF2D6A4F);
        ui.round(x0, y0, x0 + panelW, y0 + panelH, THEME.background());
        int leftW = Math.max(150, panelW * 2 / 5);

        // ---------------------------------------------------------------- izquierda: el compañero
        ui.round(x0 + 4, y0 + 4, x0 + leftW - 2, y0 + panelH - 4, THEME.card());
        if (entity != null) {
            int boxTop = y0 + 30;
            int boxBottom = y0 + panelH - 80;
            int scale = Math.max(20, (boxBottom - boxTop) * 2 / 5);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0 + 8, boxTop, x0 + leftW - 6, boxBottom, entity.isBaby() ? scale * 3 / 2 : scale,
                    0.0625F, mouseX, mouseY, entity);
        }
        if (c == null) {
            ui.textCentered(Component.translatable("caricraft.phone.loading"), x0 + leftW / 2, y0 + 12, THEME.textDim());
            return;
        }
        Profession profession = Profession.of(c.profession());
        MutableComponent name = Component.literal(c.name()).withStyle(ChatFormatting.BOLD);
        ui.textFit(name, x0 + leftW / 2, y0 + 9, leftW - 16, THEME.text());
        boolean f = c.female();
        Component role = c.child() ? Component.translatable(PhoneText.gendered("caricraft.company.child", f))
                : Component.translatable(PhoneText.gendered(profession.key(), f));
        ui.textFit(Component.translatable("caricraft.companion_screen.role", role,
                Component.translatable(PhoneText.gendered("caricraft.company.personality." + c.personality(), f))), x0 + leftW / 2, y0 + 20,
                leftW - 16, THEME.textDim());
        // Órdenes rápidas siempre a la vista: sígueme o quédate aquí.
        if (!c.child() || c.followingMe()) {
            int bw = (leftW - 18) / 2;
            int by = y0 + panelH - 76;
            ui.button(x0 + 8, by, bw, 14, Component.translatable(c.followingMe() ? "caricraft.company.unfollow_short" : "caricraft.company.follow_short"),
                    c.injured() ? Style.DISABLED : Style.PRIMARY, () -> act(PhoneAction.COMPANY_FOLLOW, ""));
            ui.button(x0 + 12 + bw, by, bw, 14, Component.translatable("caricraft.company.stay_here_short"),
                    c.injured() ? Style.DISABLED : Style.SECONDARY, () -> act(PhoneAction.COMPANY_STAY, "here"));
        }
        int infoY = y0 + panelH - 58;
        // Corazones
        ui.text(Component.literal("♥"), x0 + 10, infoY, HEART);
        ui.progressBar(x0 + 20, infoY + 2, leftW - 62, Math.max(0, c.hearts()), 100, c.hearts() < 0 ? THEME.bad() : HEART);
        ui.textRight(Component.literal(String.valueOf(c.hearts())), x0 + leftW - 10, infoY, c.hearts() < 0 ? THEME.bad() : HEART);
        // Ánimo
        int mood = c.mood();
        String moodKey = mood >= 6 ? "great" : mood >= 2 ? "good" : mood > -2 ? "ok" : mood > -6 ? "bad" : "awful";
        int moodColor = mood >= 2 ? THEME.good() : mood > -2 ? THEME.textDim() : THEME.bad();
        ui.textClipped(Component.translatable("caricraft.companion_screen.mood", Component.translatable("caricraft.company.mood." + moodKey)),
                x0 + 10, infoY + 11, leftW - 20, moodColor);
        ui.textClipped(Component.translatable(PhoneText.gendered("caricraft.company.band." + c.band(), f)), x0 + 10, infoY + 22, leftW - 20,
                THEME.textDim());
        Component relation = relation(c);
        if (relation != null) {
            ui.textClipped(relation, x0 + 10, infoY + 33, leftW - 20, 0xFFF4A6C8);
        }

        // ---------------------------------------------------------------- derecha: pestañas y acciones
        int rx = x0 + leftW + 4;
        int rw = panelW - leftW - 10;
        int tabW = (rw - 4 * 3) / 5;
        for (int i = 0; i < Tab.values().length; i++) {
            Tab t = Tab.values()[i];
            int tx = rx + i * (tabW + 3);
            boolean active = t == tab;
            boolean hover = ui.hovered(tx, y0 + 4, tx + tabW, y0 + 24);
            ui.round(tx, y0 + 4, tx + tabW, y0 + 24, active ? THEME.accent() : hover ? THEME.cardHover() : THEME.track());
            ui.item(t.icon, tx + (tabW - 16) / 2, y0 + 6);
            ui.hit(tx, y0 + 4, tx + tabW, y0 + 24, () -> {
                tab = t;
                lastTab = t;
                confirmDivorce = false;
            });
        }
        ui.textFit(Component.translatable("caricraft.companion_screen.tab." + tab.id), rx + rw / 2, y0 + 28, rw, THEME.text());
        int ay = y0 + 40;
        PhoneSnapshot.CompanyView company = snap.company();
        switch (tab) {
            case INTERACT -> interactions(c, rx, ay, rw);
            case COMMANDS -> commands(c, rx, ay, rw);
            case WORK -> work(c, company, rx, ay, rw);
            case FAMILY -> family(c, company, snap, rx, ay, rw);
            case INFO -> info(c, snap, rx, ay, rw);
        }

        // ---------------------------------------------------------------- bocadillo con lo que dice
        // Bocadillo sobre la cabeza del compañero, en su panel.
        ClientPhoneState.Notification said = ClientPhoneState.lastCompanionResult();
        if (said != null && System.currentTimeMillis() - said.createdAt() < BUBBLE_MS) {
            // La frase (segundo dato) en femenino si es una compañera.
            java.util.List<String> args = new java.util.ArrayList<>(said.args());
            if (args.size() > 1 && args.get(1).startsWith("caricraft.")) {
                args.set(1, PhoneText.gendered(args.get(1), c.female()));
            }
            Component text = PhoneText.format(snap, said.key(), args);
            int maxW = leftW - 20;
            int bw = Math.min(maxW, font.width(text) + 12);
            int bh = ui.wrappedHeight(text, bw - 10) + 6;
            int bx = x0 + (leftW - bw) / 2;
            int by = y0 + 32;
            int bg = said.success() ? (said.key().endsWith("_bad") ? 0xF06B2B2B : 0xF01F5F43) : 0xF05A1E1E;
            g.pose().pushPose();
            g.pose().translate(0, 0, 300); // por encima del modelo 3D
            ui.round(bx, by, bx + bw, by + bh, bg);
            // Piquito del bocadillo hacia el compañero.
            g.fill(bx + bw / 2 - 3, by + bh, bx + bw / 2 + 3, by + bh + 2, bg);
            g.fill(bx + bw / 2 - 1, by + bh + 2, bx + bw / 2 + 1, by + bh + 4, bg);
            ui.wrapped(text, bx + 5, by + 3, bw - 10, 0xFFFFFFFF);
            g.pose().popPose();
        }
    }

    private Component relation(PhoneSnapshot.CompanionView c) {
        if (c.marriedToMe()) {
            return Component.translatable(c.female() ? "caricraft.companion_screen.my_wife" : "caricraft.companion_screen.my_husband");
        }
        if (!c.spouseName().isEmpty()) {
            return Component.translatable(PhoneText.gendered("caricraft.companion_screen.married_to", c.female()), c.spouseName());
        }
        if (!c.parents().isEmpty()) {
            return Component.translatable(PhoneText.gendered("caricraft.companion_screen.child_of", c.female()), String.join(" & ", c.parents()));
        }
        return null;
    }

    private void interactions(PhoneSnapshot.CompanionView c, int x, int y, int w) {
        int colW = (w - 4) / 2;
        int i = 0;
        for (Interaction interaction : Interaction.values()) {
            if (interaction.romantic() && c.child()) {
                continue;
            }
            boolean low = c.hearts() < interaction.minHearts();
            Component label = Component.translatable(interaction.key());
            int bx = x + (i % 2) * (colW + 4);
            int by = y + (i / 2) * 19;
            ui.button(bx, by, colW, 16, label, c.injured() ? Style.DISABLED : low ? Style.SECONDARY : Style.PRIMARY,
                    () -> act(PhoneAction.COMPANY_INTERACT, interaction.id()));
            i++;
        }
        int hy = y + ((i + 1) / 2) * 19 + 4;
        ui.wrapped(Component.translatable("caricraft.companion_screen.interact_help"), x, hy, w, THEME.textDim());
    }

    private void commands(PhoneSnapshot.CompanionView c, int x, int y, int w) {
        ui.button(x, y, w, 16, Component.translatable(c.followingMe() ? "caricraft.company.stay_button" : "caricraft.company.follow_button"),
                c.injured() ? Style.DISABLED : Style.PRIMARY, () -> act(PhoneAction.COMPANY_FOLLOW, ""));
        int half = (w - 4) / 2;
        ui.button(x, y + 20, half, 16, Component.translatable("caricraft.company.stay_here"), c.injured() ? Style.DISABLED : Style.SECONDARY,
                () -> act(PhoneAction.COMPANY_STAY, "here"));
        ui.button(x + half + 4, y + 20, w - half - 4, 16, Component.translatable("caricraft.company.go_village"),
                c.injured() ? Style.DISABLED : Style.SECONDARY, () -> act(PhoneAction.COMPANY_STAY, "village"));
        ui.button(x, y + 40, w, 16, Component.translatable("caricraft.company.equipment"), c.child() || c.injured() ? Style.DISABLED : Style.PRIMARY,
                () -> {
                    act(PhoneAction.COMPANY_EQUIP, "");
                    onClose();
                });
        y += 40;
        ui.button(x, y + 20, w, 16, Component.translatable("caricraft.companion_screen.chat"), Style.SECONDARY, () -> {
            send(PhoneAction.CHAT_OPEN, id.toString(), "", true);
            com.chicoestudioso.caricraft.client.phone.PhoneScreen phone = new com.chicoestudioso.caricraft.client.phone.PhoneScreen();
            phone.openChat(id.toString());
            if (minecraft != null) {
                minecraft.setScreen(phone);
            }
        });
        ui.button(x, y + 40, w, 16, Component.translatable("caricraft.companion_screen.open_phone"), Style.SECONDARY, () -> {
            com.chicoestudioso.caricraft.client.phone.PhoneScreen phone = new com.chicoestudioso.caricraft.client.phone.PhoneScreen();
            phone.openCompanion(id.toString());
            if (minecraft != null) {
                minecraft.setScreen(phone);
            }
        });
        ui.wrapped(Component.translatable("caricraft.companion_screen.commands_help"), x, y + 62, w, THEME.textDim());
    }

    private void work(PhoneSnapshot.CompanionView c, PhoneSnapshot.CompanyView company, int x, int y, int w) {
        if (c.child()) {
            ui.wrapped(Component.translatable("caricraft.companion_screen.child_work", PhoneText.remaining(c.adultAt() - snapNow())), x, y, w,
                    THEME.textDim());
            return;
        }
        Profession current = Profession.of(c.profession());
        Profession[] all = Profession.values();
        int colW = (w - 8) / 3;
        for (int i = 0; i < all.length; i++) {
            Profession p = all[i];
            boolean allowed = p == Profession.NONE || c.hearts() >= company.jobHearts();
            if (p.needsTown() && company.town() != null && !company.town().inaugurated()) {
                allowed = false;
            }
            int bx = x + (i % 3) * (colW + 4);
            int by = y + (i / 3) * 19;
            ui.button(bx, by, colW, 16, Component.translatable(PhoneText.gendered(p.key(), c.female())),
                    p == current ? Style.GOOD : allowed && !c.injured() ? Style.SECONDARY : Style.DISABLED, () -> {
                        if (p != current) {
                            act(PhoneAction.COMPANY_JOB, p.id());
                        }
                    });
        }
        int hy = y + ((all.length + 2) / 3) * 19 + 4;
        ui.wrapped(Component.translatable("caricraft.companion_screen.work_help", company.jobHearts(), c.workUnits(), c.lastWage()), x, hy, w,
                THEME.textDim());
    }

    private long snapNow() {
        PhoneSnapshot snap = ClientPhoneState.snapshot();
        return snap == null ? System.currentTimeMillis() : snap.serverTime();
    }

    private void family(PhoneSnapshot.CompanionView c, PhoneSnapshot.CompanyView company, PhoneSnapshot snap, int x, int y, int w) {
        PhoneSnapshot.FamilyView mine = company.family();
        boolean iAmMarried = mine != null && !mine.spouseName().isEmpty();
        if (c.marriedToMe()) {
            boolean can = mine.babyWait() <= 0 && mine.familySize() < company.maxChildren();
            ui.button(x, y, w, 16, Component.translatable("caricraft.companion_screen.baby"), can ? Style.PRIMARY : Style.DISABLED,
                    () -> act(PhoneAction.FAMILY_BABY, ""));
            Component note = mine.babyWait() > 0 ? Component.translatable("caricraft.companion_screen.baby_wait", mine.babyWait())
                    : mine.familySize() >= company.maxChildren() ? Component.translatable("caricraft.companion_screen.family_full", company.maxChildren())
                    : Component.translatable("caricraft.companion_screen.baby_help");
            int h = ui.wrapped(note, x, y + 20, w, THEME.textDim());
            ui.button(x, y + 24 + h, w, 16, Component.translatable(confirmDivorce ? "caricraft.companion_screen.divorce_confirm"
                    : "caricraft.companion_screen.divorce"), confirmDivorce ? Style.DANGER : Style.SECONDARY, () -> {
                if (confirmDivorce) {
                    confirmDivorce = false;
                    send(PhoneAction.FAMILY_DIVORCE, "", "", false);
                } else {
                    confirmDivorce = true;
                }
            });
            return;
        }
        if (c.child()) {
            ui.wrapped(Component.translatable("caricraft.companion_screen.child_family", String.join(" & ", c.parents()),
                    PhoneText.remaining(c.adultAt() - snap.serverTime())), x, y, w, THEME.textDim());
            return;
        }
        boolean free = c.spouseName().isEmpty() && !iAmMarried;
        boolean ready = free && company.hasRing() && c.hearts() >= company.marryHearts();
        ui.button(x, y, w, 16, Component.translatable("caricraft.companion_screen.propose"), ready ? Style.PRIMARY : free ? Style.SECONDARY
                : Style.DISABLED, () -> {
            // Sin anillo o sin corazones también se envía: el servidor dice qué falta.
            act(PhoneAction.COMPANY_PROPOSE, "");
        });
        Component why;
        if (iAmMarried) {
            why = Component.translatable("caricraft.companion_screen.you_married", mine.spouseName());
        } else if (!c.spouseName().isEmpty()) {
            why = Component.translatable("caricraft.companion_screen.married_to", c.spouseName());
        } else if (!company.hasRing()) {
            why = Component.translatable("caricraft.companion_screen.need_ring");
        } else if (c.hearts() < company.marryHearts()) {
            why = Component.translatable("caricraft.companion_screen.need_hearts", company.marryHearts(), c.hearts());
        } else {
            why = Component.translatable("caricraft.companion_screen.ready");
        }
        ui.wrapped(why, x, y + 20, w, ready ? THEME.good() : THEME.textDim());
    }

    private void info(PhoneSnapshot.CompanionView c, PhoneSnapshot snap, int x, int y, int w) {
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
        } else {
            status = Component.translatable("caricraft.company.at_village");
        }
        Component text = Component.translatable("caricraft.companion_screen.info",
                Component.translatable(PhoneText.gendered("caricraft.company.personality." + c.personality(), c.female())),
                Component.translatable("caricraft.company.personality." + c.personality() + ".desc"),
                c.child() ? Component.translatable(PhoneText.gendered("caricraft.company.child", c.female()))
                        : Component.translatable(PhoneText.gendered(Profession.of(c.profession()).key(), c.female())),
                c.workUnits(), c.lastWage(), status);
        ui.wrapped(text, x, y, w, THEME.text());
    }
}
