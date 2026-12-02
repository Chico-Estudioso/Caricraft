package com.chicoestudioso.caricraft.core.backup;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Nombres y rotación de las copias de seguridad del guardado de Caricraft: una carpeta por copia con la fecha en el nombre
 * ({@code 20261202-153000}, que ordena igual como texto que en el tiempo) y solo se conservan las más recientes.
 */
public final class BackupRotation {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final Pattern NAME = Pattern.compile("\\d{8}-\\d{6}(_\\d+)?");

    private BackupRotation() {
    }

    /** Nombre de la carpeta de una copia hecha en ese momento (con sufijo si ya existe una del mismo segundo). */
    public static String name(LocalDateTime when, List<String> existing) {
        String base = when.format(STAMP);
        String name = base;
        for (int n = 1; existing.contains(name); n++) {
            name = base + "_" + n;
        }
        return name;
    }

    /** ¿Es una carpeta de copia (y no otra cosa que alguien haya dejado ahí)? */
    public static boolean isBackup(String name) {
        return NAME.matcher(name).matches();
    }

    /** Copias que sobran para quedarse con las {@code keep} más recientes, de la más antigua a la más nueva. */
    public static List<String> toDelete(List<String> names, int keep) {
        List<String> backups = new ArrayList<>(names.stream().filter(BackupRotation::isBackup).toList());
        backups.sort(BackupRotation::compare);
        int excess = backups.size() - Math.max(1, keep);
        return excess <= 0 ? List.of() : List.copyOf(backups.subList(0, excess));
    }

    /** Las más recientes primero. */
    public static List<String> newestFirst(List<String> names) {
        List<String> backups = new ArrayList<>(names.stream().filter(BackupRotation::isBackup).toList());
        backups.sort((a, b) -> compare(b, a));
        return backups;
    }

    /** Por fecha y, en el mismo segundo, por sufijo numérico ({@code _2} antes que {@code _10}). */
    private static int compare(String a, String b) {
        int byStamp = a.substring(0, 15).compareTo(b.substring(0, 15));
        if (byStamp != 0) {
            return byStamp;
        }
        return Integer.compare(suffix(a), suffix(b));
    }

    private static int suffix(String name) {
        return name.length() > 16 ? Integer.parseInt(name.substring(16)) : 0;
    }
}
