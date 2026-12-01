package com.chicoestudioso.caricraft.server.caritech;

import com.chicoestudioso.caricraft.core.mech.MechData;
import com.chicoestudioso.caricraft.core.mech.MechKind;
import com.chicoestudioso.caricraft.core.mech.MechRunes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Lee y escribe la mecanización en los datos del propio objeto ({@code minecraft:custom_data}). No se tocan los atributos
 * del objeto: así subir de diamante a netherita en la mesa de herrería conserva la mecanización sin quedarse con el daño
 * del diamante. Los atributos se ponen al jugador mientras la lleva en la mano ({@link MechCombat#syncAttributes}).
 */
public final class MechItems {
    public static final String TAG = "caricraft_mech";
    public static final String RUNE = "caricraft_rune";
    public static final String TOTEM = "caricraft_totem";

    private MechItems() {
    }

    public static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static MechKind kind(ItemStack stack) {
        return stack.isEmpty() || stack.getCount() != 1 ? null : MechKind.ofItem(itemId(stack));
    }

    /** La mecanización del objeto, o {@code null} si no tiene. */
    public static MechData read(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(TAG)) {
            return null;
        }
        CompoundTag tag = data.getUnsafe().getCompound(TAG);
        MechKind kind = MechKind.byId(tag.getString("kind"));
        if (kind == null) {
            return null;
        }
        MechData mech = new MechData(tag.getString("id"), tag.getString("owner"), kind);
        mech.level = tag.getInt("level");
        mech.spent = tag.getInt("spent");
        mech.rerolls = tag.getInt("rerolls");
        ListTag picks = tag.getList("picks", Tag.TAG_STRING);
        for (int i = 0; i < picks.size(); i++) {
            mech.picks.add(picks.getString(i));
        }
        ListTag pending = tag.getList("pending", Tag.TAG_STRING);
        for (int i = 0; i < pending.size(); i++) {
            mech.pending.add(pending.getString(i));
        }
        return mech;
    }

    public static void write(ItemStack stack, MechData mech) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", mech.id);
        tag.putString("owner", mech.owner);
        tag.putString("kind", mech.kind.id());
        tag.putInt("level", mech.level);
        tag.putInt("spent", mech.spent);
        tag.putInt("rerolls", mech.rerolls);
        ListTag picks = new ListTag();
        mech.picks.forEach(pick -> picks.add(StringTag.valueOf(pick)));
        tag.put("picks", picks);
        ListTag pending = new ListTag();
        mech.pending.forEach(option -> pending.add(StringTag.valueOf(option)));
        tag.put("pending", pending);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(TAG, tag));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    /** Quita la mecanización (la runa se queda: es cosmética y ya se pagó). */
    public static void clear(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.remove(TAG));
        stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
    }

    /** Runa de color del objeto ("" si no tiene). */
    public static String rune(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(RUNE)) {
            return "";
        }
        String rune = data.getUnsafe().getString(RUNE);
        return MechRunes.valid(rune) ? rune : "";
    }

    public static void setRune(ItemStack stack, String rune) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            if (rune == null || rune.isEmpty()) {
                root.remove(RUNE);
            } else {
                root.putString(RUNE, rune);
            }
        });
    }

    /** Nivel de mecanización de un tótem de inmortalidad (0 a 2). */
    public static int totemLevel(ItemStack stack) {
        if (!stack.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) {
            return 0;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || !data.contains(TOTEM) ? 0 : Math.max(0, Math.min(2, data.getUnsafe().getInt(TOTEM)));
    }

    public static void setTotemLevel(ItemStack stack, int level) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.putInt(TOTEM, level));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }
}
