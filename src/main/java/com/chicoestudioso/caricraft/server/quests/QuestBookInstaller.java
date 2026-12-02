package com.chicoestudioso.caricraft.server.quests;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestBookFingerprint;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Instala el libro de misiones de Caricraft en {@code config/ftbquests/quests}. Nunca pisa un libro
 * ajeno ni uno editado: solo instala si no hay ninguno, o actualiza si el instalado es nuestro, de una
 * versión anterior y con el mismo contenido que se escribió (FTB Quests lo reescribe con su formato al
 * guardar, por eso se compara el contenido con {@link QuestBookFingerprint}). Antes de sustituir nada,
 * hace una copia de seguridad.
 *
 * <p>Exige FTB Quests <b>y</b> Cobblemon Quests: sin este último, FTB Quests convertiría las tareas de
 * Pokémon en tareas vacías y las perdería al guardar.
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
        /** Capítulos de mods opcionales que lleva ({@code "oritech"} o vacío). */
        String variant;
        String fingerprint;
        List<String> files = new ArrayList<>();
    }

    private QuestBookInstaller() {
    }

    public static boolean ftbQuestsLoaded() {
        return FabricLoader.getInstance().isModLoaded("ftbquests");
    }

    public static boolean cobblemonQuestsLoaded() {
        return FabricLoader.getInstance().isModLoaded("cobblemon_quests-reloaded")
                || FabricLoader.getInstance().isModLoaded("cobblemon_quests");
    }

    /** Los dos mods que necesita el libro. */
    public static boolean requirementsMet() {
        return ftbQuestsLoaded() && cobblemonQuestsLoaded();
    }

    public static Path questsDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("ftbquests").resolve("quests");
    }

    public static QuestBook book() {
        return CaricraftQuestBook.build(FabricLoader.getInstance().isModLoaded("oritech"));
    }

    /** Qué capítulos de mods opcionales lleva el libro: {@code "oritech"} o vacío. */
    public static String variant(QuestBook book) {
        return book.chapters().stream().anyMatch(c -> c.key().equals("oritech")) ? "oritech" : "";
    }

    public static Status status(Path dir, QuestBook book) {
        if (!Files.isRegularFile(dir.resolve("data.snbt"))) {
            return Status.NOT_INSTALLED;
        }
        Marker marker = readMarker(dir);
        if (marker == null) {
            return Status.FOREIGN;
        }
        String onDisk = fingerprintOnDisk(dir);
        if (onDisk == null || !onDisk.equals(marker.fingerprint)) {
            return Status.MODIFIED;
        }
        if (marker.version == book.version() && !variant(book).equals(marker.variant == null ? "" : marker.variant)) {
            // Misma versión, pero se ha instalado o quitado Oritech: se reescribe para añadir o quitar su capítulo.
            return Status.OUTDATED;
        }
        return marker.version >= book.version() ? Status.CURRENT : Status.OUTDATED;
    }

    /** Al arrancar: instala si no hay libro o actualiza uno nuestro sin tocar. */
    public static void autoInstall(boolean enabled) {
        if (!enabled || !ftbQuestsLoaded()) {
            return;
        }
        if (!cobblemonQuestsLoaded()) {
            CaricraftMod.LOGGER.warn("FTB Quests está instalado pero Cobblemon Quests no: el libro de Caricraft no se instala "
                    + "(sus tareas de Pokémon se perderían). Instala Cobblemon Quests Reloaded.");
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
        marker.variant = variant(book);
        marker.files = new ArrayList<>(new TreeMap<>(files).keySet());
        marker.fingerprint = QuestBookFingerprint.of(files);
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
            return marker == null || marker.fingerprint == null ? null : marker;
        } catch (IOException | JsonParseException e) {
            return null;
        }
    }

    /** Huella del contenido de todos los {@code .snbt} de la carpeta, o {@code null} si alguno no se puede leer. */
    private static String fingerprintOnDisk(Path dir) {
        Map<String, String> files = new TreeMap<>();
        try (var stream = Files.walk(dir)) {
            for (Path file : stream.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".snbt")).toList()) {
                files.put(dir.relativize(file).toString().replace('\\', '/'), Files.readString(file, StandardCharsets.UTF_8));
            }
            return QuestBookFingerprint.of(files);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
