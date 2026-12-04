package com.chicoestudioso.caricraft.server.cobbleverse;

import com.chicoestudioso.caricraft.core.cobbleverse.ExpeditionService;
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
 * Pokémon que están de expedición. Mientras está fuera, el Pokémon vive aquí con el formato NBT de Cobblemon, en
 * {@code data/caricraft_expeditions.dat}, y vuelve al equipo (o al PC) al recogerlo.
 *
 * <p>También guarda el reloj de expediciones: ticks de juego que avanzan con la hora del mundo (dormir cuenta) y que
 * nunca se paran ni van hacia atrás, aunque se cambie la hora con {@code /time} o se pare el ciclo de día.
 */
public final class ExpeditionData extends SavedData {
    public static final String NAME = "caricraft_expeditions";
    private static final Factory<ExpeditionData> FACTORY = new Factory<>(ExpeditionData::new, ExpeditionData::load, null);

    /** Una expedición en marcha. */
    public static final class Away {
        final String destination;
        /** Nivel de expedición (índice de {@code ExpeditionService.TIERS}). */
        final int tier;
        /** Días de Minecraft con los que salió (para enseñarlo aunque cambie la configuración). */
        final int days;
        /** Inicio y vuelta, en ticks del reloj de expediciones. */
        final long start;
        final long end;
        final CompoundTag pokemon;
        final String species;
        final int level;
        final boolean shiny;
        final List<String> aspects;
        final List<String> types;
        boolean notified;

        Away(String destination, int tier, int days, long start, long end, CompoundTag pokemon, String species, int level, boolean shiny,
             List<String> aspects, List<String> types, boolean notified) {
            this.destination = destination;
            this.tier = tier;
            this.days = days;
            this.start = start;
            this.end = end;
            this.pokemon = pokemon;
            this.species = species;
            this.level = level;
            this.shiny = shiny;
            this.aspects = List.copyOf(aspects);
            this.types = List.copyOf(types);
            this.notified = notified;
        }

        Away withEnd(long newEnd) {
            return new Away(destination, tier, days, start, newEnd, pokemon, species, level, shiny, aspects, types, false);
        }
    }

    /** Por jugador, sus Pokémon de expedición (más de uno con la mejora «Más expediciones»). */
    private final Map<UUID, List<Away>> away = new HashMap<>();
    /** Reloj de expediciones (ticks de juego). */
    private long clock;
    /** Hora del mundo en el tick anterior (no se guarda: tras cargar, el primer tick cuenta 1). */
    private long lastDayTime = -1;

    public static ExpeditionData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static ExpeditionData load(CompoundTag tag, HolderLookup.Provider registries) {
        ExpeditionData data = new ExpeditionData();
        data.clock = Math.max(0, tag.getLong("clock"));
        long now = System.currentTimeMillis();
        ListTag list = tag.getList("away", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            if (e.hasUUID("player") && e.contains("pokemon", Tag.TAG_COMPOUND)) {
                int tier;
                int days;
                long start;
                long end;
                if (e.contains("clockEnd", Tag.TAG_LONG)) {
                    tier = e.getInt("tier");
                    days = Math.max(1, e.getInt("days"));
                    start = e.getLong("clockStart");
                    end = e.getLong("clockEnd");
                } else {
                    // Expedición de antes (horas reales): le queda el mismo tiempo real, ahora en ticks (1 tick = 50 ms).
                    int hours = e.getInt("hours");
                    tier = hours >= 8 ? 2 : hours >= 4 ? 1 : 0;
                    long left = Math.max(0, e.getLong("end") - now) / 50;
                    start = data.clock;
                    end = data.clock + left;
                    days = (int) Math.max(1, (hours * 72_000L + 23_999) / 24_000);
                }
                data.away.computeIfAbsent(e.getUUID("player"), k -> new ArrayList<>()).add(new Away(e.getString("destination"), tier, days,
                        start, end, e.getCompound("pokemon"), e.getString("species"), e.getInt("level"), e.getBoolean("shiny"),
                        strings(e.getList("aspects", Tag.TAG_STRING)), strings(e.getList("types", Tag.TAG_STRING)), e.getBoolean("notified")));
            }
        }
        return data;
    }

    private static List<String> strings(ListTag list) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            out.add(list.getString(i));
        }
        return out;
    }

    private static ListTag tags(List<String> values) {
        ListTag list = new ListTag();
        values.forEach(v -> list.add(StringTag.valueOf(v)));
        return list;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("clock", clock);
        ListTag out = new ListTag();
        away.forEach((player, list) -> list.forEach(a -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("player", player);
            e.putString("destination", a.destination);
            e.putInt("tier", a.tier);
            e.putInt("days", a.days);
            e.putLong("clockStart", a.start);
            e.putLong("clockEnd", a.end);
            e.put("pokemon", a.pokemon);
            e.putString("species", a.species);
            e.putInt("level", a.level);
            e.putBoolean("shiny", a.shiny);
            e.put("aspects", tags(a.aspects));
            e.put("types", tags(a.types));
            e.putBoolean("notified", a.notified);
            out.add(e);
        }));
        tag.put("away", out);
        return tag;
    }

    /** Ticks del reloj de expediciones. */
    public long clock() {
        return clock;
    }

    /**
     * Avanza el reloj un tick con la hora actual del mundo: lo que avanzó la hora (dormir cuenta), o 1 si se paró el
     * ciclo de día o la hora fue hacia atrás. No marca el guardado: lo hace quien llama de vez en cuando.
     */
    void advance(long dayTime) {
        clock += lastDayTime < 0 ? 1 : ExpeditionService.clockStep(lastDayTime, dayTime);
        lastDayTime = dayTime;
    }

    /** Expediciones del jugador (puede estar vacía). */
    public List<Away> of(UUID player) {
        return away.getOrDefault(player, List.of());
    }

    public Map<UUID, List<Away>> all() {
        return away;
    }

    void add(UUID player, Away entry) {
        away.computeIfAbsent(player, k -> new ArrayList<>()).add(entry);
        setDirty();
    }

    /** Vuelve a poner una expedición en su sitio (si falla la devolución del Pokémon). */
    void put(UUID player, int index, Away entry) {
        List<Away> list = away.computeIfAbsent(player, k -> new ArrayList<>());
        list.add(Math.min(index, list.size()), entry);
        setDirty();
    }

    Away remove(UUID player, int index) {
        List<Away> list = away.get(player);
        if (list == null || index < 0 || index >= list.size()) {
            return null;
        }
        Away removed = list.remove(index);
        if (list.isEmpty()) {
            away.remove(player);
        }
        setDirty();
        return removed;
    }
}
