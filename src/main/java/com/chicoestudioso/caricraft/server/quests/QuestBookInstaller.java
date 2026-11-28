package com.chicoestudioso.caricraft.server.quests;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestBookWriter;
import com.chicoestudioso.caricraft.core.quests.content.CaricraftQuestBook;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Instala el libro de misiones de Caricraft en {@code config/ftbquests/quests}. Nunca pisa un libro
 * ajeno ni uno editado: solo instala si no hay ninguno, o actualiza si el instalado es nuestro, de una
 * versión anterior y sigue tal cual se escribió. Antes de sustituir nada, hace una copia de seguridad.
 */
public final class QuestBookInstaller {
    public static final String MARKER = "caricraft_book.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public enum Status {
        /** No hay libro de FTB Quests. */
        NOT_INSTALLED,
        /** El libro instalado es esta versión y está sin tocar. */
        CURRENT,
        /** Es nuestro, de una versión anterior y sin tocar: se puede actualizar solo. */
        OUTDATED,
        /** Es nuestro pero se ha editado (en el editor de FTB Quests o a mano). */
        MODIFIED,
        /** Es un libro que no instaló Caricraft. */
        FOREIGN
    }

    /** Lo que guardamos junto al libro para saber si sigue tal cual. */
    private static final class Marker {
        int version;
        String hash;
        List<String> files = new ArrayList<>();
    }

    private QuestBookInstaller() {
    }

    public static boolean ftbQuestsLoaded() {
        return FabricLoader.getInstance().isModLoaded("ftbquests");
    }

    public static boolean cobblemonQuestsLoaded() {
        return FabricLoader.getInstance().isModLoaded("cobblemon_quests");
    }

    public static Path questsDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("ftbquests").resolve("quests");
    }

    public static QuestBook book() {
        return CaricraftQuestBook.build();
    }

    public static Status status(Path dir, QuestBook book) {
        if (!Files.isRegularFile(dir.resolve("data.snbt"))) {
            return Status.NOT_INSTALLED;
        }
        Marker marker = readMarker(dir);
        if (marker == null) {
            return Status.FOREIGN;
        }
        String onDisk = hashOnDisk(dir, marker.files);
        if (onDisk == null || !onDisk.equals(marker.hash)) {
            return Status.MODIFIED;
        }
        return marker.version >= book.version() ? Status.CURRENT : Status.OUTDATED;
    }

    /** Al arrancar: instala si no hay libro o actualiza uno nuestro sin tocar. */
    public static void autoInstall(boolean enabled) {
        if (!enabled || !ftbQuestsLoaded()) {
            return;
        }
        try {
            QuestBook book = book();
            Path dir = questsDir();
            Status status = status(dir, book);
            switch (status) {
                case NOT_INSTALLED, OUTDATED -> {
                    Path backup = install(dir, book);
                    CaricraftMod.LOGGER.info("Libro de misiones de Caricraft v{} instalado en {}{}", book.version(), dir,
                            backup == null ? "" : " (copia de seguridad en " + backup.getFileName() + ")");
                }
                case MODIFIED -> CaricraftMod.LOGGER.info(
                        "El libro de misiones de Caricraft está editado; no se actualiza solo. Usa /caricraft misiones instalar.");
                case FOREIGN -> CaricraftMod.LOGGER.info(
                        "Ya hay otro libro de FTB Quests; no se toca. Usa /caricraft misiones instalar para sustituirlo.");
                case CURRENT -> {
                }
            }
        } catch (IOException | RuntimeException e) {
            CaricraftMod.LOGGER.error("No se pudo instalar el libro de misiones de Caricraft", e);
        }
    }

    /**
     * Escribe el libro. Si ya había uno, lo mueve antes a {@code quests_backup_<fecha>}.
     *
     * @return la carpeta de la copia de seguridad, o {@code null} si no hacía falta
     */
    public static Path install(Path dir, QuestBook book) throws IOException {
        Map<String, String> files = QuestBookWriter.write(book);
        Path backup = null;
        if (Files.exists(dir)) {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            backup = dir.resolveSibling("quests_backup_" + stamp);
            int n = 1;
            while (Files.exists(backup)) {
                backup = dir.resolveSibling("quests_backup_" + stamp + "_" + n++);
            }
            Files.move(dir, backup);
        }
        Files.createDirectories(dir);
        for (Map.Entry<String, String> file : files.entrySet()) {
            Path target = dir.resolve(file.getKey());
            Files.createDirectories(target.getParent());
            Files.writeString(target, file.getValue(), StandardCharsets.UTF_8);
        }
        Marker marker = new Marker();
        marker.version = book.version();
        marker.files = new ArrayList<>(new TreeMap<>(files).keySet());
        marker.hash = hash(new TreeMap<>(files));
        Files.writeString(dir.resolve(MARKER), GSON.toJson(marker), StandardCharsets.UTF_8);
        return backup;
    }

    private static Marker readMarker(Path dir) {
        Path file = dir.resolve(MARKER);
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            Marker marker = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Marker.class);
            return marker == null || marker.hash == null || marker.files == null ? null : marker;
        } catch (IOException | JsonParseException e) {
            return null;
        }
    }

    private static String hashOnDisk(Path dir, List<String> names) {
        Map<String, String> files = new TreeMap<>();
        try {
            for (String name : names) {
                Path file = dir.resolve(name).normalize();
                if (!file.startsWith(dir) || !Files.isRegularFile(file)) {
                    return null;
                }
                files.put(name, Files.readString(file, StandardCharsets.UTF_8));
            }
            // Un capítulo nuevo creado en el editor también cuenta como cambio.
            Path chapters = dir.resolve("chapters");
            if (Files.isDirectory(chapters)) {
                try (var stream = Files.list(chapters)) {
                    if (stream.anyMatch(p -> !names.contains("chapters/" + p.getFileName()))) {
                        return null;
                    }
                }
            }
        } catch (IOException e) {
            return null;
        }
        return hash(files);
    }

    private static String hash(Map<String, String> files) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Map.Entry<String, String> file : files.entrySet()) {
                digest.update(file.getKey().getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
                // Sin depender de los saltos de línea (por si alguien abre los archivos en Windows).
                digest.update(file.getValue().replace("\r\n", "\n").getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
