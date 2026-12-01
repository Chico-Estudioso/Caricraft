package com.chicoestudioso.caricraft.core.company;

import java.util.UUID;

/**
 * Algo que un compañero recuerda: un regalo, una promesa por CariChat, un insulto, la boda… Se usa en lo que dice en
 * persona y por el chat. Guarda pocos (los más recientes).
 *
 * @param player jugador con quien pasó (o {@code null} si no va con nadie)
 * @param time   momento (ms)
 * @param arg    dato extra (el objeto regalado, por ejemplo)
 */
public record Memory(String type, UUID player, long time, String arg) {
    /** Le regalaron algo en persona. */
    public static final String GIFT = "gift";
    /** Le prometieron un regalo por CariChat. */
    public static final String PROMISE = "promise";
    /** Le insultaron por CariChat. */
    public static final String INSULT = "insult";
    /** Le dijeron algo bonito por CariChat. */
    public static final String PRAISE = "praise";
    /** Le dijeron «te quiero» por CariChat. */
    public static final String LOVE = "love";
    /** Cayó herido. */
    public static final String INJURED = "injured";
    public static final String MARRIED = "married";
    public static final String DIVORCED = "divorced";
    public static final String BABY = "baby";
    /** Vio a su pareja coquetear con otra persona. */
    public static final String JEALOUS = "jealous";
    public static final String TAX_UP = "tax_up";
    public static final String TAX_DOWN = "tax_down";
    /** Le pidieron que viniera por CariChat. */
    public static final String CALLED = "called";
}
