package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * App Lápidas: encender o apagar las lápidas de este jugador y ver dónde están las que quedan por recoger (las suyas y, si el
 * servidor lo permite, las de su compañero de dúo). Lo decide todo el servidor; aquí solo se enseña y se pide el cambio.
 */
final class GravesPages {
    private static final int GRAVE_GRAY = 0xFF6B7280;
    private static final int BUTTON_H = 13;

    private GravesPages() {
    }

    static int graves(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        PhoneSnapshot.GravesView v = snap.graves();
        if (v == null || !v.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.graves.off_server"), x, y, w, t.textDim());
        }
        int top = y;

        // Interruptor
        Component state = Component.translatable(v.on() ? "caricraft.graves.on" : "caricraft.graves.off");
        Component button = Component.translatable(v.on() ? "caricraft.graves.turn_off" : "caricraft.graves.turn_on");
        int h = 40;
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(GRAVE_GRAY, t.card(), v.on() ? 0.45f : 0.2f));
        ui.g.pose().pushPose();
        ui.g.pose().translate(x + 5, y + 5, 0);
        ui.g.pose().scale(1.8f, 1.8f, 1f);
        ui.item("caricraft:tombstone", 0, 0);
        ui.g.pose().popPose();
        ui.text(Component.translatable("caricraft.graves.title").copy().withStyle(ChatFormatting.BOLD), x + 38, y + 6, 0xFFFFFFFF);
        ui.text(state, x + 38, y + 18, v.on() ? t.good() : t.textDim());
        int bw = ui.buttonWidth(button);
        ui.button(x + w - 5 - bw, y + h - BUTTON_H - 5, bw, BUTTON_H, button, v.on() ? PhoneUi.Style.SECONDARY : PhoneUi.Style.GOOD,
                () -> s.send(PhoneAction.GRAVES_TOGGLE, ""));
        y += h + 5;
        y += ui.wrapped(Component.translatable(v.duoAccess() ? "caricraft.graves.help_duo" : "caricraft.graves.help"), x, y, w, t.textDim()) + 8;

        // Lápidas por recoger
        ui.text(Component.translatable("caricraft.graves.list").copy().withStyle(ChatFormatting.BOLD), x, y, t.text());
        y += 12;
        if (v.graves().isEmpty()) {
            return y - top + ui.wrapped(Component.translatable("caricraft.graves.none"), x, y, w, t.textDim()) + 4;
        }
        var player = Minecraft.getInstance().player;
        String here = player == null ? "" : player.level().dimension().location().toString();
        for (PhoneSnapshot.GraveEntryView grave : v.graves()) {
            int ch = 38;
            ui.round(x, y, x + w, y + ch, t.card());
            ui.item("caricraft:tombstone", x + 4, y + 4);
            Component who = grave.mine() ? Component.translatable("caricraft.graves.yours")
                    : Component.translatable("caricraft.graves.of", grave.owner());
            ui.textClipped(who.copy().withStyle(ChatFormatting.BOLD), x + 24, y + 4, w - 28, t.text());
            ui.textClipped(Component.translatable("caricraft.graves.where", grave.x(), grave.y(), grave.z(),
                    PhoneText.dimensionName(grave.dimension())), x + 24, y + 15, w - 28, t.textDim());
            Component info = Component.translatable("caricraft.graves.info", PhoneText.remaining(Math.max(0, snap.serverTime() - grave.time())),
                    grave.items());
            if (player != null && here.equals(grave.dimension())) {
                long distance = Math.round(Math.sqrt(player.distanceToSqr(grave.x() + 0.5, grave.y(), grave.z() + 0.5)));
                info = Component.translatable("caricraft.graves.info_near", info, PhoneText.number(distance));
            }
            ui.textClipped(info, x + 24, y + 26, w - 28, t.accent());
            y += ch + 4;
        }
        return y - top;
    }
}
