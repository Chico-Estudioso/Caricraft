package com.chicoestudioso.caricraft.server.ranch;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ranchos que cada jugador ha vinculado en el CobbleCentro ({@code overworld/data/caricraft_ranch_watch.dat}): solo las
 * claves «dimensión|x|y|z», en el orden en que se vincularon. Los huevos siguen siendo del rancho (de Cobbreeding).
 */
public final class RanchWatchData extends SavedData {
    public static final String NAME = "caricraft_ranch_watch";
    private static final Factory<RanchWatchData> FACTORY = new Factory<>(RanchWatchData::new, RanchWatchData::load, null);

    private final Map<UUID, List<String>> links = new HashMap<>();

    public static RanchWatchData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static RanchWatchData load(CompoundTag tag, HolderLookup.Provider registries) {
        RanchWatchData data = new RanchWatchData();
        CompoundTag players = tag.getCompound("players");
        for (String id : players.getAllKeys()) {
            UUID uuid;
            try {
                uuid = UUID.fromString(id);
            } catch (IllegalArgumentException e) {
                continue;
            }
            ListTag list = players.getList(id, Tag.TAG_STRING);
            List<String> keys = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                String key = list.getString(i);
                if (!key.isEmpty() && !keys.contains(key)) {
                    keys.add(key);
                }
            }
            if (!keys.isEmpty()) {
                data.links.put(uuid, keys);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag players = new CompoundTag();
        links.forEach((uuid, keys) -> {
            ListTag list = new ListTag();
            keys.forEach(key -> list.add(StringTag.valueOf(key)));
            players.put(uuid.toString(), list);
        });
        tag.put("players", players);
        return tag;
    }

    /** Los ranchos vinculados de un jugador (copia). */
    public List<String> links(UUID player) {
        return List.copyOf(links.getOrDefault(player, List.of()));
    }

    public boolean add(UUID player, String key) {
        List<String> keys = links.computeIfAbsent(player, k -> new ArrayList<>());
        if (keys.contains(key)) {
            return false;
        }
        keys.add(key);
        setDirty();
        return true;
    }

    public boolean remove(UUID player, String key) {
        List<String> keys = links.get(player);
        if (keys == null || !keys.remove(key)) {
            return false;
        }
        if (keys.isEmpty()) {
            links.remove(player);
        }
        setDirty();
        return true;
    }
}
