package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.company.CommunalLedger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cofre comunitario de la aldea de un dúo: los trabajadores dejan aquí su parte de lo que producen y solo los dueños de la
 * aldea sacan. No es un inventario con huecos sino una cuenta por objeto (con sus datos, como un libro encantado), así que
 * cabe muchísimo. Lo guarda {@link com.chicoestudioso.caricraft.server.CaricraftSavedData}.
 */
public final class CommunalStorage {
    private final CommunalLedger ledger = new CommunalLedger();
    /** Un ejemplar (una unidad) de cada cosa, por su clave. */
    private final Map<String, ItemStack> prototypes = new HashMap<>();

    /** Una cosa del cofre. */
    public record Entry(String key, ItemStack prototype, long count) {
    }

    /** Clave de un objeto: su id si no tiene datos propios; si los tiene, el id y un resumen de los datos. */
    public String key(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (stack.getComponentsPatch().isEmpty()) {
            return id;
        }
        String base = id + "#" + Integer.toHexString(ItemStack.hashItemAndComponents(stack));
        String key = base;
        // Dos objetos distintos con el mismo resumen (muy raro): cada uno con su clave.
        for (int n = 2; prototypes.containsKey(key) && !ItemStack.isSameItemSameComponents(prototypes.get(key), stack); n++) {
            key = base + "_" + n;
        }
        return key;
    }

    /**
     * Mete lo que quepa de {@code stack} (no lo cambia).
     *
     * @return unidades que han entrado
     */
    public long insert(ItemStack stack, long count, int maxTypes) {
        if (stack.isEmpty() || count <= 0) {
            return 0;
        }
        String key = key(stack);
        long accepted = ledger.add(key, count, maxTypes);
        if (accepted > 0) {
            prototypes.putIfAbsent(key, stack.copyWithCount(1));
        }
        return accepted;
    }

    /** Saca hasta {@code max} unidades de esa cosa (como mucho un montón). */
    public ItemStack extract(String key, int max) {
        ItemStack prototype = prototypes.get(key);
        if (prototype == null || max <= 0) {
            return ItemStack.EMPTY;
        }
        int want = Math.min(max, prototype.getMaxStackSize());
        long taken = ledger.take(key, want);
        if (ledger.count(key) == 0) {
            prototypes.remove(key);
        }
        return taken <= 0 ? ItemStack.EMPTY : prototype.copyWithCount((int) taken);
    }

    /** Devuelve lo que no se pudo dar (el inventario del jugador estaba lleno). */
    public void putBack(String key, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        prototypes.putIfAbsent(key, stack.copyWithCount(1));
        ledger.add(key, stack.getCount(), Integer.MAX_VALUE);
    }

    public long count(String key) {
        return ledger.count(key);
    }

    public int types() {
        return ledger.types();
    }

    public long total() {
        return ledger.total();
    }

    public boolean isEmpty() {
        return ledger.types() == 0;
    }

    public List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        ledger.view().forEach((key, count) -> {
            ItemStack prototype = prototypes.get(key);
            if (prototype != null) {
                out.add(new Entry(key, prototype, count));
            }
        });
        return out;
    }

    /** Al unirse dos dúos: todo lo del otro pasa a este (sin tope de cosas distintas, para no perder nada). */
    public void mergeFrom(CommunalStorage other) {
        for (Entry entry : other.entries()) {
            String key = key(entry.prototype());
            prototypes.putIfAbsent(key, entry.prototype().copyWithCount(1));
            ledger.add(key, entry.count(), Integer.MAX_VALUE);
        }
    }

    public ListTag save(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry entry : entries()) {
            CompoundTag one = new CompoundTag();
            one.put("item", entry.prototype().save(registries));
            one.putLong("count", entry.count());
            list.add(one);
        }
        return list;
    }

    public static CommunalStorage load(ListTag list, HolderLookup.Provider registries) {
        CommunalStorage storage = new CommunalStorage();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            long count = one.getLong("count");
            ItemStack prototype = one.contains("item", Tag.TAG_COMPOUND)
                    ? ItemStack.parse(registries, one.getCompound("item")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
            if (prototype.isEmpty() || count <= 0) {
                CaricraftMod.LOGGER.warn("Cofre comunitario: se descarta una entrada ilegible ({} unidades)", count);
                continue;
            }
            String key = storage.key(prototype);
            storage.prototypes.putIfAbsent(key, prototype.copyWithCount(1));
            storage.ledger.add(key, count, Integer.MAX_VALUE);
        }
        return storage;
    }
}
