package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.core.belt.BeltRules;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Mejora del cinturón: un cinturón y una bolsa, en cualquier posición de la mesa de trabajo (o de la cuadrícula del
 * inventario), dan el mismo cinturón con un hueco más y todo lo que llevaba. Hasta 9 huecos.
 */
public class ToolBeltUpgradeRecipe extends CustomRecipe {
    public ToolBeltUpgradeRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !belt(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack belt = belt(input);
        if (belt.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = belt.copyWithCount(1);
        ToolBeltData.setSlots(result, ToolBeltData.slots(belt) + 1);
        return result;
    }

    /** El cinturón de la cuadrícula si hay exactamente un cinturón mejorable, una bolsa y nada más; si no, vacío. */
    private static ItemStack belt(CraftingInput input) {
        ItemStack belt = ItemStack.EMPTY;
        int pouches = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof ToolBeltItem && belt.isEmpty()) {
                belt = stack;
            } else if (stack.getItem() instanceof BeltPouchItem && pouches == 0) {
                pouches++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (pouches != 1 || belt.isEmpty() || !BeltRules.canUpgrade(ToolBeltData.slots(belt))) {
            return ItemStack.EMPTY;
        }
        return belt;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ToolBeltData.UPGRADE_SERIALIZER;
    }
}
