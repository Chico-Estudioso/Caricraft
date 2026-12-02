package com.chicoestudioso.caricraft.server;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.backup.BackupRotation;
import com.chicoestudioso.caricraft.server.cobbleverse.ExpeditionData;
import com.chicoestudioso.caricraft.server.cobbleverse.WonderTradeData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Copias de seguridad del guardado de Caricraft en {@code <mundo>/caricraft_backups/<fecha>/}: los mismos archivos que hay en
 * {@code <mundo>/data} (estado del dúo y CariBox, intercambio prodigioso y expediciones), con el mismo formato. Se hacen cada
 * cierto tiempo y al cerrar el servidor, y se guardan solo las últimas. El estado se copia en el hilo del servidor (es un
 * momento) y se escribe en disco en otro hilo para no dar tirones.
 *
 * <p>Para volver a una copia: parar el servidor, copiar los {@code .dat} de la carpeta de la copia a {@code <mundo>/data}
 * (sustituyendo los que haya) y arrancar. Ver {@code docs/BACKUPS.md}.
 */
public final class SaveBackups {
    public static final String FOLDER = "caricraft_backups";
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Caricraft backups");
        thread.setDaemon(true);
        return thread;
    });
    private static long ticks;

    private SaveBackups() {
    }

    public static Path folder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve(FOLDER);
    }

    /** Cada tick: hace una copia cuando toca. */
    public static void tick(MinecraftServer server, CaricraftServer mod) {
        CaricraftConfig.BackupConfig config = mod.core().config().backups;
        if (!config.enabled) {
            return;
        }
        if (++ticks >= config.intervalMinutes * 60L * 20L) {
            ticks = 0;
            backup(server, mod, false);
        }
    }

    /** Al cerrar el servidor: una última copia, escrita ya (el hilo de escritura se va a parar). */
    public static void onStopping(MinecraftServer server) {
        CaricraftServer mod = CaricraftServer.get();
        ticks = 0;
        if (mod != null && mod.core().config().backups.enabled) {
            backup(server, mod, true);
        }
    }

    /**
     * Hace una copia ahora.
     *
     * @param wait escribir en este hilo y esperar (al cerrar el servidor)
     * @return el nombre de la carpeta de la copia, o {@code null} si no se ha podido preparar
     */
    public static String backup(MinecraftServer server, CaricraftServer mod, boolean wait) {
        Map<String, CompoundTag> files = new LinkedHashMap<>();
        try {
            put(files, server, CaricraftSavedData.NAME, mod.savedData());
            put(files, server, WonderTradeData.NAME, WonderTradeData.get(server));
            put(files, server, ExpeditionData.NAME, ExpeditionData.get(server));
        } catch (RuntimeException e) {
            CaricraftMod.LOGGER.error("Copia de seguridad de Caricraft: no se pudo leer el estado", e);
            return null;
        }
        Path root = folder(server);
        String name = BackupRotation.name(LocalDateTime.now(), list(root));
        int keep = mod.core().config().backups.keep;
        Runnable write = () -> write(root, name, files, keep);
        if (wait) {
            write.run();
        } else {
            WRITER.execute(write);
        }
        return name;
    }

    /** Copias que hay, la más reciente primero. */
    public static List<String> list(MinecraftServer server) {
        return BackupRotation.newestFirst(list(folder(server)));
    }

    private static void put(Map<String, CompoundTag> files, MinecraftServer server, String name, SavedData data) {
        CompoundTag file = new CompoundTag();
        file.put("data", data.save(new CompoundTag(), server.registryAccess()));
        NbtUtils.addCurrentDataVersion(file);
        files.put(name, file);
    }

    private static void write(Path root, String name, Map<String, CompoundTag> files, int keep) {
        Path dir = root.resolve(name);
        try {
            Files.createDirectories(dir);
            for (Map.Entry<String, CompoundTag> file : files.entrySet()) {
                // Primero a un temporal: una copia a medias (corte de luz) no se confunde con una buena.
                Path target = dir.resolve(file.getKey() + ".dat");
                Path tmp = dir.resolve(file.getKey() + ".dat.tmp");
                NbtIo.writeCompressed(file.getValue(), tmp);
                Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            CaricraftMod.LOGGER.error("Copia de seguridad de Caricraft: no se pudo escribir {}", dir, e);
            return;
        }
        for (String old : BackupRotation.toDelete(list(root), keep)) {
            delete(root.resolve(old));
        }
    }

    private static List<String> list(Path root) {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(root)) {
            return names;
        }
        try (var stream = Files.list(root)) {
            stream.filter(Files::isDirectory).forEach(p -> names.add(p.getFileName().toString()));
        } catch (IOException e) {
            CaricraftMod.LOGGER.warn("Copias de seguridad de Caricraft: no se pudo listar {}", root, e);
        }
        return names;
    }

    private static void delete(Path dir) {
        try (var stream = Files.walk(dir)) {
            for (Path p : stream.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        } catch (IOException e) {
            CaricraftMod.LOGGER.warn("Copias de seguridad de Caricraft: no se pudo borrar {}", dir, e);
        }
    }
}
