package com.chicoestudioso.caricraft.server.ranch;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * Vínculos rancho → Recolector de una dimensión ({@code <dimensión>/data/caricraft_ranch.dat}). Vive fuera de los bloques
 * para que se pueda apuntar cuándo funcionó cada rancho por última vez aunque su Recolector esté descargado, y así contar
 * solo el tiempo en que el rancho de verdad estuvo parado.
 */
public final class RanchData extends SavedData {
    public static final String NAME = "caricraft_ranch";
    private static final Factory<RanchData> FACTORY = new Factory<>(RanchData::new, RanchData::load, null);

    /**
     * Un rancho vinculado.
     *
     * @param collector posición empaquetada de su Recolector
     * @param lastSeen  último tick de juego en que su chunk estaba funcionando
     * @param pending   ticks de ausencia que aún no se han metido en el Recolector (si estaba descargado)
     */
    public record Link(long collector, long lastSeen, long pending) {
    }

    private final Map<Long, Link> links = new HashMap<>();

    public static RanchData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static RanchData load(CompoundTag tag, HolderLookup.Provider registries) {
        RanchData data = new RanchData();
        ListTag list = tag.getList("links", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            data.links.put(e.getLong("pasture"), new Link(e.getLong("collector"), e.getLong("seen"), Math.max(0, e.getLong("pending"))));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        links.forEach((pasture, link) -> {
            CompoundTag e = new CompoundTag();
            e.putLong("pasture", pasture);
            e.putLong("collector", link.collector());
            e.putLong("seen", link.lastSeen());
            e.putLong("pending", link.pending());
            list.add(e);
        });
        tag.put("links", list);
        return tag;
    }

    public Map<Long, Link> links() {
        return links;
    }

    public Link get(long pasture) {
        return links.get(pasture);
    }

    public void put(long pasture, Link link) {
        if (!link.equals(links.put(pasture, link))) {
            setDirty();
        }
    }

    public void remove(long pasture) {
        if (links.remove(pasture) != null) {
            setDirty();
        }
    }

    /** Se ha roto un Recolector: sus ranchos quedan libres (y lo pendiente se pierde con él). */
    public void removeCollector(long collector) {
        if (links.values().removeIf(link -> link.collector() == collector)) {
            setDirty();
        }
    }
}
