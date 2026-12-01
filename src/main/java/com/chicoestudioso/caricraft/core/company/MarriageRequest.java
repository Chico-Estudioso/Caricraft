package com.chicoestudioso.caricraft.core.company;

import java.util.UUID;

/**
 * Petición entre jugadores al estilo de /marry: casarse ({@link #MARRY}) o tener un bebé con su pareja ({@link #BABY}).
 * Vive en memoria y caduca al minuto.
 */
public record MarriageRequest(UUID from, String fromName, UUID to, String toName, String kind, long createdAt) {
    public static final String MARRY = "marry";
    public static final String BABY = "baby";
}
