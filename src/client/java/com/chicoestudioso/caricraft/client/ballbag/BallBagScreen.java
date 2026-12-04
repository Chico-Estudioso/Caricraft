package com.chicoestudioso.caricraft.client.ballbag;

import com.chicoestudioso.caricraft.core.ballbag.BallBagRules;
import com.chicoestudioso.caricraft.item.BallBagItem;
import com.chicoestudioso.caricraft.menu.BallBagMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Ventana de la mochila de Poké Balls: la de un cofre grande de Minecraft (se usa su propia textura, no se copia), con un
 * hueco por tipo de bola y, encima, cuántas hay (abreviado; la cantidad exacta sale en la descripción). Botones para guardar
 * todas las del inventario y, si hay más de 54 tipos, para pasar de página.
 */
public class BallBagScreen extends AbstractContainerScreen<BallBagMenu> {
    /** La textura del cofre grande de Minecraft (la del propio juego). */
    private static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int TEXT = 0x404040;
    private static final int PAGE_BUTTON = 11;

    private Button previous;
    private Button next;

    public BallBagScreen(BallBagMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = BallBagMenu.WIDTH;
        imageHeight = BallBagMenu.HEIGHT;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        int storeWidth = Math.max(60, font.width(Component.translatable("caricraft.ball_bag.menu.store_all")) + 10);
        addRenderableWidget(Button.builder(Component.translatable("caricraft.ball_bag.menu.store_all"), b -> press(BallBagMenu.BUTTON_STORE_ALL))
                .bounds(leftPos + imageWidth - 7 - storeWidth, topPos + inventoryLabelY - 3, storeWidth, 12)
                .tooltip(Tooltip.create(Component.translatable("caricraft.ball_bag.menu.store_all.tip")))
                .build());
        int nextX = leftPos + imageWidth - 7 - PAGE_BUTTON;
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> press(BallBagMenu.BUTTON_NEXT))
                .bounds(nextX, topPos + 4, PAGE_BUTTON, PAGE_BUTTON).build());
        previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> press(BallBagMenu.BUTTON_PREVIOUS))
                .bounds(nextX - PAGE_BUTTON - 34, topPos + 4, PAGE_BUTTON, PAGE_BUTTON).build());
        updatePageButtons();
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    private void updatePageButtons() {
        boolean paged = menu.pages() > 1;
        if (previous != null) {
            previous.visible = paged;
            previous.active = menu.page() > 0;
        }
        if (next != null) {
            next.visible = paged;
            next.active = menu.page() < menu.pages() - 1;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updatePageButtons();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int top = BallBagMenu.ROWS * 18 + 17;
        g.blit(CHEST, leftPos, topPos, 0, 0, imageWidth, top);
        g.blit(CHEST, leftPos, topPos + top, 0, 126, imageWidth, 96);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        boolean paged = menu.pages() > 1;
        String right;
        int rightEdge;
        if (paged) {
            // Entre los botones «<» y «>».
            right = (menu.page() + 1) + "/" + menu.pages();
            int center = imageWidth - 7 - PAGE_BUTTON - 17;
            g.drawString(font, right, center - font.width(right) / 2, titleLabelY, TEXT, false);
            rightEdge = center - 17 - PAGE_BUTTON - 2;
        } else {
            long total = menu.ledger().total();
            right = total > 0 ? BallBagItem.number(total) : "";
            g.drawString(font, right, imageWidth - 8 - font.width(right), titleLabelY, 0x707070, false);
            rightEdge = imageWidth - 8 - font.width(right) - 4;
        }
        // El nombre de la mochila, recortado si no cabe.
        g.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(title, Math.max(20, rightEdge - titleLabelX))),
                titleLabelX, titleLabelY, TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
    }

    /** Encima de cada tipo, cuántas hay (abreviado), donde Minecraft pinta el número de un montón. */
    @Override
    protected void renderSlot(GuiGraphics g, Slot slot) {
        super.renderSlot(g, slot);
        if (slot.index >= BallBagMenu.VIEW || !slot.hasItem()) {
            return;
        }
        long stored = menu.stored(slot.getItem());
        if (stored <= 1) {
            return;
        }
        String text = BallBagRules.shortCount(stored, decimalSeparator());
        int width = font.width(text);
        // Hasta 3 cifras caben a tamaño normal (como el «64» de Minecraft); lo más largo se encoge para no salirse del hueco.
        float scale = width > 18 ? Math.max(0.5F, 18F / width) : 1F;
        g.pose().pushPose();
        g.pose().translate(slot.x + 17, slot.y + 17, 200);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, text, -width, -8, 0xFFFFFF, true);
        g.pose().popPose();
    }

    /** En la descripción de un tipo: cuántas hay exactas y qué hace cada clic. */
    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (hoveredSlot != null && hoveredSlot.index < BallBagMenu.VIEW) {
            lines.add(Component.translatable("caricraft.ball_bag.menu.stored", BallBagItem.number(menu.stored(stack))).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("caricraft.ball_bag.menu.hint_shift").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.translatable("caricraft.ball_bag.menu.hint_click").withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }

    private static char decimalSeparator() {
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        return language != null && (language.startsWith("en") || language.startsWith("ja") || language.startsWith("zh")) ? '.' : ',';
    }
}
