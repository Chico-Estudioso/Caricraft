package com.chicoestudioso.caricraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * Anillo de boda. Sin grabar sirve para pedir matrimonio: a un compañero (en su pantalla, con corazones de sobra) o a
 * otro jugador (clic derecho sobre él o /marry). Al casarse queda grabado con el nombre de la pareja y brilla.
 */
public class WeddingRingItem extends Item {
    private static final String SPOUSE = "CaricraftSpouse";
    private static final String SINCE = "CaricraftSince";

    public WeddingRingItem(Properties properties) {
        super(properties);
    }

    /** Anillo ya grabado (de alguien casado): no sirve para pedir matrimonio. */
    public static boolean engraved(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(SPOUSE);
    }

    /** Graba el anillo con el nombre de la pareja y la fecha (texto ya formateado). */
    public static void engrave(ItemStack stack, String spouse, String date) {
        CompoundTag tag = new CompoundTag();
        tag.putString(SPOUSE, spouse);
        tag.putString(SINCE, date);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
        if (tag.contains(SPOUSE)) {
            lines.add(Component.translatable("item.caricraft.wedding_ring.engraved", tag.getString(SPOUSE), tag.getString(SINCE))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            lines.add(Component.translatable("item.caricraft.wedding_ring.hint").withStyle(ChatFormatting.GRAY));
        }
    }
}
