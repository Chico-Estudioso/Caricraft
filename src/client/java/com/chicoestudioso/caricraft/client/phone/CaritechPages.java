package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.mech.MechData;
import com.chicoestudioso.caricraft.core.mech.MechRarity;
import com.chicoestudioso.caricraft.core.mech.MechRunes;
import com.chicoestudioso.caricraft.core.mech.MechStat;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sección Caritech del CariPhone: el Infusor mecánico. Mecaniza una herramienta de cada tipo con orbes mecánicos: cada
 * infusión ofrece 3 estadísticas al azar (con rareza, como en Brotato) y se elige una. Todo lo decide el servidor; aquí
 * solo se pinta lo que manda.
 */
final class CaritechPages {
    static final int TEAL = 0xFF2EC4B6;
    private static final int BUTTON_H = 13;
    private static final int GAP = 4;

    private CaritechPages() {
    }

    static int infuser(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        PhoneSnapshot.MechView v = snap.mech();
        if (v == null || !v.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.mech.closed"), x, y, w, t.textDim());
        }
        if (!v.owned()) {
            return PhonePages.locked(s, snap, x, y, w, "mech_infuser");
        }
        if (!v.ready()) {
            return y - top + materials(s, v, x, y, w);
        }

        // Orbes y tienda de orbes
        Component orbs = Component.translatable("caricraft.mech.orbs", v.orbs());
        int bw1 = ui.buttonWidth(buyLabel(1, v.orbPrice()));
        int bw16 = ui.buttonWidth(buyLabel(16, v.orbPackPrice()));
        int h = 24 + BUTTON_H;
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(TEAL, t.card(), 0.6f));
        ui.item("caricraft:mechanical_orb", x + 4, y + 4);
        ui.text(orbs.copy().withStyle(ChatFormatting.BOLD), x + 24, y + 8, t.text());
        ui.button(x + 4, y + 22, bw1, BUTTON_H, buyLabel(1, v.orbPrice()), afford(snap, v.orbPrice()),
                () -> s.send(PhoneAction.MECH_BUY_ORBS, "1"));
        ui.button(x + 8 + bw1, y + 22, bw16, BUTTON_H, buyLabel(16, v.orbPackPrice()), afford(snap, v.orbPackPrice()),
                () -> s.send(PhoneAction.MECH_BUY_ORBS, "16"));
        y += h + 5;

        PhoneSnapshot.MechItem selected = v.items().stream().filter(i -> i.slot() == s.mechSlot).findFirst().orElse(null);
        if (selected != null) {
            return y - top + detail(s, snap, v, selected, x, y, w);
        }
        y += ui.wrapped(Component.translatable("caricraft.mech.help", v.maxLevel()), x, y, w, t.textDim()) + 4;

        // Huecos «una por tipo»
        if (!v.slots().isEmpty()) {
            ui.text(Component.translatable("caricraft.mech.slots").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
            y += 11;
            for (Map.Entry<String, Integer> slot : v.slots().entrySet()) {
                Component kind = Component.translatable("caricraft.mech.kindtitle." + slot.getKey());
                boolean here = slot.getValue() >= 0;
                Component line = here ? Component.translatable("caricraft.mech.slot_here", kind, slot.getValue(), v.maxLevel())
                        : Component.translatable("caricraft.mech.slot_away", kind);
                Component release = Component.translatable("caricraft.mech.release");
                int rw = here ? 0 : ui.buttonWidth(release);
                int lh = Math.max(16, ui.wrappedHeight(line, w - rw - 12) + 6);
                ui.round(x, y, x + w, y + lh, t.card());
                ui.wrapped(line, x + 4, y + 4, w - rw - 12, here ? t.text() : t.textDim());
                if (!here) {
                    String id = slot.getKey();
                    boolean confirm = ("release:" + id).equals(s.mechConfirm);
                    ui.button(x + w - rw - 4, y + (lh - BUTTON_H) / 2, rw, BUTTON_H,
                            confirm ? Component.translatable("caricraft.mech.confirm") : release,
                            confirm ? PhoneUi.Style.DANGER : PhoneUi.Style.SECONDARY, () -> {
                                if (confirm) {
                                    s.mechConfirm = "";
                                    s.send(PhoneAction.MECH_RELEASE, id);
                                } else {
                                    s.mechConfirm = "release:" + id;
                                }
                            });
                }
                y += lh + 3;
            }
            y += 3;
        }

        ui.text(Component.translatable("caricraft.mech.inventory").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        if (v.items().isEmpty()) {
            return y - top + ui.wrapped(Component.translatable("caricraft.mech.no_tools"), x, y, w, t.textDim());
        }
        for (PhoneSnapshot.MechItem item : v.items()) {
            y += itemCard(s, v, item, x, y, w, false) + 3;
        }
        return y - top;
    }

    private static Component buyLabel(int count, long price) {
        return Component.translatable("caricraft.mech.buy", count, PhoneText.number(price));
    }

    private static PhoneUi.Style afford(PhoneSnapshot snap, long price) {
        return snap.balance() >= price ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED;
    }

    /** Paso 2 de la compra: entregar los bloques de diamante y esmeralda. */
    private static int materials(PhoneScreen s, PhoneSnapshot.MechView v, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        Component text = Component.translatable("caricraft.mech.materials", v.needDiamond(), v.needEmerald());
        int th = ui.wrappedHeight(text, w - 30);
        int h = Math.max(26, th + 8);
        ui.round(x, y, x + w, y + h, PhoneTheme.mix(TEAL, t.card(), 0.5f));
        ui.item("caricraft:mechanical_orb", x + 4, y + 4);
        ui.wrapped(text, x + 24, y + 4, w - 30, t.text());
        y += h + 5;
        y += requirement(s, "minecraft:diamond_block", v.diamondBlocks(), v.needDiamond(), x, y, w) + 3;
        y += requirement(s, "minecraft:emerald_block", v.emeraldBlocks(), v.needEmerald(), x, y, w) + 5;
        boolean enough = v.diamondBlocks() >= v.needDiamond() && v.emeraldBlocks() >= v.needEmerald();
        ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.mech.deliver"),
                enough ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED, () -> s.send(PhoneAction.MECH_DELIVER, ""));
        return y + BUTTON_H + 2 - top;
    }

    private static int requirement(PhoneScreen s, String item, int have, int need, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int h = 22;
        ui.round(x, y, x + w, y + h, t.card());
        ui.item(item, x + 4, y + 3);
        ui.text(PhoneText.idName(item), x + 24, y + 7, t.text());
        String count = Math.min(have, need) + " / " + need;
        ui.text(count, x + w - 6 - ui.font.width(count), y + 7, have >= need ? t.good() : t.bad());
        return h;
    }

    /** Tarjeta de una herramienta: icono, nombre, tipo y nivel. Con {@code open}, botón para volver. */
    private static int itemCard(PhoneScreen s, PhoneSnapshot.MechView v, PhoneSnapshot.MechItem item, int x, int y, int w, boolean open) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        MutableComponent name = PhoneText.idName(item.item()).copy();
        int runeColor = MechRunes.color(item.rune());
        if (runeColor >= 0) {
            name.withColor(runeColor);
        }
        Component kind = Component.translatable("caricraft.mech.kind." + item.kind());
        Component status;
        int statusColor;
        if ("totem".equals(item.kind())) {
            status = Component.translatable("caricraft.mech.totem_level", item.level());
            statusColor = item.level() > 0 ? TEAL : t.textDim();
        } else if (item.blocked()) {
            status = Component.translatable("caricraft.mech.blocked", kind);
            statusColor = t.bad();
        } else if (item.mechanized()) {
            status = Component.translatable(item.pending().isEmpty() ? "caricraft.mech.level" : "caricraft.mech.level_pending",
                    item.level(), v.maxLevel());
            statusColor = TEAL;
        } else {
            status = Component.translatable("caricraft.mech.kindtitle." + item.kind()).copy().append(" · ")
                    .append(Component.translatable("caricraft.mech.free"));
            statusColor = t.textDim();
        }
        Component action = Component.translatable(open ? "caricraft.workshop.back" : "caricraft.workshop.choose");
        int bw = ui.buttonWidth(action);
        int textWidth = w - 28 - bw - 8;
        int h = Math.max(26, 6 + ui.wrappedHeight(name, textWidth) + ui.wrappedHeight(status, textWidth) + 4);
        ui.round(x, y, x + w, y + h, open ? PhoneTheme.mix(TEAL, t.card(), 0.7f) : t.card());
        ItemStack stack = PhoneUi.stack(item.item());
        if (item.mechanized()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        ui.g.renderItem(stack, x + 5, y + 5);
        int cy = y + 4;
        cy += ui.wrapped(name, x + 26, cy, textWidth, t.text());
        ui.wrapped(status, x + 26, cy, textWidth, statusColor);
        ui.button(x + w - bw - 4, y + (h - BUTTON_H) / 2, bw, BUTTON_H, action, item.blocked() && !open ? PhoneUi.Style.DISABLED
                : PhoneUi.Style.SECONDARY, () -> {
            s.mechSlot = open ? -1 : item.slot();
            s.mechConfirm = "";
        });
        return h;
    }

    private static int detail(PhoneScreen s, PhoneSnapshot snap, PhoneSnapshot.MechView v, PhoneSnapshot.MechItem item, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += itemCard(s, v, item, x, y, w, true) + 5;
        if ("totem".equals(item.kind())) {
            y += ui.wrapped(Component.translatable("caricraft.mech.totem_help"), x, y, w, t.textDim()) + 4;
            if (item.nextCost() > 0) {
                ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.mech.totem_infuse", item.level() + 1, item.nextCost()),
                        v.orbs() >= item.nextCost() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.MECH_TOTEM, String.valueOf(item.slot())));
                y += BUTTON_H + 4;
            } else {
                y += ui.wrapped(Component.translatable("caricraft.mech.maxed", 2), x, y, w, TEAL) + 4;
            }
            return y - top;
        }
        if (item.blocked()) {
            return y - top + ui.wrapped(Component.translatable("caricraft.mech.blocked_help",
                    Component.translatable("caricraft.mech.kind." + item.kind())), x, y, w, t.textDim());
        }

        // Opciones pagadas: 3 tarjetas para elegir
        if (!item.pending().isEmpty()) {
            ui.text(Component.translatable("caricraft.mech.choose", item.level() + 1).withStyle(ChatFormatting.BOLD), x + 1, y, t.text());
            y += 12;
            for (int i = 0; i < item.pending().size(); i++) {
                MechData.Pick pick = MechData.parse(item.pending().get(i));
                if (pick == null) {
                    continue;
                }
                int index = i;
                Component label = statLine(pick.stat(), pick.value());
                Component rarity = Component.translatable("caricraft.mech.rarity." + pick.rarity().id());
                int ch = 29;
                boolean hover = ui.hovered(x, y, x + w, y + ch);
                int color = pick.rarity().color();
                ui.round(x, y, x + w, y + ch, PhoneTheme.mix(color, t.card(), hover ? 0.4f : 0.18f));
                ui.g.fill(x, y + 2, x + 3, y + ch - 2, color);
                ui.chip(rarity.copy().withStyle(ChatFormatting.BOLD), x + 7, y + 3, color, 0xFF1A1A1A);
                ui.textClipped(label, x + 7, y + 18, w - 12, t.text());
                ui.hit(x, y, x + w, y + ch, () -> s.send(PhoneAction.MECH_CHOOSE, String.valueOf(item.slot()), String.valueOf(index)));
                y += ch + 3;
            }
            Component reroll = Component.translatable("caricraft.mech.reroll", item.rerollCost());
            ui.button(x, y, w, BUTTON_H, reroll, v.orbs() >= item.rerollCost() ? PhoneUi.Style.SECONDARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.MECH_REROLL, String.valueOf(item.slot())));
            y += BUTTON_H + 6;
        } else if (item.nextCost() > 0) {
            Component infuse = Component.translatable(item.mechanized() ? "caricraft.mech.infuse" : "caricraft.mech.mechanize",
                    item.level() + 1, item.nextCost());
            ui.button(x, y, w, BUTTON_H + 2, infuse, v.orbs() >= item.nextCost() ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.MECH_INFUSE, String.valueOf(item.slot())));
            y += BUTTON_H + 6;
        } else {
            y += ui.wrapped(Component.translatable("caricraft.mech.maxed", v.maxLevel()), x, y, w, TEAL) + 4;
        }

        // Lo que ya tiene
        if (!item.picks().isEmpty()) {
            ui.text(Component.translatable("caricraft.mech.stats").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
            y += 11;
            MechData data = new MechData();
            data.picks.addAll(item.picks());
            Map<MechStat, Double> totals = data.totals();
            for (Map.Entry<MechStat, Double> entry : totals.entrySet()) {
                MechRarity best = bestRarity(item.picks(), entry.getKey());
                Component line = statLine(entry.getKey(), entry.getValue());
                boolean capped = entry.getValue() >= entry.getKey().cap() - 1e-9;
                if (capped) {
                    line = line.copy().append(" ").append(Component.translatable("caricraft.mech.capped"));
                }
                ui.textClipped(line, x + 4, y, w - 8, best == MechRarity.COMMON ? t.text() : best.color());
                y += 10;
            }
            y += 4;
        }

        if (item.mechanized()) {
            // Runa de color
            ui.text(Component.translatable("caricraft.mech.rune", PhoneText.number(v.runePrice())).withStyle(ChatFormatting.BOLD),
                    x + 1, y, t.textDim());
            y += 11;
            List<String> colors = List.copyOf(MechRunes.COLORS.keySet());
            int size = Math.min(16, (w - (colors.size() - 1) * 3) / colors.size());
            for (int i = 0; i < colors.size(); i++) {
                String color = colors.get(i);
                int cx = x + i * (size + 3);
                int rgb = 0xFF000000 | MechRunes.color(color);
                boolean current = color.equals(item.rune());
                if (current) {
                    ui.round(cx - 1, y - 1, cx + size + 1, y + size + 1, 0xFFFFFFFF);
                }
                ui.round(cx, y, cx + size, y + size, rgb);
                ui.hit(cx, y, cx + size, y + size, () -> {
                    if (!current) {
                        s.send(PhoneAction.MECH_RUNE, String.valueOf(item.slot()), color);
                    }
                });
            }
            y += size + 4;
            if (!item.rune().isEmpty()) {
                Component remove = Component.translatable("caricraft.mech.rune_remove");
                int rw = ui.buttonWidth(remove);
                ui.button(x, y, rw, BUTTON_H, remove, PhoneUi.Style.SECONDARY, () -> s.send(PhoneAction.MECH_RUNE, String.valueOf(item.slot()), ""));
                y += BUTTON_H + 4;
            }
            y += 3;

            // Desmontar (dos toques)
            boolean confirm = ("disassemble:" + item.slot()).equals(s.mechConfirm);
            Component label = confirm ? Component.translatable("caricraft.mech.disassemble_confirm", item.refund())
                    : Component.translatable("caricraft.mech.disassemble", item.refund());
            ui.button(x, y, w, BUTTON_H + 2, label, confirm ? PhoneUi.Style.DANGER : PhoneUi.Style.SECONDARY, () -> {
                if (confirm) {
                    s.mechConfirm = "";
                    s.send(PhoneAction.MECH_DISASSEMBLE, String.valueOf(item.slot()));
                } else {
                    s.mechConfirm = "disassemble:" + item.slot();
                }
            });
            y += BUTTON_H + 4;
            y += ui.wrapped(Component.translatable("caricraft.mech.disassemble_help"), x, y, w, t.textDim());
        }
        return y - top;
    }

    private static MechRarity bestRarity(List<String> picks, MechStat stat) {
        MechRarity best = MechRarity.COMMON;
        for (String key : picks) {
            MechData.Pick pick = MechData.parse(key);
            if (pick != null && pick.stat() == stat && pick.rarity().ordinal() > best.ordinal()) {
                best = pick.rarity();
            }
        }
        return best;
    }

    /** «+1,5 de daño» o «+8 % de crítico». */
    static Component statLine(MechStat stat, double value) {
        return Component.translatable("caricraft.mech.stat." + stat.id(), format(stat, value));
    }

    static String format(MechStat stat, double value) {
        if (stat.unit() == MechStat.Unit.PERCENT) {
            double percent = value * 100;
            return (Math.abs(percent - Math.round(percent)) < 1e-6 ? String.valueOf(Math.round(percent))
                    : String.format(Locale.ROOT, "%.1f", percent).replace('.', ',')) + " %";
        }
        return Math.abs(value - Math.round(value)) < 1e-6 ? String.valueOf(Math.round(value))
                : String.format(Locale.ROOT, "%.2f", value).replaceAll("0+$", "").replace('.', ',');
    }

    /** App Acuñadoras: las del dúo, lo que llevan acuñado y recogerlo (solo de noche). */
    static int minters(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        PhoneSnapshot.CaritechView v = snap.caritech();
        if (v == null || !v.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.mech.closed"), x, y, w, t.textDim());
        }
        int gold = 0xFFD4A017;
        Component head = Component.translatable(v.night() ? "caricraft.minters.night" : "caricraft.minters.day");
        int hh = Math.max(26, ui.wrappedHeight(head, w - 30) + 8);
        ui.round(x, y, x + w, y + hh, PhoneTheme.mix(gold, t.card(), v.night() ? 0.55f : 0.25f));
        ui.item("caricraft:minter", x + 4, y + 4);
        ui.wrapped(head, x + 24, y + 4, w - 30, t.text());
        y += hh + 4;
        y += ui.wrapped(Component.translatable("caricraft.minters.help", v.minters().size(), v.maxMinters()), x, y, w, t.textDim()) + 5;
        for (PhoneSnapshot.MinterView m : v.minters()) {
            Component where = Component.translatable("caricraft.minters.where", m.x(), m.y(), m.z(), PhoneText.dimensionName(m.dimension()), m.placer());
            Component inside = m.loaded()
                    ? Component.translatable("caricraft.minters.inside", PhoneText.number(m.minted()), PhoneText.number(m.cap()),
                    PhoneText.number(m.working() ? m.rate() : 0))
                    : Component.translatable("caricraft.minters.unloaded");
            Component collect = Component.translatable("caricraft.minters.collect");
            int bw = ui.buttonWidth(collect);
            int tw = w - bw - 12;
            int h = Math.max(24, ui.wrappedHeight(where, tw) + ui.wrappedHeight(inside, tw) + 8);
            ui.round(x, y, x + w, y + h, t.card());
            int cy = y + 4;
            cy += ui.wrapped(where, x + 4, cy, tw, t.text());
            ui.wrapped(inside, x + 4, cy, tw, m.loaded() ? gold : t.textDim());
            boolean can = v.night() && m.loaded() && m.minted() > 0;
            ui.button(x + w - bw - 4, y + (h - BUTTON_H) / 2, bw, BUTTON_H, collect, can ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.MINTER_COLLECT, m.key()));
            y += h + 3;
        }
        if (v.minters().isEmpty()) {
            y += ui.wrapped(Component.translatable("caricraft.minters.none"), x, y, w, t.textDim());
        }
        return y - top;
    }

    /**
     * App Gigaconstructor (Caritech 4): abre el Gigaconstructor si hay una mesa de crafteo cerca y explica los gadgets. Lo de
     * dentro (fabricar y cargar) es un menú con huecos del servidor.
     */
    static int giga(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        int blue = 0xFF4CC9F0;
        Component head = Component.translatable("caricraft.giga.head");
        int hh = Math.max(26, ui.wrappedHeight(head, w - 30) + 8);
        ui.round(x, y, x + w, y + hh, PhoneTheme.mix(blue, t.card(), 0.45f));
        ui.item("caricraft:building_gadget", x + 4, y + 4);
        ui.wrapped(head, x + 24, y + 4, w - 30, t.text());
        y += hh + 4;
        ui.button(x, y, w, BUTTON_H + 2, Component.translatable("caricraft.giga.open"), PhoneUi.Style.PRIMARY,
                () -> s.send(PhoneAction.GIGA_OPEN, ""));
        y += BUTTON_H + 6;
        y += ui.wrapped(Component.translatable("caricraft.giga.table"), x, y, w, t.textDim()) + 6;
        String[][] gadgets = {{"building_gadget", "building"}, {"exchanging_gadget", "exchanging"},
                {"destruction_gadget", "destruction"}, {"copy_paste_gadget", "copy_paste"}, {"battery_pack", "battery_pack"}};
        for (String[] g : gadgets) {
            Component name = Component.translatable("item.caricraft." + g[0]).withStyle(ChatFormatting.BOLD);
            Component text = Component.translatable("caricraft.giga.about." + g[1]);
            int h = Math.max(24, 4 + 10 + ui.wrappedHeight(text, w - 28) + 4);
            ui.round(x, y, x + w, y + h, t.card());
            ui.item("caricraft:" + g[0], x + 4, y + 4);
            ui.text(name, x + 24, y + 4, t.text());
            ui.wrapped(text, x + 24, y + 14, w - 28, t.textDim());
            y += h + 3;
        }
        y += 3;
        ui.text(Component.translatable("caricraft.giga.controls_title").withStyle(ChatFormatting.BOLD), x + 1, y, t.textDim());
        y += 11;
        y += ui.wrapped(Component.translatable("caricraft.giga.controls"), x, y, w, t.text()) + 4;
        return y - top;
    }
}
