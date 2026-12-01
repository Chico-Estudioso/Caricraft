package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.client.company.CompanionSkins;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * CariChat: mensajería con los compañeros (una conversación con cada uno y el grupo de la aldea), al estilo de las apps
 * de mensajes del móvil. Los compañeros contestan con frases propias según lo que les escribes y lo recuerdan.
 */
final class ChatPages {
    static final int GREEN = 0xFF25D366;
    private static final int MINE = 0xFFD9FDD3;
    private static final int MINE_TEXT = 0xFF10261A;
    private static final int OTHER_NAMES = 0xFF128C7E;

    private ChatPages() {
    }

    private static PhoneSnapshot.ChatView view(PhoneSnapshot snap) {
        return snap.company() == null || !snap.company().enabled() ? null : snap.company().chat();
    }

    static int chat(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneSnapshot.ChatView chat = view(snap);
        if (chat == null) {
            return ui.wrapped(Component.translatable("caricraft.company.closed"), x, y, w, ui.theme.textDim());
        }
        return s.chatThread == null ? list(s, snap, chat, x, y, w) : conversation(s, snap, chat, x, y, w);
    }

    // ---------------------------------------------------------------- lista de conversaciones

    private static int list(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ChatView chat, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += ui.wrapped(Component.translatable("caricraft.chat.help"), x, y, w, t.textDim()) + 4;
        for (PhoneSnapshot.ThreadView thread : chat.threads()) {
            int h = 28;
            boolean hover = ui.hovered(x, y, x + w, y + h);
            ui.round(x, y, x + w, y + h, hover ? t.cardHover() : t.card());
            avatar(ui, thread, x + 4, y + 4, 20);
            Component title = thread.group()
                    ? Component.translatable("caricraft.chat.group", thread.title().isEmpty() ? Component.translatable("caricraft.chat.village")
                    : Component.literal(thread.title()))
                    : Component.literal(thread.title());
            int right = x + w - 4;
            if (thread.time() > 0) {
                String time = PhoneText.clock(thread.time());
                ui.text(time, right - ui.font.width(time), y + 4, thread.unread() > 0 ? GREEN : t.textDim());
            }
            MutableComponent shown = title.copy().withStyle(ChatFormatting.BOLD);
            if (thread.candidate()) {
                shown.append(Component.literal(" · ").withStyle(ChatFormatting.RESET))
                        .append(Component.translatable("caricraft.chat.candidate").withStyle(ChatFormatting.RESET));
            }
            ui.textClipped(shown, x + 28, y + 4, w - 70, t.text());
            Component preview = preview(snap, thread);
            int previewW = w - 36 - (thread.unread() > 0 ? 14 : 0);
            ui.textClipped(preview, x + 28, y + 16, previewW, t.textDim());
            if (thread.unread() > 0) {
                String n = String.valueOf(Math.min(99, thread.unread()));
                int bw = Math.max(9, ui.font.width(n) + 4);
                ui.round(right - bw, y + 15, right, y + 25, GREEN);
                ui.text(n, right - bw + (bw - ui.font.width(n)) / 2 + 1, y + 16, 0xFFFFFFFF);
            }
            ui.hit(x, y, x + w, y + h, () -> s.selectChat(thread.id()));
            y += h + 3;
        }
        return y - top;
    }

    private static Component preview(PhoneSnapshot snap, PhoneSnapshot.ThreadView thread) {
        if (thread.preview().isEmpty()) {
            return Component.translatable("caricraft.chat.empty");
        }
        Component text = thread.previewNpc() ? npcText(snap, thread.group() ? null : thread.id(), thread.preview(), thread.previewArgs())
                : Component.literal(thread.preview());
        if (thread.group() && !thread.previewFrom().isEmpty()) {
            return Component.literal(thread.previewFrom() + ": ").append(text);
        }
        return text;
    }

    /** Frase de un compañero, en femenino si es una compañera (la frase y los oficios que nombra). */
    private static Component npcText(PhoneSnapshot snap, String from, String key, java.util.List<String> args) {
        boolean female = false;
        if (from != null && snap.company() != null) {
            for (PhoneSnapshot.CompanionView c : snap.company().companions()) {
                if (c.id().equals(from)) {
                    female = c.female();
                }
            }
            if (snap.company().manage() != null) {
                for (PhoneSnapshot.CandidateView c : snap.company().manage().candidates()) {
                    if (c.id().equals(from)) {
                        female = c.female();
                    }
                }
            }
        }
        java.util.List<String> gendered = new java.util.ArrayList<>();
        for (String arg : args) {
            gendered.add(arg.startsWith("caricraft.") ? PhoneText.gendered(arg, female) : arg);
        }
        return PhoneText.format(snap, PhoneText.gendered(key, female), gendered);
    }

    private static void avatar(PhoneUi ui, PhoneSnapshot.ThreadView thread, int x, int y, int size) {
        ui.round(x - 1, y - 1, x + size + 1, y + size + 1, thread.group() ? GREEN : PhoneTheme.mix(GREEN, ui.theme.card(), 0.6f));
        if (thread.group()) {
            ui.item("minecraft:bell", x + (size - 16) / 2, y + (size - 16) / 2);
            return;
        }
        ResourceLocation skin = CompanionSkins.texture(thread.seed(), thread.female(), Profession.of(thread.profession()), thread.parentSeed());
        ui.g.blit(skin, x, y, size, size, 8, 8, 8, 8, 64, 64);
        ui.g.blit(skin, x, y, size, size, 40, 8, 8, 8, 64, 64);
    }

    // ---------------------------------------------------------------- conversación abierta

    /** Zona fija de arriba: con quién hablas y el campo para escribir. */
    static int header(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneSnapshot.ChatView chat = view(snap);
        PhoneSnapshot.ThreadView thread = chat == null ? null : chat.threads().stream()
                .filter(t -> t.id().equals(s.chatThread)).findFirst().orElse(null);
        if (thread != null) {
            avatar(ui, thread, x, y, 14);
            Component title = thread.group() ? Component.translatable("caricraft.chat.group",
                    thread.title().isEmpty() ? Component.translatable("caricraft.chat.village") : Component.literal(thread.title()))
                    : Component.literal(thread.title());
            ui.textClipped(title.copy().withStyle(ChatFormatting.BOLD), x + 19, y, w - 19, ui.theme.text());
            Component status = chat.typing().isEmpty() ? Component.translatable(thread.group() ? "caricraft.chat.group_members"
                    : "caricraft.chat.online") : Component.translatable("caricraft.chat.typing", String.join(", ", chat.typing()));
            ui.textClipped(status, x + 19, y + 9, w - 19, chat.typing().isEmpty() ? ui.theme.textDim() : GREEN);
        }
        PhonePages.inputRow(s, x, y + 21, w, Component.translatable("caricraft.chat.send"));
        return 35;
    }

    private static int conversation(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.ChatView chat, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        if (!s.chatThread.equals(chat.open())) {
            return ui.wrapped(Component.translatable("caricraft.phone.loading"), x, y, w, t.textDim());
        }
        List<PhoneSnapshot.MessageView> messages = chat.messages();
        if (messages.size() != s.chatSeen) {
            s.chatSeen = messages.size();
            s.scrollToBottom();
        }
        if (messages.isEmpty()) {
            y += ui.wrapped(Component.translatable(ChatLogKeys.isGroup(s.chatThread) ? "caricraft.chat.start_group" : "caricraft.chat.start"),
                    x, y, w, t.textDim()) + 4;
        }
        boolean group = ChatLogKeys.isGroup(s.chatThread);
        long lastDay = -1;
        for (PhoneSnapshot.MessageView m : messages) {
            long day = m.time() / 86_400_000L;
            if (day != lastDay) {
                lastDay = day;
                Component date = Component.literal(PhoneText.dateTime(m.time()).split(" ")[0]);
                int dw = ui.font.width(date) + 8;
                ui.round(x + (w - dw) / 2, y, x + (w + dw) / 2, y + 11, PhoneTheme.mix(t.track(), t.background(), 0.3f));
                ui.textCentered(date, x + w / 2, y + 2, t.textDim());
                y += 14;
            }
            y += bubble(ui, snap, m, group, x, y, w) + 3;
        }
        if (!chat.typing().isEmpty()) {
            Component typing = Component.translatable("caricraft.chat.typing", String.join(", ", chat.typing()));
            int bw = Math.min(w - 20, ui.font.width(typing) + 10);
            ui.round(x, y, x + bw, y + 13, t.card());
            ui.textClipped(typing, x + 5, y + 3, bw - 8, GREEN);
            y += 16;
        }
        return y - top;
    }

    private static int bubble(PhoneUi ui, PhoneSnapshot snap, PhoneSnapshot.MessageView m, boolean group, int x, int y, int w) {
        PhoneTheme t = ui.theme;
        Component text = m.npc() ? npcText(snap, m.from(), m.text(), m.args()) : Component.literal(m.text());
        int maxW = w * 4 / 5;
        int textW = Math.min(maxW - 10, Math.max(ui.font.width(text), 30));
        boolean showName = group && !m.mine();
        int nameH = showName ? 10 : 0;
        int textH = ui.wrappedHeight(text, textW);
        String time = PhoneText.clock(m.time());
        int h = nameH + textH + 14;
        int bw = Math.max(textW, showName ? ui.font.width(m.fromName()) : 0) + 10;
        bw = Math.min(maxW, Math.max(bw, ui.font.width(time) + 14));
        int bx = m.mine() ? x + w - bw : x;
        ui.round(bx, y, bx + bw, y + h, m.mine() ? MINE : t.card());
        if (showName) {
            MutableComponent name = Component.literal(m.fromName()).withStyle(ChatFormatting.BOLD);
            ui.textClipped(name, bx + 5, y + 3, bw - 10, OTHER_NAMES);
        }
        ui.wrapped(text, bx + 5, y + 3 + nameH, bw - 10, m.mine() ? MINE_TEXT : t.text());
        ui.text(time, bx + bw - 4 - ui.font.width(time), y + h - 10, m.mine() ? 0xFF5B7F66 : t.textDim());
        return h;
    }

    /** Ids especiales de las conversaciones. */
    static final class ChatLogKeys {
        private ChatLogKeys() {
        }

        static boolean isGroup(String thread) {
            return "village".equals(thread);
        }
    }
}
