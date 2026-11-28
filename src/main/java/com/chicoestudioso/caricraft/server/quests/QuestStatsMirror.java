package com.chicoestudioso.caricraft.server.quests;

import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registra las estadísticas {@code caricraft:*} y copia en ellas el progreso del grupo de cada jugador
 * conectado, para que las tareas {@code stat} del libro de FTB Quests lo lean.
 */
public final class QuestStatsMirror {
    private static final int INTERVAL_TICKS = 100;
    private static final Map<String, ResourceLocation> IDS = new LinkedHashMap<>();
    private static int tick;

    private QuestStatsMirror() {
    }

    /** En la inicialización común (cliente y servidor), antes de que se congelen los registros. */
    public static void register() {
        for (QuestStats.Stat stat : QuestStats.all()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(QuestStats.NAMESPACE, stat.key());
            Registry.register(BuiltInRegistries.CUSTOM_STAT, id, id);
            Stats.CUSTOM.get(id, StatFormatter.DEFAULT);
            IDS.put(stat.id(), id);
        }
    }

    public static void tick(MinecraftServer server, CaricraftServer mod) {
        if (!mod.core().config().quests.statsMirror || ++tick % INTERVAL_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player, mod);
        }
    }

    /** Copia ya los valores de un jugador (al entrar o tras un cambio grande). */
    public static void sync(ServerPlayer player, CaricraftServer mod) {
        if (!mod.core().config().quests.statsMirror) {
            return;
        }
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        if (party == null) {
            return;
        }
        ServerStatsCounter counter = player.getStats();
        QuestStats.values(party, core.challenge()::level).forEach((key, value) -> {
            ResourceLocation id = IDS.get(key);
            if (id == null) {
                return;
            }
            Stat<ResourceLocation> stat = Stats.CUSTOM.get(id);
            if (counter.getValue(stat) != value) {
                counter.setValue(player, stat, value);
            }
        });
    }
}
