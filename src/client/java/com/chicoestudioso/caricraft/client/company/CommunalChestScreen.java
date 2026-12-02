package com.chicoestudioso.caricraft.client.company;

import com.chicoestudioso.caricraft.client.ClientPhoneState;
import com.chicoestudioso.caricraft.client.phone.PhoneText;
import com.chicoestudioso.caricraft.network.PhoneAction;
import com.chicoestudioso.caricraft.network.PhoneActionPayload;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cofre comunitario de la aldea: lo que han dejado los trabajadores, con buscador. Clic saca un montón, clic derecho medio y
 * Mayús + clic todo lo que quepa. El servidor decide (solo dueños, con un cofre abierto cerca).
 */
public final class CommunalChestScreen extends Screen {
    private static final int COLS = 9;
    private static final int ROWS = 6;
    private static final int CELL = 18;
    private static final int PAD = 8;
    private static final int HEADER = 40;
    private static final int W = COLS * CELL + PAD * 2 + 6;
    private static final int H = HEADER + ROWS * CELL + PAD + 18;
    private static final int BG = 0xF0201A14;
    private static final int FRAME = 0xFFB8862C;
    private static final int SLOT = 0xFF3A2E22;
    private static final int SLOT_HOVER = 0xFF6A5232;

    private EditBox search;
    private int left;
    private int top;
    private int scroll;
    private int ticks;
    private long lastAction;
    /** Objeto de cada clave (con sus datos), para no leerlo en cada fotograma. */
    private final Map<String, ItemStack> stacks = new HashMap<>();
    private List<PhoneSnapshot.CommunalItemView> shown = List.of();
    private long shownVersion = -1;
    private String shownQuery = "";

    public CommunalChestScreen() {
        super(Component.translatable("block.caricraft.communal_chest"));
    }

    public static void open() {
        net.minecraft.client.Minecraft.getInstance().setScreen(new CommunalChestScreen());
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String query = search == null ? "" : search.getValue();
        search = new EditBox(font, left + W - PAD - 70, top + 20, 70, 12, Component.translatable("caricraft.communal.search"));
        search.setHint(Component.translatable("caricraft.communal.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setMaxLength(32);
        search.setValue(query);
        addRenderableWidget(search);
        ClientPhoneState.requestSnapshot("communal");
    }

    @Override
    public void tick() {
        if (++ticks % 40 == 0) {
            ClientPhoneState.requestSnapshot("communal"); // los trabajadores siguen dejando cosas
        }
    }

    @Override
    public void removed() {
        super.removed();
        ClientPhoneState.requestSnapshot("closed");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private PhoneSnapshot.CommunalView view() {
        PhoneSnapshot snap = ClientPhoneState.snapshot();
        return snap == null ? null : snap.communal();
    }

    /** Lo que se ve con el buscador (se recalcula solo si cambia el snapshot o lo buscado). */
    private List<PhoneSnapshot.CommunalItemView> shown(PhoneSnapshot.CommunalView view) {
        String query = search.getValue().trim().toLowerCase(Locale.ROOT);
        if (ClientPhoneState.snapshotVersion() != shownVersion || !query.equals(shownQuery)) {
            shownVersion = ClientPhoneState.snapshotVersion();
            shownQuery = query;
            List<PhoneSnapshot.CommunalItemView> out = new ArrayList<>();
            for (PhoneSnapshot.CommunalItemView item : view.items()) {
                if (query.isEmpty() || item.item().contains(query) || stack(item).getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)) {
                    out.add(item);
                }
            }
            shown = out;
            scroll = Mth.clamp(scroll, 0, maxScroll());
        }
        return shown;
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLS - 1) / COLS - ROWS);
    }

    private ItemStack stack(PhoneSnapshot.CommunalItemView item) {
        return stacks.computeIfAbsent(item.key(), key -> {
            if (!item.data().isEmpty() && minecraft != null && minecraft.level != null) {
                try {
                    return ItemStack.parse(minecraft.level.registryAccess(), TagParser.parseTag(item.data())).orElseGet(() -> plain(item.item()));
                } catch (Exception e) {
                    return plain(item.item());
                }
            }
            return plain(item.item());
        });
    }

    private static ItemStack plain(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        Item item = key == null ? null : BuiltInRegistries.ITEM.get(key);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** 1.234, 12,3k, 4,5M. */
    private static String shortCount(long n) {
        if (n < 10_000) {
            return String.valueOf(n);
        }
        if (n < 1_000_000) {
            return String.format(Locale.ROOT, "%.1fk", n / 1000.0).replace(".0k", "k");
        }
        return String.format(Locale.ROOT, "%.1fM", n / 1_000_000.0).replace(".0M", "M");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        PhoneSnapshot.CommunalView view = view();
        if (view == null || !"ok".equals(view.status())) {
            String status = view == null ? "loading" : view.status();
            g.drawWordWrap(font, Component.translatable("caricraft.communal.status." + status), left + PAD, top + HEADER + 10, W - PAD * 2, 0xFFE8D8B0);
            return;
        }
        List<PhoneSnapshot.CommunalItemView> items = shown(view);
        if (items.isEmpty()) {
            g.drawWordWrap(font, Component.translatable(view.items().isEmpty() ? "caricraft.communal.empty" : "caricraft.communal.no_match"),
                    left + PAD, top + HEADER + 10, W - PAD * 2, 0xFFB8A888);
        }
        PhoneSnapshot.CommunalItemView hovered = null;
        int gx = left + PAD;
        int gy = top + HEADER;
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int index = (scroll + row) * COLS + col;
                int sx = gx + col * CELL;
                int sy = gy + row * CELL;
                boolean over = mouseX >= sx && mouseX < sx + CELL && mouseY >= sy && mouseY < sy + CELL;
                g.fill(sx, sy, sx + CELL - 1, sy + CELL - 1, over && index < items.size() ? SLOT_HOVER : SLOT);
                if (index >= items.size()) {
                    continue;
                }
                PhoneSnapshot.CommunalItemView item = items.get(index);
                ItemStack stack = stack(item);
                g.renderItem(stack, sx + 1, sy + 1);
                String count = shortCount(item.count());
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                // Como en un inventario: hasta 2 cifras a tamaño normal; más largas, más pequeñas para no pisar la casilla de al lado.
                float scale = count.length() <= 2 ? 1f : count.length() == 3 ? 0.75f : 0.5f;
                g.pose().scale(scale, scale, 1);
                g.drawString(font, count, (int) ((sx + CELL - 1 - font.width(count) * scale) / scale), (int) ((sy + CELL - 1 - 8 * scale) / scale),
                        0xFFFFFFFF, true);
                g.pose().popPose();
                if (over) {
                    hovered = item;
                }
            }
        }
        // Barra de desplazamiento.
        int max = maxScroll();
        if (max > 0) {
            int bx = gx + COLS * CELL + 2;
            int barH = ROWS * CELL;
            int knob = Math.max(12, barH * ROWS / (ROWS + max));
            int ky = gy + (barH - knob) * scroll / max;
            g.fill(bx, gy, bx + 4, gy + barH, 0xFF2A2018);
            g.fill(bx, ky, bx + 4, ky + knob, FRAME);
        }
        g.drawString(font, Component.translatable("caricraft.communal.footer", PhoneText.number(view.total()), view.types(), view.maxTypes()),
                left + PAD, top + H - 14, 0xFFB8A888, false);
        if (hovered != null) {
            ItemStack stack = stack(hovered);
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, stack));
            lines.add(Component.translatable("caricraft.communal.in_chest", PhoneText.number(hovered.count())).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("caricraft.communal.help").withStyle(ChatFormatting.GRAY));
            g.renderTooltip(font, lines, stack.getTooltipImage(), mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, FRAME);
        g.fill(left, top, left + W, top + H, BG);
        PhoneSnapshot.CommunalView view = view();
        String village = view == null ? "" : view.village();
        g.drawString(font, Component.translatable("block.caricraft.communal_chest").withStyle(ChatFormatting.BOLD), left + PAD, top + 8, 0xFFF0D890, false);
        if (!village.isEmpty()) {
            String shownName = font.plainSubstrByWidth(village, W - PAD * 2 - 76);
            g.drawString(font, Component.literal(shownName), left + PAD, top + 22, 0xFFB8A888, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        PhoneSnapshot.CommunalView view = view();
        if (view == null || !"ok".equals(view.status())) {
            return false;
        }
        int col = (int) Math.floor((mouseX - left - PAD) / CELL);
        int row = (int) Math.floor((mouseY - top - HEADER) / CELL);
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) {
            return false;
        }
        int index = (scroll + row) * COLS + col;
        List<PhoneSnapshot.CommunalItemView> items = shown(view);
        if (index >= items.size()) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - lastAction < 120) {
            return true;
        }
        lastAction = now;
        String mode = hasShiftDown() ? "all" : button == 1 ? "half" : "stack";
        if (ClientPlayNetworking.canSend(PhoneActionPayload.TYPE)) {
            ClientPlayNetworking.send(new PhoneActionPayload(PhoneAction.COMMUNAL_TAKE, items.get(index).key(), mode));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Con el buscador escribiendo, la tecla del inventario no cierra la pantalla.
        if (search.isFocused() && keyCode != 256) {
            return search.keyPressed(keyCode, scanCode, modifiers) || search.canConsumeInput() || super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (minecraft != null && minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
