package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.ranch.BreedingClock;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import com.chicoestudioso.caricraft.network.RanchEggsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/**
 * Pestaña Ranchos del CobbleCentro: los ranchos vinculados, sus Pokémon y su crianza con Cobbreeding (huevos, cuánto falta
 * para el siguiente y los datos de cada huevo), con botones para sacar un huevo al inventario o tirarlo. Los datos llegan
 * en un {@link RanchEggsPayload} que se pide cada dos segundos mientras la pestaña está abierta; entre medias, la cuenta
 * atrás avanza sola.
 */
public final class CobbleRanchPages {
    private static final String[] IV_KEYS = {"hp", "atk", "def", "spa", "spd", "spe"};
    private static final int SLOT = 22;
    /** Lo que dura armado un botón que hay que pulsar dos veces (ms). */
    private static final long ARMED_MS = 3000;

    private static RanchEggsPayload latest;
    private static long receivedAt;

    private final CobbleCentroScreen s;
    /** Huevo elegido: clave del rancho y hueco. */
    private String pickedRanch;
    private int pickedSlot = -1;
    /** Botón de dos pulsaciones armado («trash:clave#hueco» o «unlink:clave») y cuándo. */
    private String armed;
    private long armedAt;

    CobbleRanchPages(CobbleCentroScreen screen) {
        this.s = screen;
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(RanchEggsPayload.TYPE, (payload, context) -> {
            latest = payload;
            receivedAt = System.currentTimeMillis();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> latest = null);
    }

    /** Lo último que ha llegado del servidor, o {@code null}. */
    public static RanchEggsPayload latest() {
        return latest;
    }

    /** Pide la lista al servidor (sin el freno de los dobles clics: es automático). */
    void request() {
        if (ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
            ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.CV_RANCH, "list", ""));
        }
    }

    private boolean armed(String what) {
        return what.equals(armed) && System.currentTimeMillis() - armedAt < ARMED_MS;
    }

    private void arm(String what) {
        armed = what;
        armedAt = System.currentTimeMillis();
    }

    int ranch(int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = CobbleCentroScreen.THEME;
        int top = y;
        RanchEggsPayload data = latest;
        Component count = data == null ? null : Component.translatable("caricraft.ranch.count", data.ranches().size(), data.max());
        y += s.sectionTitle(Component.translatable("caricraft.cc.tab.ranch"), count, x, y, w);
        if (data == null) {
            return y - top + ui.wrapped(Component.translatable("caricraft.phone.loading"), x, y, w, t.textDim());
        }
        y += ui.wrapped(Component.translatable("caricraft.ranch.help"), x, y, w, t.textDim()) + 4;
        if (!data.available()) {
            Component warn = Component.translatable("caricraft.ranch.no_breeding");
            int h = ui.wrappedHeight(warn, w - 12) + 8;
            ui.round(x, y, x + w, y + h, PhoneTheme.mix(t.bad(), t.card(), 0.7f));
            ui.wrapped(warn, x + 6, y + 4, w - 12, t.text());
            y += h + 4;
        } else if (data.encrypted()) {
            y += ui.wrapped(Component.translatable("caricraft.ranch.encrypted"), x, y, w, CobbleCentroScreen.GOLD) + 4;
        }
        boolean full = data.ranches().size() >= data.max();
        ui.button(x, y, w, 18, Component.translatable("caricraft.ranch.link"), full ? PhoneUi.Style.DISABLED : PhoneUi.Style.PRIMARY,
                () -> {
                    if (!full) {
                        s.send(PhoneAction.CV_RANCH, "link", "");
                    }
                });
        y += 24;
        if (data.ranches().isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.ranch.none"), x, y, w, t.textDim()) + 4;
        }
        long elapsed = (System.currentTimeMillis() - receivedAt) / 50;
        for (RanchEggsPayload.Ranch ranch : data.ranches()) {
            y += card(data, ranch, elapsed, x, y, w) + 6;
        }
        return y - top;
    }

    // ---------------------------------------------------------------- tarjeta de un rancho

    private int card(RanchEggsPayload data, RanchEggsPayload.Ranch r, long elapsed, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = CobbleCentroScreen.THEME;
        int accent = color(r);
        int inner = w - 16;
        Component where = where(r);
        Component mons = mons(r);
        Component status = status(data, r, elapsed);
        RanchEggsPayload.Egg picked = picked(r);
        boolean unlinkArmed = armed("unlink:" + r.key());

        int h = 6 + 12 + ui.wrappedHeight(where, inner) + 2;
        if (mons != null) {
            h += ui.wrappedHeight(mons, inner) + 2;
        }
        h += ui.wrappedHeight(status, inner) + 4;
        boolean eggs = data.available() && r.source() != RanchEggsPayload.GONE && r.source() != RanchEggsPayload.UNKNOWN;
        if (eggs) {
            h += SLOT + 4;
        }
        if (picked != null) {
            h += detailHeight(data, r, picked, inner) + 4;
        }
        h += 4;

        ui.round(x, y, x + w, y + h, PhoneTheme.mix(t.card(), accent, 0.1f));
        ui.g.fill(x, y, x + 3, y + h, accent);
        int tx = x + 9;
        int ty = y + 6;
        ui.item("cobblemon:pasture", tx - 2, ty - 3);
        Component title = Component.translatable("caricraft.ranch.title", r.x(), r.y(), r.z()).copy().withStyle(ChatFormatting.BOLD);
        int closeW = unlinkArmed ? ui.buttonWidth(Component.translatable("caricraft.ranch.unlink_confirm")) : 14;
        Component chip = Component.translatable("caricraft.ranch.state." + state(r));
        int chipW = s.ui.font.width(chip) + 6;
        ui.textClipped(title, tx + 16, ty, inner - 16 - closeW - chipW - 8, t.text());
        ui.chip(chip, x + w - 8 - closeW - 4 - chipW, ty - 2, PhoneTheme.mix(accent, t.card(), 0.35f), 0xFFFFFFFF);
        if (unlinkArmed) {
            ui.button(x + w - 6 - closeW, ty - 3, closeW, 14, Component.translatable("caricraft.ranch.unlink_confirm"), PhoneUi.Style.DANGER,
                    () -> {
                        armed = null;
                        s.send(PhoneAction.CV_RANCH, "unlink", r.key());
                    });
        } else {
            ui.button(x + w - 6 - closeW, ty - 3, closeW, 14, Component.literal("✕"), PhoneUi.Style.SECONDARY, () -> arm("unlink:" + r.key()));
        }
        ty += 12;
        ty += ui.wrapped(where, tx, ty, inner, t.textDim()) + 2;
        if (mons != null) {
            ty += ui.wrapped(mons, tx, ty, inner, t.text()) + 2;
        }
        ty += ui.wrapped(status, tx, ty, inner, statusColor(data, r)) + 4;
        if (eggs) {
            slots(r, tx, ty);
            ty += SLOT + 4;
        }
        if (picked != null) {
            detail(data, r, picked, tx, ty, inner);
        }
        return h;
    }

    /** Los huecos de huevos: los que hay con su icono (se tocan para ver sus datos) y los vacíos. */
    private void slots(RanchEggsPayload.Ranch r, int x, int y) {
        PhoneUi ui = s.ui;
        PhoneTheme t = CobbleCentroScreen.THEME;
        int capacity = Math.max(r.capacity(), r.eggs().stream().mapToInt(e -> e.slot() + 1).max().orElse(0));
        for (int slot = 0; slot < capacity; slot++) {
            int sx = x + slot * (SLOT + 4);
            RanchEggsPayload.Egg egg = egg(r, slot);
            boolean selected = egg != null && r.key().equals(pickedRanch) && slot == pickedSlot;
            boolean hover = egg != null && ui.hovered(sx, y, sx + SLOT, y + SLOT);
            int bg = selected ? PhoneTheme.mix(t.accent(), t.card(), 0.45f) : hover ? t.cardHover() : PhoneTheme.mix(t.background(), t.card(), 0.4f);
            ui.round(sx, y, sx + SLOT, y + SLOT, bg);
            if (egg == null) {
                continue;
            }
            ui.item(egg.item(), sx + 3, y + 3);
            if (egg.shiny()) {
                ui.text("★", sx + SLOT - 7, y + 1, CobbleCentroScreen.SHINY);
            }
            int index = slot;
            ui.hit(sx, y, sx + SLOT, y + SLOT, () -> {
                if (r.key().equals(pickedRanch) && pickedSlot == index) {
                    pickedRanch = null;
                    pickedSlot = -1;
                } else {
                    pickedRanch = r.key();
                    pickedSlot = index;
                }
            });
        }
        if (r.eggs().isEmpty()) {
            ui.text(Component.translatable("caricraft.ranch.no_eggs"), x + capacity * (SLOT + 4) + 2, y + 7, t.textDim());
        }
    }

    // ---------------------------------------------------------------- ficha de un huevo

    private int detailHeight(RanchEggsPayload data, RanchEggsPayload.Ranch r, RanchEggsPayload.Egg egg, int w) {
        PhoneUi ui = s.ui;
        int h = 6 + 11;
        for (Component line : detailLines(egg)) {
            h += ui.wrappedHeight(line, w - 12) + 1;
        }
        if (r.has(RanchEggsPayload.EDIT)) {
            h += 22;
        }
        return h + 4;
    }

    private java.util.List<Component> detailLines(RanchEggsPayload.Egg egg) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        if (egg.hidden()) {
            lines.add(Component.translatable("caricraft.ranch.egg_hidden"));
        } else {
            MutableComponent traits = Component.empty();
            if (!egg.nature().isEmpty()) {
                traits.append(Component.translatable("caricraft.ranch.nature", nature(egg.nature())));
            }
            if (!egg.ability().isEmpty()) {
                if (!traits.getString().isEmpty()) {
                    traits.append(" · ");
                }
                traits.append(Component.translatable("caricraft.ranch.ability", ability(egg.ability())));
            }
            if (!traits.getString().isEmpty()) {
                lines.add(traits);
            }
            lines.add(ivs(egg.ivs()));
        }
        if (egg.hatch() >= 0) {
            lines.add(Component.translatable("caricraft.ranch.hatch", BreedingClock.clock(egg.hatch())));
        }
        return lines;
    }

    private void detail(RanchEggsPayload data, RanchEggsPayload.Ranch r, RanchEggsPayload.Egg egg, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = CobbleCentroScreen.THEME;
        int h = detailHeight(data, r, egg, w);
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(t.background(), t.card(), 0.55f));
        int ty = y + 5;
        ui.textClipped(eggTitle(egg), x + 6, ty, w - 12, egg.shiny() ? CobbleCentroScreen.SHINY : t.text());
        ty += 11;
        for (Component line : detailLines(egg)) {
            ty += ui.wrapped(line, x + 6, ty, w - 12, t.textDim()) + 1;
        }
        if (!r.has(RanchEggsPayload.EDIT)) {
            return;
        }
        ty += 3;
        int half = (w - 16) / 2;
        String target = r.key() + "#" + egg.slot();
        ui.button(x + 6, ty, half, 16, Component.translatable("caricraft.ranch.take"), PhoneUi.Style.GOOD, () -> {
            pickedSlot = -1;
            s.send(PhoneAction.CV_RANCH, "take", target);
        });
        boolean trashArmed = armed("trash:" + target);
        ui.button(x + 10 + half, ty, half, 16, Component.translatable(trashArmed ? "caricraft.ranch.trash_confirm" : "caricraft.ranch.trash"),
                PhoneUi.Style.DANGER, () -> {
                    if (trashArmed) {
                        armed = null;
                        pickedSlot = -1;
                        s.send(PhoneAction.CV_RANCH, "trash", target);
                    } else {
                        arm("trash:" + target);
                    }
                });
    }

    private static Component eggTitle(RanchEggsPayload.Egg egg) {
        MutableComponent title = Component.empty();
        title.append(egg.species().isEmpty() ? Component.translatable("caricraft.ranch.egg_unknown")
                : CobbleCentroScreen.species(egg.species()).copy().withStyle(ChatFormatting.BOLD));
        if (!egg.form().isEmpty()) {
            title.append(Component.literal(" (" + prettify(egg.form()) + ")"));
        }
        if (egg.shiny()) {
            title.append(Component.literal(" ★"));
        }
        title.append(gender(egg.gender()));
        return title;
    }

    /** Los seis IVs con color: 31 en dorado, altos en verde y bajos en rojo; y cuántos perfectos. */
    private static Component ivs(int[] ivs) {
        MutableComponent line = Component.translatable("caricraft.ranch.ivs");
        for (int i = 0; i < IV_KEYS.length; i++) {
            int iv = i < ivs.length ? ivs[i] : -1;
            line.append(Component.literal(i == 0 ? " " : " · ").withStyle(ChatFormatting.DARK_GRAY));
            line.append(Component.translatable("caricraft.ranch.iv." + IV_KEYS[i]).withStyle(ChatFormatting.GRAY));
            ChatFormatting color = iv < 0 ? ChatFormatting.DARK_GRAY : iv >= 31 ? ChatFormatting.GOLD : iv >= 25 ? ChatFormatting.GREEN
                    : iv <= 5 ? ChatFormatting.RED : ChatFormatting.WHITE;
            line.append(Component.literal(" " + (iv < 0 ? "?" : String.valueOf(iv))).withStyle(color));
        }
        int perfect = BreedingClock.perfectIvs(ivs);
        if (perfect > 0) {
            line.append(Component.translatable("caricraft.ranch.ivs_perfect", perfect).withStyle(ChatFormatting.GOLD));
        }
        return line;
    }

    // ---------------------------------------------------------------- textos

    private static Component where(RanchEggsPayload.Ranch r) {
        MutableComponent line = r.distance() >= 0 ? Component.translatable("caricraft.ranch.distance", r.distance())
                : Component.translatable("caricraft.ranch.other_dimension", PhoneText.idName(r.dimension()));
        if (!r.owner().isEmpty()) {
            line.append(Component.translatable("caricraft.ranch.owner", r.owner()));
        }
        return line;
    }

    private static Component mons(RanchEggsPayload.Ranch r) {
        if (r.mons().isEmpty()) {
            return r.source() == RanchEggsPayload.LIVE ? Component.translatable("caricraft.ranch.mons_none") : null;
        }
        MutableComponent line = Component.translatable("caricraft.ranch.mons");
        boolean first = true;
        for (RanchEggsPayload.Mon mon : r.mons()) {
            line.append(Component.literal(first ? " " : ", "));
            first = false;
            line.append(CobbleCentroScreen.species(mon.species()));
            if (mon.shiny()) {
                line.append(Component.literal("★").withStyle(ChatFormatting.GOLD));
            }
            line.append(gender(mon.gender()));
            line.append(Component.translatable("caricraft.ranch.level", mon.level()).withStyle(ChatFormatting.GRAY));
        }
        return line;
    }

    /** Cómo va la crianza: cuánto falta (con la cuenta atrás), si está lleno, parado o pendiente de cargarse. */
    private static Component status(RanchEggsPayload data, RanchEggsPayload.Ranch r, long elapsed) {
        switch (r.source()) {
            case RanchEggsPayload.GONE:
                return Component.translatable("caricraft.ranch.gone");
            case RanchEggsPayload.UNKNOWN:
                return Component.translatable("caricraft.ranch.reading");
            default:
                break;
        }
        if (!data.available()) {
            return Component.translatable(r.source() == RanchEggsPayload.LIVE ? "caricraft.ranch.live" : "caricraft.ranch.paused_plain");
        }
        int eggs = r.eggs().size();
        Component count = Component.translatable("caricraft.ranch.eggs", eggs, r.capacity());
        Component clock;
        if (r.source() == RanchEggsPayload.SAVED) {
            clock = Component.translatable("caricraft.ranch.saved");
        } else if (r.next() == BreedingClock.FULL) {
            clock = Component.translatable("caricraft.ranch.full");
        } else if (r.next() == BreedingClock.STOPPED) {
            clock = Component.translatable(!r.has(RanchEggsPayload.BREEDING) ? "caricraft.ranch.off"
                    : !r.has(RanchEggsPayload.PAIR) ? "caricraft.ranch.no_pair" : "caricraft.ranch.waiting");
        } else {
            long left = Math.max(0, r.next() - elapsed);
            boolean paused = r.source() == RanchEggsPayload.PAUSED;
            if (left <= 0) {
                clock = Component.translatable(paused ? "caricraft.ranch.ready_paused" : "caricraft.ranch.ready");
            } else {
                clock = Component.translatable(paused ? "caricraft.ranch.next_paused" : "caricraft.ranch.next", BreedingClock.clock(left));
            }
        }
        MutableComponent line = Component.empty().append(count).append(" · ").append(clock);
        if (r.source() == RanchEggsPayload.PAUSED && r.caughtUp() > eggs) {
            line.append(Component.translatable("caricraft.ranch.caught_up", r.caughtUp()));
        }
        return line;
    }

    private static int statusColor(RanchEggsPayload data, RanchEggsPayload.Ranch r) {
        PhoneTheme t = CobbleCentroScreen.THEME;
        if (r.source() == RanchEggsPayload.GONE) {
            return t.bad();
        }
        if (!data.available() || r.source() == RanchEggsPayload.UNKNOWN || r.source() == RanchEggsPayload.SAVED) {
            return t.textDim();
        }
        if (r.next() == BreedingClock.FULL) {
            return CobbleCentroScreen.GOLD;
        }
        return r.next() == BreedingClock.STOPPED ? t.bad() : t.text();
    }

    /** Clave del estado para la etiqueta de la tarjeta. */
    private static String state(RanchEggsPayload.Ranch r) {
        return switch (r.source()) {
            case RanchEggsPayload.GONE -> "gone";
            case RanchEggsPayload.UNKNOWN -> "reading";
            case RanchEggsPayload.SAVED -> "saved";
            case RanchEggsPayload.PAUSED -> "paused";
            default -> latest != null && !latest.available() ? "loaded" : r.next() == BreedingClock.FULL ? "full" : r.next() == BreedingClock.STOPPED ? "stopped" : "breeding";
        };
    }

    private static int color(RanchEggsPayload.Ranch r) {
        return switch (state(r)) {
            case "breeding", "loaded" -> 0xFF2EC27E;
            case "full" -> 0xFFFFB703;
            case "paused", "saved" -> 0xFF4C8DFF;
            case "gone", "stopped" -> 0xFFE5484D;
            default -> 0xFF8A97AD;
        };
    }

    private static Component gender(String gender) {
        return switch (gender) {
            case "male" -> Component.literal(" ♂").withStyle(ChatFormatting.AQUA);
            case "female" -> Component.literal(" ♀").withStyle(ChatFormatting.LIGHT_PURPLE);
            default -> Component.empty();
        };
    }

    private static Component nature(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        String key = "cobblemon.nature." + path;
        return I18n.exists(key) ? Component.translatable(key) : Component.literal(prettify(path));
    }

    private static Component ability(String name) {
        String key = "cobblemon.ability." + name;
        return I18n.exists(key) ? Component.translatable(key) : Component.literal(prettify(name));
    }

    private static String prettify(String path) {
        String spaced = path.replace('_', ' ').replace('-', ' ');
        return spaced.isEmpty() ? spaced : spaced.substring(0, 1).toUpperCase(Locale.ROOT) + spaced.substring(1);
    }

    private static RanchEggsPayload.Egg egg(RanchEggsPayload.Ranch r, int slot) {
        for (RanchEggsPayload.Egg egg : r.eggs()) {
            if (egg.slot() == slot) {
                return egg;
            }
        }
        return null;
    }

    private RanchEggsPayload.Egg picked(RanchEggsPayload.Ranch r) {
        return r.key().equals(pickedRanch) && pickedSlot >= 0 ? egg(r, pickedSlot) : null;
    }
}
