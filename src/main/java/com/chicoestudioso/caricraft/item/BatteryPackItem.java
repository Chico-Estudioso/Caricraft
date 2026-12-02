package com.chicoestudioso.caricraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import team.reborn.energy.api.base.SimpleEnergyItem;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Portabaterías de Caritech: se lleva en el inventario con hasta {@link #SLOTS} baterías de Caritech dentro. Los gadgets
 * gastan de él cuando se quedan sin energía propia, y con «cargar el inventario» encendido recarga cada segundo los objetos
 * con energía que llevas (gadgets y los de otros mods). Clic derecho lo abre; Mayús + clic derecho enciende o apaga la carga.
 */
public class BatteryPackItem extends Item {
    public static final int SLOTS = 4;
    private static final String CHARGE = "caricraft_pack_charge";
    /** Lo pone el servidor: abre el menú del portabaterías. */
    public static BiConsumer<Player, InteractionHand> openMenu = (player, hand) -> {
    };

    public BatteryPackItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** Las baterías de dentro (siempre {@link #SLOTS} huecos, vacíos si no hay). */
    public static NonNullList<ItemStack> contents(ItemStack pack) {
        NonNullList<ItemStack> out = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ItemContainerContents data = pack.get(DataComponents.CONTAINER);
        if (data != null) {
            data.copyInto(out);
        }
        return out;
    }

    public static void setContents(ItemStack pack, List<ItemStack> items) {
        pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    /** Energía guardada en todas sus baterías. */
    public static long stored(ItemStack pack) {
        long total = 0;
        for (ItemStack battery : contents(pack)) {
            total += SimpleEnergyItem.getStoredEnergyUnchecked(battery) * battery.getCount();
        }
        return total;
    }

    /** Energía que se puede sacar (la de las baterías sueltas, una por hueco). */
    public static long drainable(ItemStack pack) {
        long total = 0;
        for (ItemStack battery : contents(pack)) {
            if (battery.getCount() == 1) {
                total += SimpleEnergyItem.getStoredEnergyUnchecked(battery);
            }
        }
        return total;
    }

    public static long capacity(ItemStack pack) {
        long total = 0;
        for (ItemStack battery : contents(pack)) {
            if (battery.getItem() instanceof BatteryBlockItem item) {
                total += item.getEnergyCapacity(battery) * battery.getCount();
            }
        }
        return total;
    }

    /** Saca hasta {@code amount} de sus baterías; devuelve lo que sacó. */
    public static long drain(ItemStack pack, long amount) {
        NonNullList<ItemStack> items = contents(pack);
        long left = amount;
        for (ItemStack battery : items) {
            if (left <= 0) {
                break;
            }
            if (battery.getCount() != 1) {
                continue; // un montón de baterías no se reparte la energía
            }
            long have = SimpleEnergyItem.getStoredEnergyUnchecked(battery);
            long take = Math.min(have, left);
            if (take > 0) {
                SimpleEnergyItem.setStoredEnergyUnchecked(battery, have - take);
                left -= take;
            }
        }
        if (left != amount) {
            setContents(pack, items);
        }
        return amount - left;
    }

    public static boolean charging(ItemStack pack) {
        CustomData data = pack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(CHARGE);
    }

    public static void setCharging(ItemStack pack, boolean value) {
        CustomData.update(DataComponents.CUSTOM_DATA, pack, (CompoundTag tag) -> tag.putBoolean(CHARGE, value));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown()) {
                boolean on = !charging(stack);
                setCharging(stack, on);
                player.displayClientMessage(Component.translatable(on ? "caricraft.battery_pack.charge_on" : "caricraft.battery_pack.charge_off"), true);
            } else {
                openMenu.accept(player, hand);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return capacity(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        long cap = capacity(stack);
        return cap <= 0 ? 0 : (int) Math.round(13.0 * stored(stack) / cap);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x2EC4B6;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.caritech.tooltip.stored", EnergyText.format(stored(stack)),
                EnergyText.format(capacity(stack))).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(charging(stack) ? "caricraft.battery_pack.tooltip.charging" : "caricraft.battery_pack.tooltip.idle")
                .withStyle(charging(stack) ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        lines.add(Component.translatable("caricraft.battery_pack.tooltip.help").withStyle(ChatFormatting.DARK_GRAY));
    }
}
