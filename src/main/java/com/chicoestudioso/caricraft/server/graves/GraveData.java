package com.chicoestudioso.caricraft.server.graves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Índice de las lápidas de jugadores que hay por el mundo, para enseñarlas en la app Lápidas sin cargar chunks. Lo que vale
 * de verdad es el bloque: este índice solo dice dónde buscarlo ({@code data/caricraft_graves.dat}).
 */
public final class GraveData extends SavedData {
    public static final String NAME = "caricraft_graves";
    private static final Factory<GraveData> FACTORY = new Factory<>(GraveData::new, GraveData::load, null);

    /** Una lápida: de quién, dónde, cuándo y cuántos objetos guarda. */
    public record Grave(UUID owner, String ownerName, String dimension, BlockPos pos, long time, int items) {
    }

    private final List<Grave> graves = new ArrayList<>();

    public static GraveData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static GraveData load(CompoundTag tag, HolderLookup.Provider registries) {
        GraveData data = new GraveData();
        ListTag list = tag.getList("graves", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            if (e.hasUUID("owner")) {
                data.graves.add(new Grave(e.getUUID("owner"), e.getString("name"), e.getString("dim"),
                        new BlockPos(e.getInt("x"), e.getInt("y"), e.getInt("z")), e.getLong("time"), e.getInt("items")));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Grave grave : graves) {
            CompoundTag e = new CompoundTag();
            e.putUUID("owner", grave.owner());
            e.putString("name", grave.ownerName());
            e.putString("dim", grave.dimension());
            e.putInt("x", grave.pos().getX());
            e.putInt("y", grave.pos().getY());
            e.putInt("z", grave.pos().getZ());
            e.putLong("time", grave.time());
            e.putInt("items", grave.items());
            list.add(e);
        }
        tag.put("graves", list);
        return tag;
    }

    public List<Grave> all() {
        return List.copyOf(graves);
    }

    void add(Grave grave) {
        remove(grave.dimension(), grave.pos());
        graves.add(grave);
        setDirty();
    }

    /** Quita la lápida de esa posición; {@code true} si estaba. */
    boolean remove(String dimension, BlockPos pos) {
        boolean removed = graves.removeIf(g -> g.dimension().equals(dimension) && g.pos().equals(pos));
        if (removed) {
            setDirty();
        }
        return removed;
    }
}
