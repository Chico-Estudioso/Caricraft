package com.chicoestudioso.caricraft.client.phone;

import net.minecraft.network.chat.Component;

/** Páginas del CariPhone. */
public enum PhonePage {
    HOME(null),
    MISSIONS("missions"),
    WALLET("wallet"),
    DUO("duo"),
    TPDUO("tpduo"),
    SHOP("shop"),
    SETTINGS("settings"),
    CHRONICLES("chronicles"),
    EXPLORER("explorer"),
    STATS("stats"),
    CHALLENGE("challenge"),
    MARKET("market"),
    CARICAMP("caricamp"),
    CARILENS("carilens"),
    CARIBOX("caribox"),
    SHOWCASE("showcase"),
    SAVINGS("savings"),
    XPBANK("xpbank"),
    ELITE("elite"),
    WORKSHOP("workshop"),
    COMPANY("company"),
    VILLAGE("village"),
    CARICHAT("carichat"),
    MECH_INFUSER("mech_infuser"),
    MINTERS("minters"),
    GIGACONSTRUCTOR("gigaconstructor"),
    CLUB("club"),
    MANAGE("manage"),
    GRAVES("graves"),
    /** App que aún no se tiene o que llegará más adelante. */
    LOCKED(null);

    private final String appId;

    PhonePage(String appId) {
        this.appId = appId;
    }

    public String appId() {
        return appId;
    }

    public Component title() {
        return appId == null ? Component.translatable("screen.caricraft.phone") : PhoneText.appName(appId);
    }

    /** Página de una app del catálogo, o {@code null} si no tiene pantalla. */
    public static PhonePage forApp(String appId) {
        for (PhonePage page : values()) {
            if (appId.equals(page.appId)) {
                return page;
            }
        }
        return null;
    }
}
