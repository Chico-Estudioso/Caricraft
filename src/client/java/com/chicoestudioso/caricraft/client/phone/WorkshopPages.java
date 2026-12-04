package com.chicoestudioso.caricraft.client.phone;

import com.chicoestudioso.caricraft.core.enchanting.EnchantingRules;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * App Taller: el Infusor de encantamientos (junto a una mesa de encantamientos) y el Desencantador (junto a un afilador).
 * Se abre también con clic derecho del CariPhone sobre la mesa o el afilador. Los costes se calculan aquí solo para
 * mostrarlos: el servidor los vuelve a calcular y comprueba todo.
 */
final class WorkshopPages {
    static final int PURPLE = 0xFF5A189A;
    private static final int BUTTON_H = 13;
    private static final int GAP = 4;

    private WorkshopPages() {
    }

    static int workshop(PhoneScreen s, PhoneSnapshot snap, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        PhoneSnapshot.WorkshopView v = snap.workshop();
        if (v == null || !v.enabled()) {
            return ui.wrapped(Component.translatable("caricraft.workshop.closed"), x, y, w, t.textDim());
        }
        boolean infuser = !"disenchanter".equals(s.workshopTab);
        PhoneSnapshot.InfuserLock lock = v.infuserLock();
        // Pestañas
        int tabWidth = (w - GAP) / 2;
        Component infuserTab = Component.translatable("caricraft.workshop.tab.infuser");
        if (lock != null) {
            infuserTab = Component.literal("🔒 ").append(infuserTab);
        }
        ui.button(x, y, tabWidth, BUTTON_H + 2, infuserTab,
                infuser ? PhoneUi.Style.PRIMARY : PhoneUi.Style.SECONDARY, () -> select(s, "infuser"));
        ui.button(x + tabWidth + GAP, y, tabWidth, BUTTON_H + 2, Component.translatable("caricraft.workshop.tab.disenchanter"),
                infuser ? PhoneUi.Style.SECONDARY : PhoneUi.Style.PRIMARY, () -> select(s, "disenchanter"));
        y += BUTTON_H + 8;

        if (infuser && lock != null) {
            // Infusor cerrado hasta cierta categoría y nivel del Desafío Dúo.
            Component text = lock.tier().isEmpty()
                    ? Component.translatable("caricraft.workshop.locked_level", lock.level(), lock.levelNow())
                    : Component.translatable("caricraft.workshop.locked", Component.translatable(lock.tier()), lock.level(),
                    Component.translatable(lock.tierNow()), lock.levelNow());
            int h = Math.max(24, ui.wrappedHeight(text, w - 30) + 8);
            ui.round(x, y, x + w, y + h, PhoneTheme.mix(t.bad(), t.card(), 0.25f));
            ui.item("minecraft:enchanting_table", x + 4, y + 4);
            ui.wrapped(text, x + 24, y + 4, w - 30, t.text());
            return y + h - top;
        }

        // Estado: mesa o afilador cerca, estanterías, experiencia, lapislázuli y libros
        boolean near = infuser ? v.table() : v.grindstone();
        Component status = near
                ? (infuser
                ? Component.translatable("caricraft.workshop.table_status", v.shelves(), EnchantingRules.MAX_SHELVES, v.xpLevel(), v.lapis())
                : Component.translatable("caricraft.workshop.grindstone_status", v.xpLevel(), v.books()))
                : Component.translatable(infuser ? "caricraft.workshop.no_table" : "caricraft.workshop.no_grindstone", v.range());
        int statusH = ui.wrappedHeight(status, w - 30) + 8;
        ui.round(x, y, x + w, y + Math.max(24, statusH), PhoneTheme.mix(PURPLE, t.card(), near ? 0.55f : 0.25f));
        ui.item(infuser ? "minecraft:enchanting_table" : "minecraft:grindstone", x + 4, y + 4);
        ui.wrapped(status, x + 24, y + 4, w - 30, near ? t.text() : t.textDim());
        y += Math.max(24, statusH) + 4;
        boolean choosing = s.workshopSlot < 0 || v.items().stream().noneMatch(item -> item.slot() == s.workshopSlot);
        if (choosing || !near) {
            // Con un objeto elegido no se repite la explicación: así los niveles quedan a la vista.
            y += ui.wrapped(Component.translatable(infuser ? "caricraft.workshop.help.infuser" : "caricraft.workshop.help.disenchanter",
                    v.range()), x, y, w, t.textDim()) + 4;
        }
        if (!near) {
            return y - top;
        }

        List<PhoneSnapshot.WorkshopItem> items = v.items().stream()
                .filter(item -> infuser ? !item.options().isEmpty() : disenchantable(item) > 0).toList();
        if (items.isEmpty()) {
            return y - top + ui.wrapped(Component.translatable(infuser ? "caricraft.workshop.nothing.infuser" : "caricraft.workshop.nothing.disenchanter"),
                    x, y, w, t.textDim());
        }
        PhoneSnapshot.WorkshopItem selected = items.stream().filter(item -> item.slot() == s.workshopSlot).findFirst().orElse(null);
        if (selected != null) {
            y += itemHeader(s, selected, x, y, w, true) + 4;
            y += infuser ? infuseOptions(s, v, selected, x, y, w) : disenchantOptions(s, v, selected, x, y, w);
            return y - top;
        }
        for (PhoneSnapshot.WorkshopItem item : items) {
            y += itemHeader(s, item, x, y, w, false) + 3;
        }
        return y - top;
    }

    private static void select(PhoneScreen s, String tab) {
        s.workshopTab = tab;
        s.workshopSlot = -1;
    }

    private static int disenchantable(PhoneSnapshot.WorkshopItem item) {
        int count = (int) item.enchantments().stream().filter(e -> !item.curses().contains(id(e))).count();
        boolean enchantedBook = item.item().equals("minecraft:enchanted_book");
        return enchantedBook && item.enchantments().size() <= 1 ? 0 : count;
    }

    /** Tarjeta de un objeto: icono, nombre y lo que tiene. Con {@code open}, botón para volver a la lista. */
    private static int itemHeader(PhoneScreen s, PhoneSnapshot.WorkshopItem item, int x, int y, int w, boolean open) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        Component name = item.count() > 1
                ? Component.translatable("caricraft.phone.market.offer", item.count(), PhoneText.idName(item.item()))
                : PhoneText.idName(item.item());
        Component current = current(item);
        Component action = Component.translatable(open ? "caricraft.workshop.back" : "caricraft.workshop.choose");
        int bw = ui.buttonWidth(action);
        int textWidth = w - 28 - bw - 8;
        int h = Math.max(26, 6 + ui.wrappedHeight(name, textWidth) + (current == null ? 0 : ui.wrappedHeight(current, textWidth)) + 4);
        ui.round(x, y, x + w, y + h, open ? PhoneTheme.mix(PURPLE, t.card(), 0.7f) : t.card());
        ItemStack stack = PhoneUi.stack(item.item());
        if (!item.enchantments().isEmpty()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        ui.g.renderItem(stack, x + 5, y + 5);
        int cy = y + 4;
        cy += ui.wrapped(name, x + 26, cy, textWidth, t.text());
        if (current != null) {
            ui.wrapped(current, x + 26, cy, textWidth, 0xFFB98CFF);
        }
        ui.button(x + w - bw - 4, y + (h - BUTTON_H) / 2, bw, BUTTON_H, action, PhoneUi.Style.SECONDARY,
                () -> s.workshopSlot = open ? -1 : item.slot());
        return h;
    }

    private static int infuseOptions(PhoneScreen s, PhoneSnapshot.WorkshopView v, PhoneSnapshot.WorkshopItem item, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += ui.wrapped(Component.translatable(v.useLapis() ? "caricraft.workshop.cost_help" : "caricraft.workshop.cost_help_nolapis"),
                x, y, w, t.textDim()) + 4;
        if (item.options().stream().anyMatch(PhoneSnapshot.WorkshopOption::special)) {
            y += ui.wrapped(Component.translatable("caricraft.workshop.special_help"), x, y, w, 0xFFFFC857) + 4;
        }
        for (PhoneSnapshot.WorkshopOption option : item.options()) {
            int existing = item.enchantments().size() - (option.current() > 0 ? 1 : 0);
            MutableComponent title = Component.translatable("enchantment." + option.id().replace(':', '.')).copy();
            if (option.special()) {
                title = Component.literal("★ ").withStyle(ChatFormatting.GOLD).append(title)
                        .append(Component.translatable("caricraft.workshop.special_tag").withStyle(ChatFormatting.GOLD));
            }
            if (option.current() > 0) {
                title.append(" ").append(Component.translatable("caricraft.workshop.has", Component.translatable("enchantment.level." + option.current())));
            }
            int titleH = ui.wrappedHeight(title, w - 8);
            int levels = option.max() - option.current();
            int perRow = Math.max(1, Math.min(levels, 3));
            int rows = (levels + perRow - 1) / perRow;
            int h = 4 + titleH + 2 + rows * (BUTTON_H + 3) + 2;
            ui.round(x, y, x + w, y + h, t.card());
            ui.wrapped(title.withStyle(ChatFormatting.BOLD), x + 4, y + 4, w - 8, t.text());
            int bw = (w - 8 - GAP * (perRow - 1)) / perRow;
            int by = y + 4 + titleH + 2;
            for (int level = option.current() + 1, i = 0; level <= option.max(); level++, i++) {
                int cost = option.special()
                        ? EnchantingRules.specialCost(level, option.anvilCost(), existing, v.costMultiplier(), v.specialMultiplier())
                        : EnchantingRules.infuseCost(level, option.anvilCost(), existing, v.costMultiplier());
                int lapis = !v.useLapis() ? 0
                        : option.special() ? EnchantingRules.specialLapis(level, v.specialMultiplier()) : EnchantingRules.lapisCost(level);
                boolean shelves = level <= option.allowed();
                boolean affordable = v.creative() || (v.xpLevel() >= cost && v.lapis() >= lapis);
                Component levelName = Component.translatable("enchantment.level." + level);
                Component label = shelves
                        ? option.special() && lapis > 1
                                ? Component.translatable("caricraft.workshop.level_cost_lapis", levelName, cost, lapis)
                                : Component.translatable("caricraft.workshop.level_cost", levelName, cost)
                        : option.special()
                                ? Component.translatable("caricraft.workshop.level_shelves_special", levelName, v.specialShelves())
                                : Component.translatable("caricraft.workshop.level_shelves", levelName);
                int finalLevel = level;
                ui.button(x + 4 + (i % perRow) * (bw + GAP), by + (i / perRow) * (BUTTON_H + 3), bw, BUTTON_H, label,
                        shelves && affordable ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                        () -> s.send(PhoneAction.WORKSHOP_INFUSE, String.valueOf(item.slot()), option.id() + "|" + finalLevel));
            }
            y += h + 3;
        }
        return y - top;
    }

    private static int disenchantOptions(PhoneScreen s, PhoneSnapshot.WorkshopView v, PhoneSnapshot.WorkshopItem item, int x, int y, int w) {
        PhoneUi ui = s.ui;
        PhoneTheme t = ui.theme;
        int top = y;
        y += ui.wrapped(Component.translatable("caricraft.workshop.disenchant_help"), x, y, w, t.textDim()) + 4;
        for (String entry : item.enchantments()) {
            String id = id(entry);
            int level = part(entry, 1);
            int anvilCost = part(entry, 2);
            boolean curse = item.curses().contains(id);
            int cost = EnchantingRules.disenchantCost(level, anvilCost, v.costMultiplier());
            boolean ok = !curse && (v.creative() || (v.xpLevel() >= cost && v.books() >= 1));
            MutableComponent name = Component.translatable("enchantment." + id.replace(':', '.')).copy();
            if (level > 1 || !curse) {
                name.append(" ").append(Component.translatable("enchantment.level." + level));
            }
            Component label = curse ? Component.translatable("caricraft.workshop.curse")
                    : Component.translatable("caricraft.workshop.to_book", cost);
            int bw = Math.min(w / 2, ui.buttonWidth(label));
            int h = Math.max(20, ui.wrappedHeight(name, w - bw - 14) + 8);
            ui.round(x, y, x + w, y + h, t.card());
            ui.wrapped(name, x + 4, y + 4, w - bw - 14, curse ? t.bad() : t.text());
            ui.button(x + w - bw - 4, y + (h - BUTTON_H) / 2, bw, BUTTON_H, label, ok ? PhoneUi.Style.PRIMARY : PhoneUi.Style.DISABLED,
                    () -> s.send(PhoneAction.WORKSHOP_DISENCHANT, String.valueOf(item.slot()), id));
            y += h + 3;
        }
        return y - top;
    }

    /** «Afilado III, Irrompibilidad II» de lo que ya tiene el objeto, o {@code null}. */
    private static Component current(PhoneSnapshot.WorkshopItem item) {
        if (item.enchantments().isEmpty()) {
            return null;
        }
        MutableComponent text = Component.empty();
        boolean first = true;
        for (String entry : item.enchantments()) {
            if (!first) {
                text.append(", ");
            }
            first = false;
            text.append(Component.translatable("enchantment." + id(entry).replace(':', '.')));
            int level = part(entry, 1);
            if (level > 1) {
                text.append(" ").append(Component.translatable("enchantment.level." + level));
            }
        }
        return text;
    }

    private static String id(String entry) {
        int eq = entry.indexOf('=');
        return eq < 0 ? entry : entry.substring(0, eq);
    }

    private static int part(String entry, int index) {
        String[] parts = entry.split("=");
        try {
            return parts.length > index ? Integer.parseInt(parts[index]) : 1;
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
