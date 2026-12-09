package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.core.belt.BeltRules;
import com.chicoestudioso.caricraft.server.belt.ToolBelts;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Cinturón de herramientas: lleva de 2 a 9 herramientas fuera del inventario. Se pone en su hueco (junto al inventario o con
 * Mayús + clic derecho) o se lleva en cualquier hueco del inventario; con la tecla del cinturón sale un menú radial para
 * cambiar la herramienta de la mano por una del cinturón. Clic derecho con él en la mano abre sus huecos. Cada bolsa
 * combinada en la mesa de trabajo le añade un hueco.
 */
public class ToolBeltItem extends Item {
    /** Cuántas herramientas se nombran en la descripción. */
    private static final int TOOLTIP_ITEMS = 9;

    public ToolBeltItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            int slot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : serverPlayer.getInventory().selected;
            if (player.isSecondaryUseActive()) {
                ToolBelts.wearFrom(serverPlayer, slot);
            } else {
                ToolBelts.open(serverPlayer, slot);
            }
        }
        // Ponérselo cambia lo que hay en la mano: se devuelve lo que haya ahora para que no se pise.
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int slots = ToolBeltData.slots(stack);
        List<ItemStack> contents = ToolBeltData.contents(stack);
        long used = contents.stream().filter(s -> !s.isEmpty()).count();
        lines.add(Component.translatable("caricraft.tool_belt.tooltip.slots", used, slots).withStyle(ChatFormatting.GRAY));
        int shown = 0;
        for (ItemStack tool : contents) {
            if (!tool.isEmpty() && shown++ < TOOLTIP_ITEMS) {
                lines.add(Component.literal(" • ").append(tool.getHoverName()).withStyle(ChatFormatting.WHITE));
            }
        }
        lines.add(Component.translatable("caricraft.tool_belt.tooltip.key", Component.keybind("key.caricraft.tool_belt"))
                .withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("caricraft.tool_belt.tooltip.open").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("caricraft.tool_belt.tooltip.wear").withStyle(ChatFormatting.DARK_GRAY));
        if (BeltRules.canUpgrade(slots)) {
            lines.add(Component.translatable("caricraft.tool_belt.tooltip.upgrade", BeltRules.MAX_SLOTS).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
