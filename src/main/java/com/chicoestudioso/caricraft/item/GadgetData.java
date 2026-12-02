package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.core.gadget.GadgetKind;
import com.chicoestudioso.caricraft.core.gadget.GadgetMode;
import com.chicoestudioso.caricraft.core.gadget.GadgetSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Lo que un gadget lleva guardado en el propio objeto ({@code minecraft:custom_data}): sus ajustes, el material elegido, las
 * esquinas de la zona a copiar y la plantilla copiada (solo su id y tamaño: los bloques los guarda el servidor). Lo leen el
 * servidor y el cliente (vista previa y pantalla de ajustes).
 */
public final class GadgetData {
    public static final String TAG = "caricraft_gadget";

    private GadgetData() {
    }

    private static CompoundTag tag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || !data.contains(TAG) ? new CompoundTag() : data.copyTag().getCompound(TAG);
    }

    private static void update(ItemStack stack, java.util.function.Consumer<CompoundTag> change) {
        CompoundTag tag = tag(stack);
        change.accept(tag);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(TAG, tag));
    }

    public static GadgetSettings settings(ItemStack stack, GadgetKind kind) {
        CompoundTag t = tag(stack);
        GadgetSettings d = GadgetSettings.defaults(kind);
        if (t.isEmpty()) {
            return d;
        }
        GadgetMode mode = GadgetMode.byId(t.getString("mode"));
        return new GadgetSettings(mode != null && kind.allows(mode) ? mode : d.mode(), t.contains("range") ? t.getInt("range") : d.range(),
                !t.contains("connected") || t.getBoolean("connected"), t.getBoolean("fuzzy"), t.contains("w") ? t.getInt("w") : d.width(),
                t.contains("h") ? t.getInt("h") : d.height(), t.contains("d") ? t.getInt("d") : d.depth(), t.getInt("rot"));
    }

    public static void setSettings(ItemStack stack, GadgetSettings s) {
        update(stack, t -> {
            t.putString("mode", s.mode().id());
            t.putInt("range", s.range());
            t.putBoolean("connected", s.connected());
            t.putBoolean("fuzzy", s.fuzzy());
            t.putInt("w", s.width());
            t.putInt("h", s.height());
            t.putInt("d", s.depth());
            t.putInt("rot", s.rotation());
        });
    }

    /** Material elegido (estado de bloque en texto) o "" si no hay. */
    public static String material(ItemStack stack) {
        return tag(stack).getString("material");
    }

    public static void setMaterial(ItemStack stack, String state) {
        update(stack, t -> t.putString("material", state));
    }

    /** Esquina de copiar (1 o 2), o {@code null}. */
    public static BlockPos corner(ItemStack stack, int which) {
        CompoundTag t = tag(stack);
        int[] c = t.getIntArray("c" + which);
        return c.length == 3 ? new BlockPos(c[0], c[1], c[2]) : null;
    }

    /** Dimensión de las esquinas ("" si no hay). */
    public static String cornerDimension(ItemStack stack) {
        return tag(stack).getString("cdim");
    }

    public static void setCorner(ItemStack stack, int which, BlockPos pos, String dimension) {
        update(stack, t -> {
            t.putIntArray("c" + which, new int[]{pos.getX(), pos.getY(), pos.getZ()});
            t.putString("cdim", dimension);
        });
    }

    public static void clearCorners(ItemStack stack) {
        update(stack, t -> {
            t.remove("c1");
            t.remove("c2");
            t.remove("cdim");
        });
    }

    /** Id de la plantilla copiada ("" si no hay). */
    public static String template(ItemStack stack) {
        return tag(stack).getString("template");
    }

    /** Tamaño de la plantilla (ancho, alto, fondo) y bloques; vacío si no hay. */
    public static int[] templateInfo(ItemStack stack) {
        CompoundTag t = tag(stack);
        int[] size = t.getIntArray("tsize");
        return size.length == 3 ? new int[]{size[0], size[1], size[2], t.getInt("tcount")} : new int[0];
    }

    public static void setTemplate(ItemStack stack, String id, int width, int height, int depth, int count) {
        update(stack, t -> {
            if (id.isEmpty()) {
                t.remove("template");
                t.remove("tsize");
                t.remove("tcount");
                t.remove("tmat");
                return;
            }
            t.putString("template", id);
            t.putIntArray("tsize", new int[]{width, height, depth});
            t.putInt("tcount", count);
        });
    }

    /**
     * Lista de materiales de la plantilla (objeto → cantidad). Va en el propio gadget para que el cliente pueda enseñar lo que
     * falta en el inventario sin pedírselo al servidor.
     */
    public static java.util.Map<String, Integer> materials(ItemStack stack) {
        CompoundTag m = tag(stack).getCompound("tmat");
        java.util.Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (String key : m.getAllKeys()) {
            out.put(key, m.getInt(key));
        }
        return out;
    }

    public static void setMaterials(ItemStack stack, java.util.Map<String, Integer> materials) {
        update(stack, t -> {
            CompoundTag m = new CompoundTag();
            materials.forEach(m::putInt);
            t.put("tmat", m);
        });
    }
}
