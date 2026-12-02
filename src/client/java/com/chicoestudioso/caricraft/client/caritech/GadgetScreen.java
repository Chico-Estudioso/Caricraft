package com.chicoestudioso.caricraft.client.caritech;

import com.chicoestudioso.caricraft.core.gadget.GadgetKind;
import com.chicoestudioso.caricraft.core.gadget.GadgetMode;
import com.chicoestudioso.caricraft.core.gadget.GadgetRules;
import com.chicoestudioso.caricraft.core.gadget.GadgetSettings;
import com.chicoestudioso.caricraft.item.BatteryPackItem;
import com.chicoestudioso.caricraft.item.EnergyText;
import com.chicoestudioso.caricraft.item.GadgetData;
import com.chicoestudioso.caricraft.item.GadgetItem;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import team.reborn.energy.api.base.SimpleEnergyItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Ajustes del gadget que se lleva en la mano (Mayús + clic derecho al aire): modo, alcance, caja de destrucción, giro de la
 * plantilla, deshacer y, en el de copiar y pegar, la lista de materiales con lo que falta en el inventario. Cada cambio se
 * manda al servidor, que es quien lo guarda en el gadget; la pantalla se vuelve a montar cuando llega el gadget cambiado.
 */
public class GadgetScreen extends Screen {
    private static final int W = 240;
    private static final int ROW = 18;
    private static final int LIST_ROWS = 4;
    private static final int HEAD = 52;

    private final InteractionHand hand;
    private GadgetSettings shown;
    private String shownTemplate = "";
    private int left;
    private int top;
    private int height2;
    private int listY;
    private int scroll;
    private List<Material> materials = List.of();

    private record Material(Item item, int need, int have) {
        int missing() {
            return Math.max(0, need - have);
        }
    }

    public GadgetScreen(InteractionHand hand) {
        super(Component.translatable("caricraft.gadget.screen.title"));
        this.hand = hand;
    }

    private ItemStack stack() {
        return minecraft == null || minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getItemInHand(hand);
    }

    private GadgetKind kind() {
        return stack().getItem() instanceof GadgetItem g ? g.kind() : null;
    }

    private static void send(PhoneAction action, String arg1, String arg2) {
        if (ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
            ClientPlayNetworking.send(new PhoneActionPayload(action, arg1, arg2));
        }
    }

    private static void set(String key, Object value) {
        send(PhoneAction.GADGET_SET, key, String.valueOf(value));
    }

    @Override
    protected void init() {
        GadgetKind kind = kind();
        if (kind == null) {
            onClose();
            return;
        }
        ItemStack stack = stack();
        GadgetSettings s = GadgetData.settings(stack, kind);
        shown = s;
        shownTemplate = GadgetData.template(stack);
        int modeRows = (kind.modes().size() + 1) / 2;
        int extra = switch (kind) {
            case BUILDING, EXCHANGING, DESTRUCTION -> 3 * ROW;
            case COPY_PASTE -> 2 * ROW + 12 + LIST_ROWS * ROW + 2;
        };
        height2 = HEAD + modeRows * ROW + 6 + extra + 26;
        left = (width - W) / 2;
        top = Math.max(2, (height - height2) / 2);

        int y = top + HEAD;
        int col = (W - 20) / 2;
        List<GadgetMode> modes = kind.modes();
        for (int i = 0; i < modes.size(); i++) {
            GadgetMode m = modes.get(i);
            Component label = Component.translatable("caricraft.gadget.mode." + m.id());
            if (m == s.mode()) {
                label = Component.literal("▶ ").append(label).withStyle(ChatFormatting.AQUA);
            }
            Button b = Button.builder(label, btn -> set("mode", m.id()))
                    .bounds(left + 8 + (i % 2) * (col + 4), y + (i / 2) * ROW, col, 16).build();
            b.active = m != s.mode();
            addRenderableWidget(b);
        }
        y += modeRows * ROW + 6;

        switch (kind) {
            case BUILDING, EXCHANGING -> {
                stepper(y, Component.translatable("caricraft.gadget.screen.range", s.range()), "range", s.range());
                y += ROW;
                addRenderableWidget(Button.builder(Component.translatable("caricraft.gadget.screen.connected",
                                yesNo(s.connected())), b -> set("connected", !s.connected()))
                        .bounds(left + 8, y, W - 16, 16).build());
                y += ROW;
                addRenderableWidget(Button.builder(Component.translatable("caricraft.gadget.screen.fuzzy", yesNo(s.fuzzy())),
                                b -> set("fuzzy", !s.fuzzy()))
                        .bounds(left + 8, y, W - 16, 16).build());
            }
            case DESTRUCTION -> {
                stepper(y, Component.translatable("caricraft.gadget.screen.width", s.width()), "width", s.width());
                y += ROW;
                stepper(y, Component.translatable("caricraft.gadget.screen.height", s.height()), "height", s.height());
                y += ROW;
                stepper(y, Component.translatable("caricraft.gadget.screen.depth", s.depth()), "depth", s.depth());
            }
            case COPY_PASTE -> {
                addRenderableWidget(Button.builder(Component.translatable("caricraft.gadget.screen.rotation", s.rotation() * 90),
                        b -> set("rotation", (s.rotation() + 1) % 4)).bounds(left + 8, y, (W - 20) / 2, 16).build());
                addRenderableWidget(Button.builder(Component.translatable("caricraft.gadget.screen.clear_corners"),
                        b -> set("clear", "corners")).bounds(left + 12 + (W - 20) / 2, y, (W - 20) / 2, 16).build());
                y += ROW;
                Button clear = Button.builder(Component.translatable("caricraft.gadget.screen.clear_template"),
                        b -> set("clear", "template")).bounds(left + 8, y, W - 16, 16).build();
                clear.active = !shownTemplate.isEmpty();
                addRenderableWidget(clear);
                y += ROW + 12;
                listY = y;
            }
        }
        int by = top + height2 - 22;
        addRenderableWidget(Button.builder(Component.translatable("caricraft.gadget.screen.undo"), b -> send(PhoneAction.GADGET_UNDO, "", ""))
                .bounds(left + 8, by, (W - 20) / 2, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(left + 12 + (W - 20) / 2, by, (W - 20) / 2, 16).build());
        refreshMaterials();
    }

    private void stepper(int y, Component label, String key, int value) {
        int bw = 20;
        addRenderableWidget(Button.builder(Component.literal("-"), b -> set(key, value - (hasShiftDown() ? 5 : 1)))
                .bounds(left + W - 8 - bw * 2 - 4, y, bw, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> set(key, value + (hasShiftDown() ? 5 : 1)))
                .bounds(left + W - 8 - bw, y, bw, 16).build());
        steppers.add(new Label(label, y));
    }

    private record Label(Component text, int y) {
    }

    private final List<Label> steppers = new ArrayList<>();

    @Override
    protected void clearWidgets() {
        super.clearWidgets();
        steppers.clear();
    }

    private static Component yesNo(boolean value) {
        return Component.translatable(value ? "caricraft.gadget.screen.yes" : "caricraft.gadget.screen.no");
    }

    /** Lista de materiales de la plantilla: primero lo que falta. */
    private void refreshMaterials() {
        if (kind() != GadgetKind.COPY_PASTE || minecraft == null || minecraft.player == null) {
            materials = List.of();
            return;
        }
        boolean creative = minecraft.player.isCreative();
        List<Material> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : GadgetData.materials(stack()).entrySet()) {
            ResourceLocation id = ResourceLocation.tryParse(e.getKey());
            Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
            if (item == Items.AIR) {
                continue;
            }
            int have = creative ? e.getValue() : minecraft.player.getInventory().countItem(item);
            out.add(new Material(item, e.getValue(), have));
        }
        out.sort(Comparator.comparingInt(Material::missing).reversed().thenComparing(m -> -m.need()));
        materials = out;
        scroll = Math.max(0, Math.min(scroll, materials.size() - LIST_ROWS));
    }

    @Override
    public void tick() {
        super.tick();
        GadgetKind kind = kind();
        if (kind == null) {
            onClose();
            return;
        }
        ItemStack stack = stack();
        if (!GadgetData.settings(stack, kind).equals(shown) || !GadgetData.template(stack).equals(shownTemplate)) {
            rebuildWidgets();
        } else {
            refreshMaterials();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        if (materials.size() > LIST_ROWS) {
            scroll = Math.max(0, Math.min(materials.size() - LIST_ROWS, scroll - (int) Math.signum(dy)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, dx, dy);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        CaritechGui.panel(g, left, top, W, height2);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        GadgetKind kind = kind();
        if (kind == null) {
            return;
        }
        ItemStack stack = stack();
        g.renderItem(stack, left + 8, top + 6);
        g.drawString(font, stack.getHoverName(), left + 28, top + 6, CaritechGui.TEXT, false);
        long own = SimpleEnergyItem.getStoredEnergyUnchecked(stack);
        long packs = 0;
        if (minecraft != null && minecraft.player != null) {
            for (ItemStack s : minecraft.player.getInventory().items) {
                if (s.getItem() instanceof BatteryPackItem) {
                    packs += BatteryPackItem.drainable(s);
                }
            }
        }
        Component energy = Component.translatable("caricraft.gadget.screen.energy", EnergyText.format(own), EnergyText.format(GadgetRules.CAPACITY));
        g.drawString(font, energy, left + 28, top + 17, CaritechGui.TEAL, false);
        if (packs > 0) {
            g.drawString(font, Component.translatable("caricraft.gadget.screen.energy_packs", EnergyText.format(packs)), left + 8, top + 28,
                    0xFF7FD8CF, false);
        }
        Component info = switch (kind) {
            case BUILDING, EXCHANGING -> {
                String material = GadgetData.material(stack);
                yield material.isEmpty() ? Component.translatable("caricraft.gadget.tooltip.no_material").withStyle(ChatFormatting.RED)
                        : Component.translatable("caricraft.gadget.tooltip.material", GadgetItem.materialName(material));
            }
            case DESTRUCTION -> Component.translatable("caricraft.gadget.screen.per_block",
                    GadgetRules.costPerBlock(kind, GadgetMode.BOX));
            case COPY_PASTE -> {
                int[] t = GadgetData.templateInfo(stack);
                yield t.length == 0 ? Component.translatable("caricraft.gadget.tooltip.no_template")
                        : Component.translatable("caricraft.gadget.tooltip.template", t[0], t[1], t[2], t[3]);
            }
        };
        g.drawString(font, info, left + 8, top + 39, CaritechGui.TEXT_DIM, false);
        for (Label l : steppers) {
            g.drawString(font, l.text(), left + 10, l.y() + 4, CaritechGui.TEXT, false);
        }
        if (kind == GadgetKind.COPY_PASTE) {
            renderMaterials(g, mouseX, mouseY);
        }
    }

    private void renderMaterials(GuiGraphics g, int mouseX, int mouseY) {
        int y = listY;
        if (materials.isEmpty()) {
            g.drawString(font, Component.translatable("caricraft.gadget.screen.no_materials"), left + 10, y - 10, CaritechGui.TEXT_DIM, false);
            return;
        }
        int missingTypes = 0;
        int missingItems = 0;
        for (Material m : materials) {
            if (m.missing() > 0) {
                missingTypes++;
                missingItems += m.missing();
            }
        }
        Component summary = missingTypes == 0 ? Component.translatable("caricraft.gadget.screen.materials_ok").withStyle(ChatFormatting.GREEN)
                : Component.translatable("caricraft.gadget.screen.materials_missing", missingItems, missingTypes).withStyle(ChatFormatting.RED);
        g.drawString(font, summary, left + 10, y - 10, CaritechGui.TEXT, false);
        int boxH = LIST_ROWS * ROW + 2;
        g.fill(left + 8, y, left + W - 8, y + boxH, CaritechGui.SLOT);
        for (int i = 0; i < LIST_ROWS && scroll + i < materials.size(); i++) {
            Material m = materials.get(scroll + i);
            int ry = y + 1 + i * ROW;
            g.renderItem(new ItemStack(m.item()), left + 10, ry);
            g.drawString(font, font.plainSubstrByWidth(m.item().getDescription().getString(), W - 110), left + 30, ry + 4, CaritechGui.TEXT, false);
            String count = m.have() + " / " + m.need();
            int color = m.missing() > 0 ? CaritechGui.BAD : CaritechGui.GOOD;
            g.drawString(font, count, left + W - 12 - font.width(count), ry + 4, color, false);
        }
        if (materials.size() > LIST_ROWS) {
            String more = (scroll + 1) + "-" + Math.min(materials.size(), scroll + LIST_ROWS) + " / " + materials.size();
            g.drawString(font, more, left + W - 10 - font.width(more), y - 10, CaritechGui.TEXT_DIM, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
