package com.chicoestudioso.caricraft.core.gadget;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lo que se fabrica en el Gigaconstructor: los cuatro gadgets y el portabaterías. Recetas «medianamente baratas», con
 * piezas de Caritech (circuitos y bobinas) y materiales comunes. Los ingredientes salen del inventario de quien fabrica.
 */
public final class GigaRecipes {
    /** Una receta: lo que da y lo que pide (objeto → cantidad). */
    public record Recipe(String id, String result, Map<String, Integer> ingredients) {
    }

    public static final List<Recipe> ALL = List.of(
            recipe("building_gadget", "caricraft:building_gadget",
                    "caricraft:circuit", 2, "caricraft:copper_coil", 1, "minecraft:iron_ingot", 6, "minecraft:redstone", 8),
            recipe("exchanging_gadget", "caricraft:exchanging_gadget",
                    "caricraft:circuit", 2, "caricraft:copper_coil", 1, "minecraft:iron_ingot", 6, "minecraft:diamond", 1),
            recipe("destruction_gadget", "caricraft:destruction_gadget",
                    "caricraft:circuit", 2, "caricraft:copper_coil", 1, "minecraft:iron_ingot", 6, "minecraft:iron_pickaxe", 1),
            recipe("copy_paste_gadget", "caricraft:copy_paste_gadget",
                    "caricraft:circuit", 3, "caricraft:copper_coil", 1, "minecraft:gold_ingot", 4, "minecraft:diamond", 1),
            recipe("battery_pack", "caricraft:battery_pack",
                    "caricraft:copper_coil", 2, "minecraft:iron_ingot", 4, "minecraft:leather", 2, "minecraft:chest", 1));

    private GigaRecipes() {
    }

    private static Recipe recipe(String id, String result, Object... pairs) {
        Map<String, Integer> in = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            in.put((String) pairs[i], (Integer) pairs[i + 1]);
        }
        return new Recipe(id, result, in);
    }

    public static Recipe byId(String id) {
        return ALL.stream().filter(r -> r.id().equals(id)).findFirst().orElse(null);
    }

    /** Si con lo que hay en el inventario (objeto → cantidad) se puede fabricar. */
    public static boolean canCraft(Recipe recipe, Map<String, Integer> have) {
        return GadgetRules.missing(recipe.ingredients(), have).isEmpty();
    }
}
