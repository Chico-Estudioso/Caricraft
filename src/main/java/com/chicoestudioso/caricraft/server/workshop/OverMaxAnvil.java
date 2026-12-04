package com.chicoestudioso.caricraft.server.workshop;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.enchanting.OverMaxRules;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Encantamientos por encima del máximo con el yunque (reglas en {@link OverMaxRules}). Se llama al final de
 * {@code AnvilMenu.createResult}: si en la mezcla hay un encantamiento en el máximo normal o por encima, Caricraft calcula
 * el resultado en lugar de Minecraft (que lo recortaría al máximo normal o diría «¡Demasiado caro!»). Si no, no toca nada.
 */
public final class OverMaxAnvil {
    /** Lo que sale del yunque y lo que cuesta. Con {@code stack} vacío, no se puede combinar. */
    public record Result(ItemStack stack, int cost) {
    }

    private OverMaxAnvil() {
    }

    private static CaricraftConfig.WorkshopConfig config() {
        CaricraftServer mod = CaricraftServer.get();
        return mod == null ? null : mod.core().config().workshop;
    }

    private static String id(Holder<Enchantment> holder) {
        return holder.unwrapKey().map(k -> k.location().toString()).orElse("");
    }

    private static int cap(Holder<Enchantment> holder, CaricraftConfig.WorkshopConfig cfg) {
        return OverMaxRules.cap(id(holder), holder.value().getMaxLevel(), cfg.overMaxLevels);
    }

    /**
     * Resultado de Caricraft para esa mezcla, o {@code null} si no hay nada por encima del máximo y se queda lo de
     * Minecraft. Solo en el servidor (el cliente recibe el resultado sincronizado).
     */
    public static Result combine(ItemStack left, ItemStack right, Player player, String itemName) {
        CaricraftConfig.WorkshopConfig cfg = config();
        if (cfg == null || !cfg.overMaxEnchantments || player == null || player.level().isClientSide()) {
            return null;
        }
        if (left.isEmpty() || right.isEmpty() || left.getCount() > 1 || !EnchantmentHelper.canStoreEnchantments(left)) {
            return null;
        }
        boolean book = right.has(DataComponents.STORED_ENCHANTMENTS);
        if (!book && !left.is(right.getItem())) {
            return null;
        }
        ItemEnchantments leftEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(left);
        ItemEnchantments rightEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(right);
        boolean involved = false;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : rightEnchantments.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            if (OverMaxRules.involved(leftEnchantments.getLevel(holder), entry.getIntValue(), holder.value().getMaxLevel(), cap(holder, cfg))) {
                involved = true;
                break;
            }
        }
        if (!involved) {
            return null;
        }
        ItemStack result = left.copy();
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(leftEnchantments);
        boolean creative = player.getAbilities().instabuild;
        int cost = 0;
        boolean changed = false;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : rightEnchantments.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            Enchantment enchantment = holder.value();
            boolean fits = creative || left.is(Items.ENCHANTED_BOOK) || enchantment.canEnchant(left);
            for (Holder<Enchantment> other : merged.keySet()) {
                if (!other.equals(holder) && !Enchantment.areCompatible(holder, other)) {
                    fits = false;
                }
            }
            if (!fits) {
                continue;
            }
            int current = merged.getLevel(holder);
            int max = enchantment.getMaxLevel();
            int cap = cap(holder, cfg);
            int level = OverMaxRules.merge(current, entry.getIntValue(), cap);
            if (level == current) {
                continue;
            }
            if (OverMaxRules.isUpgrade(current, entry.getIntValue(), max, cap)) {
                cost += OverMaxRules.upgradeCost(max, current, cfg.overMaxBaseCost, cfg.overMaxCostStep);
            } else {
                int anvil = book ? Math.max(1, enchantment.getAnvilCost() / 2) : enchantment.getAnvilCost();
                cost += anvil * Math.min(level, Math.max(1, max));
            }
            merged.set(holder, level);
            changed = true;
        }
        // Dos objetos iguales: se suma la durabilidad como en Minecraft.
        if (!book && result.isDamageableItem()) {
            int leftLeft = left.getMaxDamage() - left.getDamageValue();
            int rightLeft = right.getMaxDamage() - right.getDamageValue();
            int damage = Math.max(0, result.getMaxDamage() - (leftLeft + rightLeft + result.getMaxDamage() * 12 / 100));
            if (damage < result.getDamageValue()) {
                result.setDamageValue(damage);
                cost += 2;
                changed = true;
            }
        }
        if (itemName != null && !StringUtil.isBlank(itemName)) {
            if (!itemName.equals(left.getHoverName().getString())) {
                result.set(DataComponents.CUSTOM_NAME, Component.literal(itemName));
                cost += 1;
                changed = true;
            }
        } else if (left.has(DataComponents.CUSTOM_NAME)) {
            result.remove(DataComponents.CUSTOM_NAME);
            cost += 1;
            changed = true;
        }
        if (!changed) {
            return new Result(ItemStack.EMPTY, 0);
        }
        int repair = Math.max(left.getOrDefault(DataComponents.REPAIR_COST, 0), right.getOrDefault(DataComponents.REPAIR_COST, 0));
        result.set(DataComponents.REPAIR_COST, AnvilMenu.calculateIncreasedRepairCost(repair));
        EnchantmentHelper.setEnchantments(result, merged.toImmutable());
        return new Result(result, Math.max(1, cost));
    }
}
