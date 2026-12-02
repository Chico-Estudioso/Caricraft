package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.xp.XpMath;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * App Banco XP: guardar y sacar experiencia del banco del dúo. Lo que se ve de tu experiencia sale de tu propio jugador
 * (está al día); guardar y sacar lo decide el servidor.
 */
final class XpBankPages {
    private static final int XP_GREEN = 0xFF7CB518;
    private static final int BUTTON_H = 13;
    private static final int GAP = 3;

    private XpBankPages() {
    }

    static int xpBank(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        PhoneSnapshot.XpBankView v = snap.xpBank();
        if (v == null || !v.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.xpbank.off"), x, y, w, t.textDim());
        }
        int top = y;
        var player = Minecraft.getInstance().player;
        int level = player != null ? player.experienceLevel : v.playerLevel();
        long mine = player != null ? XpMath.total(player.experienceLevel, player.experienceProgress) : v.playerPoints();

        // Tarjeta principal: lo guardado.
        int h = 46;
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(XP_GREEN, t.card(), 0.4f));
        ui.g.pose().pushPose();
        ui.g.pose().translate(x + 6, y + 7, 0);
        ui.g.pose().scale(2f, 2f, 1f);
        ui.item("minecraft:experience_bottle", 0, 0);
        ui.g.pose().popPose();
        ui.text(Component.translatable("caricraft.xpbank.stored").copy().withStyle(ChatFormatting.BOLD), x + 44, y + 7, 0xFFFFFFFF);
        ui.text(Component.translatable("caricraft.xpbank.levels", PhoneText.number(v.levels())).copy().withStyle(ChatFormatting.BOLD),
                x + 44, y + 19, 0xFFE8FFC2);
        ui.text(Component.translatable("caricraft.xpbank.points", PhoneText.number(v.points())), x + 44, y + 31, 0xFFD8F3B0);
        y += h + 5;
        y += ui.wrapped(Component.translatable("caricraft.xpbank.help"), x, y, w, t.textDim()) + 6;

        // Guardar
        ui.text(Component.translatable("caricraft.xpbank.deposit").copy().withStyle(ChatFormatting.BOLD), x, y, t.text());
        y += 11;
        y += ui.wrapped(Component.translatable("caricraft.xpbank.you", level, PhoneText.number(mine)), x, y, w, t.textDim()) + 3;
        boolean canDeposit = mine > 0 && v.points() < v.max();
        y += row(s, x, y, w, new String[]{"1", "10", "all"}, new Component[]{Component.literal("1"), Component.literal("10"),
                Component.translatable("caricraft.xpbank.all")}, PhoneAction.XP_DEPOSIT, canDeposit) + 8;

        // Sacar
        ui.text(Component.translatable("caricraft.xpbank.withdraw").copy().withStyle(ChatFormatting.BOLD), x, y, t.text());
        y += 12;
        boolean canWithdraw = v.points() > 0;
        y += row(s, x, y, w, new String[]{"1", "10", "all"}, new Component[]{Component.literal("1"), Component.literal("10"),
                Component.translatable("caricraft.xpbank.all")}, PhoneAction.XP_WITHDRAW, canWithdraw) + 3;
        ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.xpbank.to30"),
                canWithdraw && level < 30 ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.XP_WITHDRAW, "to30"));
        y += BUTTON_H + 6;
        if (canWithdraw && level < 30) {
            long need = XpMath.pointsForLevel(30) - mine;
            y += ui.wrapped(Component.translatable(v.points() >= need ? "caricraft.xpbank.to30_ok" : "caricraft.xpbank.to30_short",
                    PhoneText.number(need)), x, y, w, v.points() >= need ? t.good() : t.textDim()) + 4;
        }
        if (v.deposited() > 0 || v.withdrawn() > 0) {
            y += ui.wrapped(Component.translatable("caricraft.xpbank.totals", PhoneText.number(v.deposited()), PhoneText.number(v.withdrawn())),
                    x, y + 2, w, t.textDim()) + 4;
        }
        return y - top;
    }

    private static int row(PhoneScreen s, int x, int y, int w, String[] args, Component[] labels, PhoneAction action, boolean enabled) {
        PhoneUi ui = s.ui;
        int bw = (w - GAP * (args.length - 1)) / args.length;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            ui.button(x + i * (bw + GAP), y, i == args.length - 1 ? w - i * (bw + GAP) : bw, BUTTON_H + 2, labels[i],
                    enabled ? (i == 0 ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY) : PhoneUi.Style.DISABLED,
                    () -> s.send(action, arg));
        }
        return BUTTON_H + 2;
    }
}
